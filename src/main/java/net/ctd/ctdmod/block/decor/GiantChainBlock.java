package net.ctd.ctdmod.block.decor;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One link of a giant chain; it goes out of its block to hold the next one, {@code step} blocks further. Placed while sneaking, it climbs. */
public class GiantChainBlock extends Block {
    public static final EnumProperty<Shape> SHAPE = EnumProperty.create("shape", Shape.class);
    /** Turned a quarter around the chain: every other link. */
    public static final BooleanProperty ODD = BooleanProperty.create("odd");

    public enum Shape implements StringRepresentable {
        X("x", box(0, 3, 3, 16, 13, 13)),
        Y("y", box(3, 0, 3, 13, 16, 13)),
        Z("z", box(3, 3, 0, 13, 13, 16)),
        UP_NORTH("up_north", box(2, 2, 2, 14, 14, 14)),
        UP_SOUTH("up_south", box(2, 2, 2, 14, 14, 14)),
        UP_EAST("up_east", box(2, 2, 2, 14, 14, 14)),
        UP_WEST("up_west", box(2, 2, 2, 14, 14, 14));

        private final String name;
        private final VoxelShape outline;

        Shape(String name, VoxelShape outline) {
            this.name = name;
            this.outline = outline;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        private static Shape climbing(Direction to) {
            return switch (to) {
                case NORTH -> UP_NORTH;
                case SOUTH -> UP_SOUTH;
                case EAST -> UP_EAST;
                default -> UP_WEST;
            };
        }
    }

    private final int step;

    public GiantChainBlock(Properties properties, int step) {
        super(properties);
        this.step = step;
        registerDefaultState(defaultBlockState().setValue(SHAPE, Shape.Y).setValue(ODD, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        throw new UnsupportedOperationException("The step of a chain is code");
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SHAPE, ODD);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Direction.Axis axis = context.getClickedFace().getAxis();
        Shape shape = context.isSecondaryUseActive() ? Shape.climbing(context.getHorizontalDirection()) : switch (axis) {
            case X -> Shape.X;
            case Y -> Shape.Y;
            case Z -> Shape.Z;
        };
        int along = context.isSecondaryUseActive() ? pos.getY() : pos.get(axis);
        return defaultBlockState().setValue(SHAPE, shape).setValue(ODD, Math.floorMod(Math.floorDiv(along, step), 2) == 1);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SHAPE).outline;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
