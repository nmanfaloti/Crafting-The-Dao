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
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The crossed arms that carry the edge of a roof, before a post. They reach out the way the block faces. */
public class BracketBlock extends HorizontalDirectionalBlock {
    private static final MapCodec<BracketBlock> CODEC = simpleCodec(BracketBlock::new);
    private static final VoxelShape NORTH = Shapes.or(box(5, 0, 11, 11, 4, 16), box(1, 4, 5, 15, 9, 16), box(0, 9, 0, 16, 16, 16));
    private static final VoxelShape SOUTH = Shapes.or(box(5, 0, 0, 11, 4, 5), box(1, 4, 0, 15, 9, 11), box(0, 9, 0, 16, 16, 16));
    private static final VoxelShape WEST = Shapes.or(box(11, 0, 5, 16, 4, 11), box(5, 4, 1, 16, 9, 15), box(0, 9, 0, 16, 16, 16));
    private static final VoxelShape EAST = Shapes.or(box(0, 0, 5, 5, 4, 11), box(0, 4, 1, 11, 9, 15), box(0, 9, 0, 16, 16, 16));

    public BracketBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<BracketBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** Away from the post it is set against. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        return defaultBlockState().setValue(FACING, side.getAxis().isHorizontal() ? side : context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            default -> EAST;
        };
    }

    /** The game takes what is not a full block for a way through. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
