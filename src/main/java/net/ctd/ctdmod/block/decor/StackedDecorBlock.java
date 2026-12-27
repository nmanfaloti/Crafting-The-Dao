package net.ctd.ctdmod.block.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** A cabinet: stacked, it makes one tall piece of furniture; free above, its top carries a few objects. */
public class StackedDecorBlock extends DecorBlock {
    public static final EnumProperty<Top> TOP = EnumProperty.create("top", Top.class);

    public enum Top implements StringRepresentable {
        /** The same cabinet goes on above. */
        COVERED("covered"),
        /** Something else stands on it. */
        BARE("bare"),
        DRESSED("dressed");

        private final String name;

        Top(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public StackedDecorBlock(Properties properties, double[]... boxes) {
        super(properties, Ambience.NONE, boxes);
        registerDefaultState(defaultBlockState().setValue(TOP, Top.DRESSED));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TOP);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return topped(super.getStateForPlacement(context), context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return side == Direction.UP ? topped(state, level, pos) : state;
    }

    private BlockState topped(BlockState state, BlockGetter level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        boolean same = above.is(this) && above.getValue(FACING) == state.getValue(FACING);
        return state.setValue(TOP, same ? Top.COVERED : above.isAir() ? Top.DRESSED : Top.BARE);
    }
}
