package net.ctd.ctdmod.combat.foe.boss.world;

import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** What keeps everyone in the middle of a place: a round wall and a ceiling that nobody sees. */
final class Enclosure {
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private Enclosure() {
    }

    /** @param arena where one can stand, from the middle @param gives what it takes the place of, besides the air */
    static void raise(ServerLevel level, BlockPos middle, int arena, int high, Predicate<BlockState> gives) {
        int wall = arena + 1;
        for (int x = -wall - 1; x <= wall + 1; x++) {
            for (int z = -wall - 1; z <= wall + 1; z++) {
                double far = Math.sqrt(x * x + z * z);
                if (far <= arena) {
                    put(level, middle.offset(x, high, z), gives);
                } else if (far <= wall + 0.8) {
                    for (int y = 0; y <= high; y++) {
                        put(level, middle.offset(x, y, z), gives);
                    }
                }
            }
        }
    }

    private static void put(ServerLevel level, BlockPos pos, Predicate<BlockState> gives) {
        BlockState there = level.getBlockState(pos);
        if (there.isAir() || gives.test(there)) {
            level.setBlock(pos, Blocks.BARRIER.defaultBlockState(), QUIET);
        }
    }
}
