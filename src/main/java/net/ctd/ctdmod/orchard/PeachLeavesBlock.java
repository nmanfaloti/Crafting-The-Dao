package net.ctd.ctdmod.orchard;

import net.ctd.ctdmod.core.definition.CTDOrchard;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.CherryLeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Those of the cherry tree of the game, under which peaches come. Leaves that a player put there give none. */
public class PeachLeavesBlock extends CherryLeavesBlock {
    public PeachLeavesBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(PERSISTENT);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.randomTick(state, level, pos, random);
        BlockPos under = pos.below();
        if (state.getValue(DISTANCE) < DECAY_DISTANCE && !state.getValue(PERSISTENT) && random.nextFloat() < OrchardSettings.FLOWER
                && level.isAreaLoaded(pos, OrchardSettings.APART) && level.isEmptyBlock(under) && level.isEmptyBlock(under.below()) && isAlone(level, under)) {
            level.setBlockAndUpdate(under, CTDOrchard.PEACH_FRUIT.get().defaultBlockState());
        }
    }

    private static boolean isAlone(ServerLevel level, BlockPos fruit) {
        int apart = OrchardSettings.APART;
        return BlockPos.betweenClosedStream(fruit.offset(-apart, -1, -apart), fruit.offset(apart, 1, apart))
                .noneMatch(near -> level.getBlockState(near).is(CTDOrchard.PEACH_FRUIT.get()));
    }
}
