package net.ctd.ctdmod.village.murim.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A sloping cloth, high on the side it faces. Two of them make a slope of one block; the lower edge has a hem. */
public class AwningBlock extends HorizontalDirectionalBlock {
    private static final MapCodec<AwningBlock> CODEC = simpleCodec(AwningBlock::new);
    /** Which half of the slope it is. */
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
    public static final BooleanProperty VALANCE = BooleanProperty.create("valance");
    private static final VoxelShape LOW = box(0, 0, 0, 16, 4, 16);
    private static final VoxelShape HIGH = box(0, 8, 0, 16, 12, 16);

    public AwningBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HALF, Half.BOTTOM).setValue(VALANCE, true));
    }

    @Override
    protected MapCodec<AwningBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, VALANCE);
    }

    /** Against a wall, its high side is on the wall. Next to another, it goes on with its slope. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Direction side = context.getClickedFace();
        BlockState clicked = context.getLevel().getBlockState(pos.relative(side.getOpposite()));
        BlockState state = defaultBlockState();
        if (clicked.is(this) && side.getAxis().isHorizontal()) {
            Direction facing = clicked.getValue(FACING);
            Half half = facing.getAxis() == side.getAxis() ? side == facing ? Half.TOP : Half.BOTTOM : clicked.getValue(HALF);
            state = state.setValue(FACING, facing).setValue(HALF, half);
        } else {
            boolean upper = context.getClickLocation().y - pos.getY() > 0.5;
            state = state.setValue(FACING, side.getAxis().isHorizontal() ? side.getOpposite() : context.getHorizontalDirection()).setValue(HALF, upper ? Half.TOP : Half.BOTTOM);
        }
        return state.setValue(VALANCE, hemmed(state, context.getLevel().getBlockState(pos.relative(state.getValue(FACING).getOpposite()))));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return side == state.getValue(FACING).getOpposite() ? state.setValue(VALANCE, hemmed(state, neighbor)) : state;
    }

    private boolean hemmed(BlockState state, BlockState below) {
        return state.getValue(HALF) == Half.BOTTOM || !(below.getBlock() instanceof AwningBlock) || below.getValue(HALF) != Half.BOTTOM || below.getValue(FACING) != state.getValue(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HALF) == Half.TOP ? HIGH : LOW;
    }

    /** The game takes what is not a full block for a way through. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
