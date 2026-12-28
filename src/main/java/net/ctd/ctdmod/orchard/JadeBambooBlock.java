package net.ctd.ctdmod.orchard;

import javax.annotation.Nullable;
import net.ctd.ctdmod.forge.ForgeElement;
import net.ctd.ctdmod.garden.Garden;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BambooLeaves;

/** The bamboo of the game, of jade: the Qi of its soil hastens it, not bone meal. The game's own only knows itself, so what looks at its neighbours is written again. */
public class JadeBambooBlock extends BambooStalkBlock {
    public JadeBambooBlock(Properties properties) {
        super(properties);
    }

    /** The top of a stalk shines. */
    public static int light(BlockState state) {
        return state.getValue(LEAVES) == BambooLeaves.LARGE ? OrchardSettings.BAMBOO_LIGHT : 0;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState ground = level.getBlockState(pos.below());
        return ground.is(this) || ground.is(BlockTags.BAMBOO_PLANTABLE_ON);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!level.getFluidState(pos).isEmpty() || !canSurvive(defaultBlockState(), level, pos)) {
            return null;
        }
        BlockState under = level.getBlockState(pos.below());
        return defaultBlockState().setValue(AGE, under.is(this) ? under.getValue(AGE) : 0);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(STAGE) != 0 || !level.isEmptyBlock(pos.above()) || level.getRawBrightness(pos.above(), 0) < 9) {
            return;
        }
        int high = getHeightBelowUpToMax(level, pos) + 1;
        if (high < OrchardSettings.BAMBOO_HIGH && random.nextFloat() < OrchardSettings.BAMBOO * Garden.speed(level, pos.below(high - 1), ForgeElement.WOOD)) {
            growBamboo(state, level, pos, random, high);
        }
    }

    @Override
    protected void growBamboo(BlockState state, Level level, BlockPos pos, RandomSource random, int high) {
        BlockState under = level.getBlockState(pos.below());
        BlockState lower = level.getBlockState(pos.below(2));
        BambooLeaves leaves = BambooLeaves.SMALL;
        if (under.is(this) && under.getValue(LEAVES) != BambooLeaves.NONE) {
            leaves = BambooLeaves.LARGE;
            if (lower.is(this)) {
                level.setBlock(pos.below(), under.setValue(LEAVES, BambooLeaves.SMALL), Block.UPDATE_ALL);
                level.setBlock(pos.below(2), lower.setValue(LEAVES, BambooLeaves.NONE), Block.UPDATE_ALL);
            }
        }
        boolean done = high >= OrchardSettings.BAMBOO_HIGH - 1 || high >= 9 && random.nextFloat() < 0.25f;
        level.setBlock(pos.above(), defaultBlockState().setValue(AGE, state.getValue(AGE) == 1 || lower.is(this) ? 1 : 0)
                .setValue(LEAVES, leaves).setValue(STAGE, done ? 1 : 0), Block.UPDATE_ALL);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState near, LevelAccessor level, BlockPos pos, BlockPos nearPos) {
        if (!canSurvive(state, level, pos)) {
            level.scheduleTick(pos, this, 1);
        }
        return side == Direction.UP && near.is(this) && near.getValue(AGE) > state.getValue(AGE) ? state.setValue(AGE, 1) : state;
    }

    @Override
    protected int getHeightBelowUpToMax(BlockGetter level, BlockPos pos) {
        int high = 0;
        while (high < MAX_HEIGHT && level.getBlockState(pos.below(high + 1)).is(this)) {
            high++;
        }
        return high;
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return false;
    }
}
