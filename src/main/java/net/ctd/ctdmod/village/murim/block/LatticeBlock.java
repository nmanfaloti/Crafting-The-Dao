package net.ctd.ctdmod.village.murim.block;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A window that leaves no gap beside a sliding door in the same wall. */
public class LatticeBlock extends IronBarsBlock {
    public LatticeBlock(Properties properties) {
        super(properties);
    }

    private static boolean isInLine(BlockState other, Direction side) {
        return other.getBlock() instanceof SlidingDoorBlock && other.getValue(SlidingDoorBlock.FACING).getAxis() != side.getAxis();
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (state != null && isInLine(context.getLevel().getBlockState(context.getClickedPos().relative(side)), side)) {
                state = state.setValue(PROPERTY_BY_DIRECTION.get(side), true);
            }
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos beside) {
        BlockState next = super.updateShape(state, side, neighbor, level, pos, beside);
        return side.getAxis().isHorizontal() && isInLine(neighbor, side) ? next.setValue(PROPERTY_BY_DIRECTION.get(side), true) : next;
    }
}
