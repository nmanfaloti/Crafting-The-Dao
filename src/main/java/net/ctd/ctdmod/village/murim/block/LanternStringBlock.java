package net.ctd.ctdmod.village.murim.block;

import java.util.function.UnaryOperator;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A length of string over a street, with a small lantern every other block. Its ends are tied to what stands beside them. */
public class LanternStringBlock extends Block implements Swaying {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty LANTERN = BooleanProperty.create("lantern");
    /** Tied on the west or on the north. */
    public static final BooleanProperty START = BooleanProperty.create("start");
    /** Tied on the east or on the south. */
    public static final BooleanProperty END = BooleanProperty.create("end");
    private static final VoxelShape STRING_X = box(0, 14, 7, 16, 16, 9);
    private static final VoxelShape STRING_Z = box(7, 14, 0, 9, 16, 16);
    private static final VoxelShape WITH_LANTERN = box(5, 3, 5, 11, 16, 11);

    public LanternStringBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X).setValue(LANTERN, true).setValue(START, false).setValue(END, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, LANTERN, START, END);
    }

    /** It leaves the wall it is set against. Elsewhere it crosses the way of the one who places it. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        Direction.Axis axis = side.getAxis().isHorizontal() ? side.getAxis() : context.getHorizontalDirection().getClockWise().getAxis();
        BlockState next = context.getLevel().getBlockState(context.getClickedPos().relative(side.getOpposite()));
        BlockState state = defaultBlockState().setValue(AXIS, axis).setValue(LANTERN, !(next.is(this) && next.getValue(LANTERN)));
        for (Direction end : Direction.Plane.HORIZONTAL) {
            BlockPos beside = context.getClickedPos().relative(end);
            state = tie(state, end, context.getLevel().getBlockState(beside), context.getLevel(), beside);
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos beside) {
        return tie(state, side, neighbor, level, beside);
    }

    private BlockState tie(BlockState state, Direction side, BlockState neighbor, BlockGetter level, BlockPos beside) {
        return side.getAxis() == state.getValue(AXIS) ? state.setValue(end(side), !neighbor.is(this) && !neighbor.getCollisionShape(level, beside).isEmpty()) : state;
    }

    private static BooleanProperty end(Direction side) {
        return side.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? START : END;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(LANTERN) ? WITH_LANTERN : state.getValue(AXIS) == Direction.Axis.X ? STRING_X : STRING_Z;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return turned(state, rotation::rotate);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return turned(state, mirror::mirror);
    }

    private static BlockState turned(BlockState state, UnaryOperator<Direction> turn) {
        Direction start = turn.apply(Direction.get(Direction.AxisDirection.NEGATIVE, state.getValue(AXIS)));
        return state.setValue(AXIS, start.getAxis()).setValue(end(start), state.getValue(START)).setValue(end(start.getOpposite()), state.getValue(END));
    }

    @Override
    public String swinging(BlockState state) {
        return state.getValue(LANTERN) ? "lantern_string_lantern" : null;
    }

    @Override
    public String still(BlockState state) {
        String tied = state.getValue(START) ? state.getValue(END) ? "_both" : "_start" : state.getValue(END) ? "_end" : "";
        return "lantern_string" + tied;
    }

    @Override
    public float turn(BlockState state) {
        return state.getValue(AXIS) == Direction.Axis.X ? 0 : 90;
    }

    @Override
    public double pivot() {
        return 15 / 16.0;
    }
}
