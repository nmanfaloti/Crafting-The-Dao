package net.ctd.ctdmod.village.murim.furniture;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A small thing put on something. Over a low table, or anything half a block high, it comes down to it. */
public class TabletopBlock extends FurnitureBlock {
    public static final BooleanProperty LOW = BooleanProperty.create("low");
    /** Sixteenths of a block, and the same in blocks. */
    private static final double DROP = 8;
    private static final double HALF_BLOCK = 0.5;

    private final Map<Direction, VoxelShape> lowShapes;
    private final MapCodec<TabletopBlock> codec;

    public TabletopBlock(Outline outline, Properties properties) {
        super(outline, Role.DECOR, properties);
        this.lowShapes = shapes(outline.lowered(DROP));
        this.codec = simpleCodec(p -> new TabletopBlock(outline, p));
        registerDefaultState(defaultBlockState().setValue(LOW, false));
    }

    @Override
    protected MapCodec<TabletopBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LOW);
    }

    private static boolean overLow(BlockGetter level, BlockPos pos) {
        VoxelShape under = level.getBlockState(pos.below()).getCollisionShape(level, pos.below());
        return !under.isEmpty() && under.max(Direction.Axis.Y) == HALF_BLOCK;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return super.getStateForPlacement(context).setValue(LOW, overLow(context.getLevel(), context.getClickedPos()));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return overLow(level, pos) || canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos beside) {
        if (side != Direction.DOWN) {
            return state;
        }
        return canSurvive(state, level, pos) ? state.setValue(LOW, overLow(level, pos)) : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(LOW) ? lowShapes.get(state.getValue(FACING)) : super.getShape(state, level, pos, context);
    }
}
