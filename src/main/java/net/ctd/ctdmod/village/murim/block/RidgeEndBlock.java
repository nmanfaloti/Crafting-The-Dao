package net.ctd.ctdmod.village.murim.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The end of a ridge, which rises towards the way it faces. */
public class RidgeEndBlock extends HorizontalDirectionalBlock {
    private static final MapCodec<RidgeEndBlock> CODEC = simpleCodec(RidgeEndBlock::new);

    public RidgeEndBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<RidgeEndBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** Away from the ridge it ends, if there is one. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState behind = context.getLevel().getBlockState(context.getClickedPos().relative(side.getOpposite()));
            if (behind.getBlock() instanceof RidgeBlock && behind.getValue(RidgeBlock.AXIS) == side.getAxis()) {
                return defaultBlockState().setValue(FACING, side);
            }
        }
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.X ? RidgeBlock.ALONG_X : RidgeBlock.ALONG_Z;
    }

    /** The game takes what is not a full block for a way through. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
