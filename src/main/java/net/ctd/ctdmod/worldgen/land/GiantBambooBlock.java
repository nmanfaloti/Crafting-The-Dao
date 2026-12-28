package net.ctd.ctdmod.worldgen.land;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A piece of giant bamboo. Side by side, several make one round stalk: each knows which of its sides go on in the next block. */
public class GiantBambooBlock extends Block {
    /** The ring between two lengths of the stalk. */
    public static final BooleanProperty JOINT = BooleanProperty.create("joint");
    private static final Map<Direction, BooleanProperty> SIDES = PipeBlock.PROPERTY_BY_DIRECTION;
    private static final int LENGTH = 4;

    public GiantBambooBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any().setValue(JOINT, true);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            state = state.setValue(SIDES.get(side), false);
        }
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(JOINT);
        Direction.Plane.HORIZONTAL.forEach(side -> builder.add(SIDES.get(side)));
    }

    /** @param from where its rings are counted from: those of one stalk are all at the same height */
    public static boolean isJoint(int y, int from) {
        return Math.floorMod(y - from, LENGTH) == 0;
    }

    static BlockState joined(BlockState state, Direction side, boolean goesOn) {
        return state.setValue(SIDES.get(side), goesOn);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        BlockGetter level = context.getLevel();
        BlockState state = defaultBlockState().setValue(JOINT, isJoint(pos.getY(), 0));
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState beside = level.getBlockState(pos.relative(side));
            if (beside.is(this)) {
                state = joined(state, side, true).setValue(JOINT, beside.getValue(JOINT));
            }
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState beside, LevelAccessor level, BlockPos pos, BlockPos besidePos) {
        return side.getAxis().isHorizontal() ? joined(state, side, beside.is(this)) : state;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = state;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            turned = joined(turned, rotation.rotate(side), state.getValue(SIDES.get(side)));
        }
        return turned;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState turned = state;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            turned = joined(turned, mirror.mirror(side), state.getValue(SIDES.get(side)));
        }
        return turned;
    }
}
