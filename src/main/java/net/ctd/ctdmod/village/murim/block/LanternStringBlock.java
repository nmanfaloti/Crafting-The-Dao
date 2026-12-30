package net.ctd.ctdmod.village.murim.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A length of string over a street, with a small lantern every other block. */
public class LanternStringBlock extends Block implements Swaying {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty LANTERN = BooleanProperty.create("lantern");
    private static final VoxelShape STRING_X = box(0, 14, 7, 16, 16, 9);
    private static final VoxelShape STRING_Z = box(7, 14, 0, 9, 16, 16);
    private static final VoxelShape WITH_LANTERN = box(5, 3, 5, 11, 16, 11);

    public LanternStringBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X).setValue(LANTERN, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, LANTERN);
    }

    /** It leaves the wall it is set against. Elsewhere it crosses the way of the one who places it. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        Direction.Axis axis = side.getAxis().isHorizontal() ? side.getAxis() : context.getHorizontalDirection().getClockWise().getAxis();
        BlockState next = context.getLevel().getBlockState(context.getClickedPos().relative(side.getOpposite()));
        return defaultBlockState().setValue(AXIS, axis).setValue(LANTERN, !(next.is(this) && next.getValue(LANTERN)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(LANTERN) ? WITH_LANTERN : state.getValue(AXIS) == Direction.Axis.X ? STRING_X : STRING_Z;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90 ? state.cycle(AXIS) : state;
    }

    @Override
    public String swinging(BlockState state) {
        return state.getValue(LANTERN) ? "lantern_string_lantern" : null;
    }

    @Override
    public String still(BlockState state) {
        return "lantern_string";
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
