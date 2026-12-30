package net.ctd.ctdmod.village.murim.block;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Tiles without steps, which turn the corners as stairs do. The steep one rises by a block. The gentle one rises by half a block:
 * its {@link #HALF} tells which half of the climb it is.
 */
public class RoofSlopeBlock extends StairBlock {
    /** Steps the shape is made of, low enough to walk up without jumping. */
    private static final int STEPS = 8;

    private final boolean gentle;
    private final Map<BlockState, VoxelShape> shapes;

    public RoofSlopeBlock(boolean gentle, BlockState base, Properties properties) {
        super(base, properties);
        this.gentle = gentle;
        this.shapes = getShapeForEachState(this::shape);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        // Nothing hangs upside down: only the gentle one has a second half
        return gentle || state == null || state.getValue(HALF) == Half.BOTTOM ? state
                : updateShape(state.setValue(HALF, Half.BOTTOM), state.getValue(FACING), state, context.getLevel(), context.getClickedPos(), context.getClickedPos());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state);
    }

    private VoxelShape shape(BlockState state) {
        double low = gentle && state.getValue(HALF) == Half.TOP ? 8 : 0;
        double rise = (gentle ? 8.0 : 16.0) / STEPS;
        VoxelShape shape = low > 0 ? box(0, 0, 0, 16, low, 16) : Shapes.empty();
        Direction high = state.getValue(FACING);
        for (int i = 0; i < STEPS; i++) {
            double from = 16.0 * i / STEPS;
            VoxelShape ahead = beyond(high, from);
            VoxelShape step = switch (state.getValue(SHAPE)) {
                case STRAIGHT -> ahead;
                case OUTER_LEFT -> Shapes.join(ahead, beyond(high.getCounterClockWise(), from), BooleanOp.AND);
                case OUTER_RIGHT -> Shapes.join(ahead, beyond(high.getClockWise(), from), BooleanOp.AND);
                case INNER_LEFT -> Shapes.or(ahead, beyond(high.getCounterClockWise(), from));
                case INNER_RIGHT -> Shapes.or(ahead, beyond(high.getClockWise(), from));
            };
            shape = Shapes.or(shape, Shapes.join(step, box(0, 0, 0, 16, low + rise * (i + 1), 16), BooleanOp.AND));
        }
        return shape.optimize();
    }

    /** What is further than this towards this side. */
    private static VoxelShape beyond(Direction side, double from) {
        return switch (side) {
            case EAST -> box(from, 0, 0, 16, 16, 16);
            case WEST -> box(0, 0, 0, 16 - from, 16, 16);
            case SOUTH -> box(0, 0, from, 16, 16, 16);
            default -> box(0, 0, 0, 16, 16, 16 - from);
        };
    }
}
