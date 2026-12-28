package net.ctd.ctdmod.worldgen.landmark;

import net.ctd.ctdmod.core.definition.CTDLandmarks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** Old stone steps that follow a slope, with a low wall and lanterns on both sides. */
public class StairwayPiece extends StructurePiece {
    private static final int HALF = 2;
    private static final int LANTERNS = 8;
    private static final int HEADROOM = 6;

    private final BlockPos foot;
    private final Direction up;
    private final int[] heights;

    StairwayPiece(BlockPos foot, Direction up, int[] heights) {
        super(CTDLandmarks.STAIRWAY.get(), 0, box(foot, up, heights));
        this.foot = foot;
        this.up = up;
        this.heights = heights;
    }

    public StairwayPiece(CompoundTag tag) {
        super(CTDLandmarks.STAIRWAY.get(), tag);
        foot = NbtUtils.readBlockPos(tag, "Foot").orElse(BlockPos.ZERO);
        up = Direction.from2DDataValue(tag.getInt("Up"));
        heights = tag.getIntArray("Heights");
    }

    private static BoundingBox box(BlockPos foot, Direction up, int[] heights) {
        Direction side = up.getClockWise();
        BlockPos end = foot.relative(up, heights.length - 1);
        return BoundingBox.fromCorners(foot.relative(side, HALF).below(4), end.relative(side, -HALF).atY(heights[heights.length - 1] + HEADROOM));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.put("Foot", NbtUtils.writeBlockPos(foot));
        tag.putInt("Up", up.get2DDataValue());
        tag.putIntArray("Heights", heights);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        Direction side = up.getClockWise();
        for (int step = 0; step < heights.length; step++) {
            boolean climbs = step > 0 && heights[step] > heights[step - 1];
            for (int across = -HALF; across <= HALF; across++) {
                BlockPos at = foot.relative(up, step).relative(side, across).atY(heights[step]);
                if (!box.isInside(at)) {
                    continue;
                }
                for (int above = 1; above <= HEADROOM; above++) {
                    level.setBlock(at.above(above), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                int worn = (int) Math.floorMod(Mth.getSeed(at) >> 16, 100L);
                boolean wall = Math.abs(across) == HALF;
                level.setBlock(at, !wall && climbs ? stairs(worn) : bricks(worn), Block.UPDATE_CLIENTS);
                LandmarkPiece.root(level, at, Blocks.COBBLESTONE.defaultBlockState());
                if (wall) {
                    boolean lit = step % LANTERNS == 4;
                    level.setBlock(at.above(), lit ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : (worn < 40 ? Blocks.MOSSY_STONE_BRICK_SLAB : Blocks.STONE_BRICK_SLAB).defaultBlockState(), Block.UPDATE_CLIENTS);
                    if (lit) {
                        level.setBlock(at.above(2), Blocks.LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    private BlockState stairs(int worn) {
        return (worn < 35 ? Blocks.MOSSY_STONE_BRICK_STAIRS : worn < 50 ? Blocks.COBBLESTONE_STAIRS : Blocks.STONE_BRICK_STAIRS).defaultBlockState().setValue(StairBlock.FACING, up);
    }

    private static BlockState bricks(int worn) {
        return (worn < 30 ? Blocks.MOSSY_STONE_BRICKS : worn < 45 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState();
    }
}
