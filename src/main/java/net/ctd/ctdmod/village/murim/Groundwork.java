package net.ctd.ctdmod.village.murim;

import java.util.Set;
import java.util.function.Function;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Makes the ground flat, column by column: the shape of the land only comes close to what is built on it. */
final class Groundwork {
    private static final int DEEPEST = 24;

    private Groundwork() {
    }

    /** @param at the top of the ground @param below what fills the void under it */
    static void lay(WorldGenLevel level, BlockPos at, BlockState top, BlockState below) {
        lay(level, at, top, pos -> below);
    }

    static void lay(WorldGenLevel level, BlockPos at, BlockState top, Function<BlockPos, BlockState> below) {
        level.setBlock(at, top, Block.UPDATE_CLIENTS);
        BlockPos.MutableBlockPos down = at.mutable();
        for (int i = 0; i < DEEPEST && !level.getBlockState(down.move(0, -1, 0)).isSolid(); i++) {
            level.setBlock(down, below.apply(down), Block.UPDATE_CLIENTS);
        }
    }

    /** From under there to the bottom, if something holds it from above. */
    static void prop(WorldGenLevel level, BlockPos at, BlockState post) {
        BlockPos.MutableBlockPos down = at.mutable();
        for (int i = 0; i < DEEPEST && !level.getBlockState(down.move(0, -1, 0)).isSolid(); i++) {
            level.setBlock(down, post, Block.UPDATE_CLIENTS);
        }
    }

    /** The highest block of the ground, before anything was built or dug there. */
    static int natural(WorldGenLevel level, int x, int z) {
        // Only a world being made keeps the height of its first ground
        return level.getHeight(level instanceof WorldGenRegion ? Heightmap.Types.OCEAN_FLOOR_WG : Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
    }

    /** Fills the lakes of lava around: the houses are made of wood. */
    static void quench(WorldGenLevel level, BoundingBox where, BlockState top, BlockState below) {
        for (BlockPos at : BlockPos.betweenClosed(where.minX(), where.minY(), where.minZ(), where.maxX(), where.maxY(), where.maxZ())) {
            if (level.getFluidState(at).is(FluidTags.LAVA)) {
                level.setBlock(at, level.isEmptyBlock(at.above()) ? top : below, Block.UPDATE_CLIENTS);
            }
        }
    }

    /** A chunk being made expects an entity from every block that can have one. Those that have none in their state must be crossed out, or it complains. */
    static void forget(WorldGenLevel level, ChunkPos chunk) {
        if (level.getChunk(chunk.x, chunk.z) instanceof ProtoChunk made) {
            for (BlockPos at : Set.copyOf(made.getBlockEntitiesPos())) {
                BlockState state = made.getBlockState(at);
                if (state.getBlock() instanceof EntityBlock block && block.newBlockEntity(at, state) == null) {
                    made.removeBlockEntity(at);
                }
            }
        }
    }

    /** In a chunk being made, a block only sees its neighbours once they are all there. Elsewhere it already has. */
    static void settle(WorldGenLevel level, BlockPos at) {
        if (level.getChunk(at) instanceof ProtoChunk made) {
            made.markPosForPostprocessing(at);
        }
    }

    /** Removes what is over the ground. */
    static void clear(WorldGenLevel level, BlockPos ground, int height) {
        BlockPos.MutableBlockPos up = ground.mutable();
        for (int i = 0; i < height; i++) {
            if (!level.isEmptyBlock(up.move(0, 1, 0))) {
                level.setBlock(up, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }
}
