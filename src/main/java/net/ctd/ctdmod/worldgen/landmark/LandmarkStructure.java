package net.ctd.ctdmod.worldgen.landmark;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.ctd.ctdmod.core.definition.CTDLandmarks;
import net.ctd.ctdmod.village.murim.MurimVillageStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

/** Something built in the lands of cultivation. It looks for the place it was made for: the edge of a cliff, the top of a pillar, a gap to cross. */
public class LandmarkStructure extends Structure {
    /** No small tree grows this close, and nothing so wide that clearing the place would cut it in two starts this far. */
    public static final int CLOSE = 5;
    public static final int FAR = 16;
    private static final int SCATTERED = 9;
    private static final int APART = 9;

    /** Where it may stand. */
    public enum Site implements StringRepresentable {
        /** On even ground. */
        FLAT("flat"),
        /** Half over the void. */
        CLIFF("cliff"),
        PILLAR("pillar"),
        /** In the air: it brings its own island. */
        SKY("sky"),
        /** From one side of a gap to the other, in bamboo. */
        ROPE_BRIDGE("rope_bridge"),
        /** The same, with planks on chains. */
        CHAIN_BRIDGE("chain_bridge"),
        /** Up a slope: the first template at the foot of the stairs, the second at their top. */
        STAIRWAY("stairway"),
        /** Many, each on its own ground, as deep in it as its {@code sink}. */
        SCATTER("scatter");

        public static final Codec<Site> CODEC = StringRepresentable.fromEnum(Site::values);
        private final String name;

        Site(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final MapCodec<LandmarkStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            Site.CODEC.fieldOf("site").forGetter(structure -> structure.site),
            ResourceLocation.CODEC.listOf().optionalFieldOf("templates", List.of()).forGetter(structure -> structure.templates),
            Codec.intRange(0, 16).optionalFieldOf("sink", 0).forGetter(structure -> structure.sink)
    ).apply(instance, LandmarkStructure::new));

    private final Site site;
    private final List<ResourceLocation> templates;
    private final int sink;

    public LandmarkStructure(StructureSettings settings, Site site, List<ResourceLocation> templates, int sink) {
        super(settings);
        this.site = site;
        this.templates = templates;
        this.sink = sink;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        Terrain terrain = new Terrain(context);
        if (!terrain.isHome()) {
            return Optional.empty();
        }
        return switch (site) {
            case FLAT -> terrain.flat(half(context, 0)).map(at -> new GenerationStub(at, pieces -> single(context, pieces, at, Direction.Plane.HORIZONTAL.getRandomDirection(context.random()), true)));
            case CLIFF -> terrain.cliff().map(spot -> new GenerationStub(spot.at(), pieces -> single(context, pieces, spot.at(), spot.out(), true)));
            case PILLAR -> terrain.pillar().map(at -> new GenerationStub(at, pieces -> single(context, pieces, at, Direction.SOUTH, true)));
            case SKY -> terrain.sky(half(context, 0)).map(at -> new GenerationStub(at, pieces -> single(context, pieces, at, Direction.Plane.HORIZONTAL.getRandomDirection(context.random()), false)));
            case ROPE_BRIDGE, CHAIN_BRIDGE -> terrain.gap(site == Site.CHAIN_BRIDGE ? 18 : 9)
                    .map(gap -> new GenerationStub(gap.from(), pieces -> pieces.addPiece(new BridgePiece(gap.from(), gap.to(), site == Site.CHAIN_BRIDGE))));
            case STAIRWAY -> terrain.slope().map(slope -> new GenerationStub(slope.foot(), pieces -> stairway(context, pieces, slope)));
            case SCATTER -> terrain.flat(SCATTERED).map(at -> new GenerationStub(at, pieces -> scatter(context, terrain, pieces, at)));
        };
    }

    private int half(GenerationContext context, int which) {
        var size = context.structureTemplateManager().getOrCreate(templates.get(which)).getSize();
        return Math.max(size.getX(), size.getZ()) / 2;
    }

    private void single(GenerationContext context, StructurePiecesBuilder pieces, BlockPos at, Direction front, boolean rooted) {
        pieces.addPiece(LandmarkPiece.of(context.structureTemplateManager(), templates.get(context.random().nextInt(templates.size())), at.below(sink), front, rooted));
    }

    private void stairway(GenerationContext context, StructurePiecesBuilder pieces, Terrain.Slope slope) {
        Direction up = slope.up();
        pieces.addPiece(new StairwayPiece(slope.foot(), up, slope.heights()));
        BlockPos top = slope.foot().relative(up, slope.heights().length).atY(slope.heights()[slope.heights().length - 1]);
        pieces.addPiece(LandmarkPiece.of(context.structureTemplateManager(), templates.get(1), top.relative(up, half(context, 1)), up.getOpposite(), true));
        pieces.addPiece(LandmarkPiece.of(context.structureTemplateManager(), templates.get(0), slope.foot(), up.getOpposite(), true));
    }

    private void scatter(GenerationContext context, Terrain terrain, StructurePiecesBuilder pieces, BlockPos middle) {
        var random = context.random();
        List<BlockPos> taken = new java.util.ArrayList<>();
        for (int i = 0; i < SCATTERED * 4 && taken.size() < SCATTERED; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double out = taken.isEmpty() ? 0 : 8 + random.nextDouble() * 22;
            BlockPos at = terrain.surface(middle.getX() + (int) (Math.cos(angle) * out), middle.getZ() + (int) (Math.sin(angle) * out));
            if (at.getY() < Terrain.DRY || taken.stream().anyMatch(other -> Math.hypot(other.getX() - at.getX(), other.getZ() - at.getZ()) < APART)) {
                continue;
            }
            // The first is the greatest
            ResourceLocation template = templates.get(taken.isEmpty() ? 0 : 1 + random.nextInt(templates.size() - 1));
            pieces.addPiece(LandmarkPiece.of(context.structureTemplateManager(), template, at.below(sink), Direction.Plane.HORIZONTAL.getRandomDirection(random), false));
            taken.add(at);
        }
    }

    @Override
    public BoundingBox adjustBoundingBox(BoundingBox box) {
        return super.adjustBoundingBox(box).inflatedBy(FAR);
    }

    @Override
    public StructureType<?> type() {
        return CTDLandmarks.STRUCTURE.get();
    }

    /** Whether something is, or will be, built within this distance, {@link #FAR} at most. */
    public static boolean isTaken(WorldGenLevel level, BlockPos at, int distance) {
        if (!(level instanceof WorldGenRegion region)) {
            return false;
        }
        for (StructureStart start : region.getLevel().structureManager().forWorldGenRegion(region).startsForStructure(new ChunkPos(at), structure -> structure instanceof LandmarkStructure)) {
            BoundingBox box = start.getBoundingBox().inflatedBy(distance - FAR);
            if (at.getX() >= box.minX() && at.getX() <= box.maxX() && at.getZ() >= box.minZ() && at.getZ() <= box.maxZ()) {
                return true;
            }
        }
        return MurimVillageStructure.isTaken(level, at, distance);
    }
}
