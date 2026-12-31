package net.ctd.ctdmod.village.murim;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.core.definition.CTDVillages;
import net.ctd.ctdmod.village.murim.plan.Relief;
import net.ctd.ctdmod.village.murim.plan.VillageBuilding;
import net.ctd.ctdmod.village.murim.plan.VillagePlan;
import net.ctd.ctdmod.village.murim.plan.VillagePlanner;
import net.ctd.ctdmod.village.murim.plan.VillageSize;
import net.ctd.ctdmod.village.murim.plan.VillageStyle;
import net.ctd.ctdmod.worldgen.landmark.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;

/** A village of the murim, watched over by a sect. What it is made of is told by its style, how big it is by its size. */
public class MurimVillageStructure extends Structure {
    public static final MapCodec<MurimVillageStructure> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            settingsCodec(in),
            ResourceKey.codec(CTDRegistries.VILLAGE_STYLE).fieldOf("style").forGetter(structure -> structure.style),
            ResourceKey.codec(CTDRegistries.VILLAGE_SIZE).fieldOf("size").forGetter(structure -> structure.size)).apply(in, MurimVillageStructure::new));

    /** Its streets can climb, but not this much from one end to the other. */
    private static final int CLIMB = 16;
    /** How far from its chunk a village may be. */
    private static final int AROUND = 48;
    /** Its ground is looked at each so many blocks, always at the same places: they are soon known. */
    private static final int STEP = 16;
    /** Places tried, the most even first. */
    private static final int TRIED = 6;

    private final ResourceKey<VillageStyle> style;
    private final ResourceKey<VillageSize> size;

    public MurimVillageStructure(StructureSettings settings, ResourceKey<VillageStyle> style, ResourceKey<VillageSize> size) {
        super(settings);
        this.style = style;
        this.size = size;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        Terrain terrain = new Terrain(context);
        if (!terrain.isHome()) {
            return Optional.empty();
        }
        Relief relief = new Relief(terrain::rough, (x, z) -> terrain.surface(x, z).getY());
        for (BlockPos at : places(context, terrain)) {
            Optional<VillagePlan> plan = plan(context, relief, at);
            Optional<ResourceLocation> sect = sect(context, at);
            if (plan.isPresent() && sect.isPresent()) {
                return Optional.of(new GenerationStub(at, pieces -> pieces(context, plan.get(), sect.get()).forEach(pieces::addPiece)));
            }
        }
        return Optional.empty();
    }

    private List<BlockPos> places(GenerationContext context, Terrain terrain) {
        int half = context.registryAccess().registryOrThrow(CTDRegistries.VILLAGE_SIZE).getOrThrow(size).street() / 2;
        BlockPos middle = context.chunkPos().getMiddleBlockPosition(0);
        Map<BlockPos, Integer> climbs = new LinkedHashMap<>();
        for (int x = -AROUND; x <= AROUND; x += STEP) {
            for (int z = -AROUND; z <= AROUND; z += STEP) {
                BlockPos at = middle.offset(x, terrain.rough(middle.getX() + x, middle.getZ() + z), z);
                int climb = climb(terrain, at, half);
                if (climb <= CLIMB && context.validBiome().test(biome(context, at))) {
                    climbs.put(at, climb);
                }
            }
        }
        return climbs.entrySet().stream().sorted(Map.Entry.comparingByValue()).limit(TRIED).map(Map.Entry::getKey).toList();
    }

    private static int climb(Terrain terrain, BlockPos at, int half) {
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int x = -half; x <= half; x += STEP) {
            for (int z = -half; z <= half; z += STEP) {
                int y = terrain.rough(at.getX() + x, at.getZ() + z);
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
        }
        return high - low;
    }

    /** Where all would go, around this place. */
    public Optional<VillagePlan> plan(GenerationContext context, Relief relief, BlockPos centre) {
        Registry<VillageBuilding> buildings = context.registryAccess().registryOrThrow(CTDRegistries.VILLAGE_BUILDING);
        return new VillagePlanner(style(context), context.registryAccess().registryOrThrow(CTDRegistries.VILLAGE_SIZE).getOrThrow(size),
                id -> buildings.getOptional(id).orElseThrow(() -> new IllegalStateException("No village building " + id)),
                template -> context.structureTemplateManager().getOrCreate(template).getSize(),
                relief, context.chunkGenerator().getSeaLevel(), context.random()).plan(centre);
    }

    /** Who watches over a village there. */
    public Optional<ResourceLocation> sect(GenerationContext context, BlockPos at) {
        return style(context).sect(biome(context, at), context.random());
    }

    /** The ground first, then what stands on it. */
    public List<StructurePiece> pieces(GenerationContext context, VillagePlan plan, ResourceLocation sect) {
        List<StructurePiece> pieces = new ArrayList<>(StreetPiece.of(style.location(), style(context), plan));
        plan.buildings().forEach(placed -> pieces.add(new BuildingPiece(context.structureTemplateManager(), style.location(), style(context), placed, sect, context.random().nextInt())));
        return pieces;
    }

    @Override
    public void afterPlace(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, PiecesContainer pieces) {
        BoundingBox village = pieces.calculateBoundingBox();
        if (village.intersects(box)) {
            VillageStyle.Materials materials = level.registryAccess().registryOrThrow(CTDRegistries.VILLAGE_STYLE).getOrThrow(style).materials();
            Groundwork.quench(level, new BoundingBox(Math.max(box.minX(), village.minX()), village.minY(), Math.max(box.minZ(), village.minZ()), Math.min(box.maxX(), village.maxX()), village.maxY(), Math.min(box.maxZ(), village.maxZ())),
                    materials.verge(), materials.soil());
            Groundwork.forget(level, chunk);
        }
    }

    /** Whether a village has, or will have, a street or a building within this distance. */
    public static boolean isTaken(WorldGenLevel level, BlockPos at, int distance) {
        if (!(level instanceof WorldGenRegion region)) {
            return false;
        }
        for (StructureStart start : region.getLevel().structureManager().forWorldGenRegion(region).startsForStructure(new ChunkPos(at), structure -> structure instanceof MurimVillageStructure)) {
            for (StructurePiece piece : start.getPieces()) {
                BoundingBox box = piece.getBoundingBox();
                if (at.getX() >= box.minX() - distance && at.getX() <= box.maxX() + distance && at.getZ() >= box.minZ() - distance && at.getZ() <= box.maxZ() + distance && !(piece instanceof BuildingPiece building && building.isWild())) {
                    return true;
                }
            }
        }
        return false;
    }

    private VillageStyle style(GenerationContext context) {
        return context.registryAccess().registryOrThrow(CTDRegistries.VILLAGE_STYLE).getOrThrow(style);
    }

    private static Holder<Biome> biome(GenerationContext context, BlockPos at) {
        return context.biomeSource().getNoiseBiome(QuartPos.fromBlock(at.getX()), QuartPos.fromBlock(at.getY()), QuartPos.fromBlock(at.getZ()), context.randomState().sampler());
    }

    @Override
    public StructureType<?> type() {
        return CTDVillages.STRUCTURE.get();
    }
}
