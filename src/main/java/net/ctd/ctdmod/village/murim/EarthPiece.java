package net.ctd.ctdmod.village.murim;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.core.definition.CTDVillages;
import net.ctd.ctdmod.village.murim.plan.Earthwork;
import net.ctd.ctdmod.village.murim.plan.VillageStyle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.neoforged.neoforge.common.world.PieceBeardifierModifier;

/** The land that is shaped for a village, in one chunk. */
public class EarthPiece extends StructurePiece implements PieceBeardifierModifier {
    /** One more column on each side, to see where the ground falls. */
    private static final int SIDE = 18;
    private static final byte NONE = -1;
    /** Under the new ground: soil, then no hole for a while. */
    private static final int SOIL = 3;
    private static final int WHOLE = 14;
    private static final int DEEPEST = 64;
    /** A fall this high has a wall, with a parapet and a light every few blocks. */
    private static final int FALL = 3;
    private static final int WATCH = 9;
    private static final String STYLE = "Style";
    private static final String LEVELS = "Levels";
    private static final String SLACKS = "Slacks";

    private final ResourceLocation styleId;
    private final VillageStyle style;
    /** Over the bottom of the box. */
    private final byte[] levels;
    private final byte[] slacks;

    private EarthPiece(ResourceLocation styleId, VillageStyle style, BoundingBox box, byte[] levels, byte[] slacks) {
        super(CTDVillages.EARTH.get(), 0, box);
        this.styleId = styleId;
        this.style = style;
        this.levels = levels;
        this.slacks = slacks;
    }

    public EarthPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(CTDVillages.EARTH.get(), tag);
        styleId = ResourceLocation.parse(tag.getString(STYLE));
        style = context.registryAccess().registryOrThrow(CTDRegistries.VILLAGE_STYLE).getOptional(styleId).orElseThrow();
        levels = tag.getByteArray(LEVELS);
        slacks = tag.getByteArray(SLACKS);
    }

    static List<EarthPiece> of(ResourceLocation styleId, VillageStyle style, Earthwork earth) {
        BoundingBox all = earth.bounds();
        List<EarthPiece> pieces = new ArrayList<>();
        ChunkPos.rangeClosed(new ChunkPos(all.minX() >> 4, all.minZ() >> 4), new ChunkPos(all.maxX() >> 4, all.maxZ() >> 4)).forEach(chunk -> of(styleId, style, earth, chunk).ifPresent(pieces::add));
        return pieces;
    }

    private static Optional<EarthPiece> of(ResourceLocation styleId, VillageStyle style, Earthwork earth, ChunkPos chunk) {
        Earthwork.Cell[] cells = new Earthwork.Cell[SIDE * SIDE];
        BoundingBox box = null;
        int low = Integer.MAX_VALUE;
        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                BlockPos at = chunk.getWorldPosition().offset(x - 1, 0, z - 1);
                Earthwork.Cell cell = earth.cell(at.getX(), at.getZ()).orElse(null);
                if (cell == null) {
                    continue;
                }
                cells[x * SIDE + z] = cell;
                low = Math.min(low, cell.level());
                if (new ChunkPos(at).equals(chunk)) {
                    BoundingBox here = new BoundingBox(at.atY(cell.level()));
                    box = box == null ? here : box.encapsulate(here);
                }
            }
        }
        if (box == null) {
            return Optional.empty();
        }
        byte[] levels = new byte[cells.length];
        byte[] slacks = new byte[cells.length];
        for (int i = 0; i < cells.length; i++) {
            levels[i] = cells[i] == null ? 0 : (byte) (cells[i].level() - low);
            slacks[i] = cells[i] == null ? NONE : (byte) cells[i].slack();
        }
        return Optional.of(new EarthPiece(styleId, style, new BoundingBox(box.minX(), low, box.minZ(), box.maxX(), box.maxY(), box.maxZ()), levels, slacks));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString(STYLE, styleId.toString());
        tag.putByteArray(LEVELS, levels);
        tag.putByteArray(SLACKS, slacks);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        for (int x = boundingBox.minX(); x <= boundingBox.maxX(); x++) {
            for (int z = boundingBox.minZ(); z <= boundingBox.maxZ(); z++) {
                Earthwork.Cell cell = cell(x, z);
                if (cell != null && x >= box.minX() && x <= box.maxX() && z >= box.minZ() && z <= box.maxZ()) {
                    shape(level, random, x, z, cell);
                }
            }
        }
    }

    private Earthwork.Cell cell(int x, int z) {
        int i = (x - (boundingBox.minX() >> 4 << 4) + 1) * SIDE + z - (boundingBox.minZ() >> 4 << 4) + 1;
        return slacks[i] == NONE ? null : new Earthwork.Cell(boundingBox.minY() + levels[i], slacks[i]);
    }

    private void shape(WorldGenLevel level, RandomSource random, int x, int z, Earthwork.Cell cell) {
        int natural = Groundwork.natural(level, x, z);
        int height = cell.height(natural);
        BlockPos top = new BlockPos(x, height, z);
        if (height == natural && !cell.isVillage()) {
            if (isCut(level, x, z, height)) {
                hold(level, random, top);
            }
            return;
        }
        VillageStyle.Materials materials = style.materials();
        BlockState grown = level.getBlockState(top.atY(natural));
        BlockState cover = !cell.isVillage() && (grown.is(BlockTags.DIRT) || grown.is(BlockTags.SAND)) ? grown : materials.verge();
        Groundwork.clear(level, top, Math.max(level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), natural + 1) - height);
        fill(level, top, materials.soil());
        level.setBlock(top, cover, Block.UPDATE_CLIENTS);
        hold(level, random, top);
    }

    /** Whether the land that stays there was dug away next to it. */
    private boolean isCut(WorldGenLevel level, int x, int z, int height) {
        return Direction.Plane.HORIZONTAL.stream().anyMatch(side -> {
            int natural = Groundwork.natural(level, x + side.getStepX(), z + side.getStepZ());
            Earthwork.Cell beside = cell(x + side.getStepX(), z + side.getStepZ());
            return beside != null && beside.height(natural) < natural && height - beside.height(natural) >= FALL;
        });
    }

    /** A wall there, with its parapet, if the ground falls next to it. */
    private void hold(WorldGenLevel level, RandomSource random, BlockPos top) {
        int low = lowest(level, top.getX(), top.getZ(), top.getY());
        if (top.getY() - low < FALL) {
            return;
        }
        VillageStyle.Materials materials = style.materials();
        for (BlockPos at : BlockPos.betweenClosed(top.atY(Math.max(low, top.getY() - DEEPEST)), top)) {
            level.setBlock(at, style.earth().wall().orElse(materials.wall()).getState(random, at), Block.UPDATE_CLIENTS);
        }
        level.setBlock(top.above(), Math.floorMod(top.getX() + top.getZ(), WATCH) == 0 ? materials.lamp() : materials.parapet(), Block.UPDATE_CLIENTS);
        Groundwork.settle(level, top.above());
    }

    /** The ground next to there, on its lowest side. */
    private int lowest(WorldGenLevel level, int x, int z, int height) {
        int low = height;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int besideX = x + side.getStepX();
            int besideZ = z + side.getStepZ();
            int natural = Groundwork.natural(level, besideX, besideZ);
            Earthwork.Cell beside = cell(besideX, besideZ);
            low = Math.min(low, beside == null ? natural : beside.height(natural));
        }
        return low;
    }

    private static void fill(WorldGenLevel level, BlockPos top, BlockState soil) {
        BlockPos.MutableBlockPos at = top.mutable();
        for (int i = 1; i <= DEEPEST && at.getY() > level.getMinBuildHeight(); i++) {
            boolean isHole = !level.getBlockState(at.move(0, -1, 0)).isSolid();
            if (!isHole && i > WHOLE) {
                return;
            }
            if (isHole || i <= SOIL) {
                level.setBlock(at, i <= SOIL ? soil : Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    public BoundingBox getBeardifierBox() {
        return boundingBox;
    }

    @Override
    public TerrainAdjustment getTerrainAdjustment() {
        return TerrainAdjustment.NONE;
    }

    @Override
    public int getGroundLevelDelta() {
        return 0;
    }
}
