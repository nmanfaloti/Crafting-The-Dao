package net.ctd.ctdmod.village.murim;

import java.util.Optional;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.core.definition.CTDVillages;
import net.ctd.ctdmod.village.murim.folk.House;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.ctd.ctdmod.village.murim.plan.VillagePlan.Footing;
import net.ctd.ctdmod.village.murim.plan.VillagePlan.Placed;
import net.ctd.ctdmod.village.murim.plan.VillagePlan;
import net.ctd.ctdmod.village.murim.plan.VillageStyle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.neoforged.neoforge.common.world.PieceBeardifierModifier;

/** A building of a village, on its own flat ground, with who lives there. */
public class BuildingPiece extends TemplateStructurePiece implements PieceBeardifierModifier {
    /** The land is cut this high over the ground, at least. */
    private static final int HEADROOM = 12;
    private static final String STYLE = "Style";
    private static final String SECT = "Sect";
    private static final String SEED = "Seed";
    private static final String FRONT = "Front";
    private static final String GROUND = "Ground";
    private static final String HOME = "Home";
    private static final String FOOTING = "Footing";
    private static final String SETTLED = "Settled";
    private static final String VILLAGE = "Village";
    private static final String KIND = "Kind";

    private final ResourceLocation styleId;
    private final VillageStyle style;
    private final ResourceLocation sect;
    private final int seed;
    /** The one that remembers it, none for those from before villages did. */
    private final Optional<Long> village;
    private final String kind;
    private final Direction front;
    private final int ground;
    private final boolean isHome;
    private final Footing footing;
    /** Whether something wild has found the height of the ground. */
    private boolean isSettled;

    BuildingPiece(StructureTemplateManager templates, ResourceLocation styleId, VillageStyle style, Placed placed, String kind, ResourceLocation sect, int seed, long village) {
        super(CTDVillages.BUILDING.get(), 0, templates, placed.building().template(), placed.building().template().toString(), settings(placed.front(), style, sect, seed), placed.corner());
        this.styleId = styleId;
        this.style = style;
        this.sect = sect;
        this.seed = seed;
        this.village = Optional.of(village);
        this.kind = kind;
        this.front = placed.front();
        this.ground = placed.ground();
        this.isHome = placed.isHome();
        this.footing = placed.footing();
    }

    public BuildingPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(CTDVillages.BUILDING.get(), tag, context.structureTemplateManager(), template -> settings(Direction.from2DDataValue(tag.getInt(FRONT)), style(context, tag), ResourceLocation.parse(tag.getString(SECT)), tag.getInt(SEED)));
        styleId = ResourceLocation.parse(tag.getString(STYLE));
        style = style(context, tag);
        sect = ResourceLocation.parse(tag.getString(SECT));
        seed = tag.getInt(SEED);
        village = tag.contains(VILLAGE) ? Optional.of(tag.getLong(VILLAGE)) : Optional.empty();
        kind = tag.getString(KIND);
        front = Direction.from2DDataValue(tag.getInt(FRONT));
        ground = tag.getInt(GROUND);
        isHome = tag.getBoolean(HOME);
        footing = Footing.values()[tag.getInt(FOOTING)];
        isSettled = tag.getBoolean(SETTLED);
    }

    private static VillageStyle style(StructurePieceSerializationContext context, CompoundTag tag) {
        return context.registryAccess().registryOrThrow(CTDRegistries.VILLAGE_STYLE).getOptional(ResourceLocation.parse(tag.getString(STYLE))).orElseThrow();
    }

    private static StructurePlaceSettings settings(Direction front, VillageStyle style, ResourceLocation sect, int seed) {
        Rotation turn = switch (front) {
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
        return new StructurePlaceSettings().setRotation(turn).setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING)
                .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK).addProcessor(new Refurnish(sect.getPath(), style.swaps(), seed));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString(STYLE, styleId.toString());
        tag.putString(SECT, sect.toString());
        tag.putInt(SEED, seed);
        village.ifPresent(id -> tag.putLong(VILLAGE, id));
        tag.putString(KIND, kind);
        tag.putInt(FRONT, front.get2DDataValue());
        tag.putInt(GROUND, ground);
        tag.putBoolean(HOME, isHome);
        tag.putInt(FOOTING, footing.ordinal());
        tag.putBoolean(SETTLED, isSettled);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        switch (footing) {
            case WILD -> settle(level);
            case FLAT, LONE, RAISED, THROUGH -> flatten(level, box);
            case STILTS -> raise(level, box);
            case OVER, TOWER, PIER, AFLOAT, ASTRIDE -> {
            }
        }
        village.filter(id -> !isWild()).ifPresent(id -> Villages.tell(level.getLevel(), id, sect, style.cut(), new House(kind, boundingBox, front, ground)));
        super.postProcess(level, structures, generator, random, box, chunk, pivot);
        if (footing == Footing.PIER) {
            prolong(level, box);
        }
    }

    /** Where the ground is only known once it is there. */
    private void settle(WorldGenLevel level) {
        if (!isSettled) {
            BlockPos middle = boundingBox.getCenter();
            move(0, Groundwork.natural(level, middle.getX(), middle.getZ()) + 1 - templatePosition.getY(), 0);
            isSettled = true;
        }
    }

    private void flatten(WorldGenLevel level, BoundingBox box) {
        int height = Math.max(HEADROOM, boundingBox.maxY() - ground);
        for (int x = Math.max(box.minX(), boundingBox.minX()); x <= Math.min(box.maxX(), boundingBox.maxX()); x++) {
            for (int z = Math.max(box.minZ(), boundingBox.minZ()); z <= Math.min(box.maxZ(), boundingBox.maxZ()); z++) {
                BlockPos at = new BlockPos(x, ground, z);
                Groundwork.clear(level, at, height);
                Groundwork.lay(level, at, style.materials().verge(), style.materials().foundation());
            }
        }
    }

    /** On planks, held here and there by a post. */
    private void raise(WorldGenLevel level, BoundingBox box) {
        for (BlockPos at : columns(box, ground)) {
            Groundwork.clear(level, at, Math.max(HEADROOM, boundingBox.maxY() - ground));
            level.setBlock(at, style.materials().verge(), Block.UPDATE_CLIENTS);
            if (isPost(at.getX(), boundingBox.minX(), boundingBox.maxX()) && isPost(at.getZ(), boundingBox.minZ(), boundingBox.maxZ())) {
                Groundwork.prop(level, at.atY(Math.min(ground, boundingBox.minY())), style.materials().soil());
            }
        }
    }

    private static boolean isPost(int at, int from, int to) {
        return at == to || (at - from) % VillagePlan.BAY == 0;
    }

    /** Its posts, to the bottom. */
    private void prolong(WorldGenLevel level, BoundingBox box) {
        for (BlockPos at : columns(box, boundingBox.minY())) {
            BlockState post = level.getBlockState(at);
            if (post.is(BlockTags.LOGS)) {
                Groundwork.prop(level, at, post);
            }
        }
    }

    private Iterable<BlockPos> columns(BoundingBox box, int y) {
        return BlockPos.betweenClosed(Math.max(box.minX(), boundingBox.minX()), y, Math.max(box.minZ(), boundingBox.minZ()), Math.min(box.maxX(), boundingBox.maxX()), y, Math.min(box.maxZ(), boundingBox.maxZ()));
    }

    /** The marks of tools/village/murim/kit.py: a villager, an animal by its id, or the rank of a member of the sect. */
    @Override
    protected void handleDataMarker(String name, BlockPos at, ServerLevelAccessor level, RandomSource random, BoundingBox box) {
        if (!box.isInside(at)) {
            return;
        }
        if (name.equals(Residents.VILLAGER)) {
            if (isHome) {
                Residents.villager(level, at, village, style.cut());
            }
        } else if (name.indexOf(ResourceLocation.NAMESPACE_SEPARATOR) >= 0) {
            Residents.animal(level, at, ResourceLocation.parse(name));
        } else {
            Residents.member(level, at, sect, name, village);
        }
    }

    boolean isWild() {
        return footing == Footing.WILD;
    }

    @Override
    public BoundingBox getBeardifierBox() {
        return boundingBox;
    }

    @Override
    public TerrainAdjustment getTerrainAdjustment() {
        return footing == Footing.FLAT || footing == Footing.LONE || footing == Footing.THROUGH ? TerrainAdjustment.BEARD_THIN : TerrainAdjustment.NONE;
    }

    @Override
    public int getGroundLevelDelta() {
        return ground + 1 - boundingBox.minY();
    }
}
