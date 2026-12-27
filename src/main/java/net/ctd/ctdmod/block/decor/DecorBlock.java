package net.ctd.ctdmod.block.decor;

import java.util.EnumMap;
import java.util.Map;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A piece of furniture turned to the one who places it. Its model is baked in the chunk and its effect comes from
 * {@link #animateTick}, so it has no block entity and costs nothing when nobody is near.
 */
public class DecorBlock extends HorizontalDirectionalBlock {
    /** What floats around the block; called on the client only. */
    @FunctionalInterface
    public interface Ambience {
        Ambience NONE = (level, pos, random) -> { };

        void tick(Level level, BlockPos pos, RandomSource random);
    }

    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
    private final Ambience ambience;

    /** @param boxes the outline, front to the south, as {x1, y1, z1, x2, y2, z2} in sixteenths of a block */
    public DecorBlock(Properties properties, Ambience ambience, double[]... boxes) {
        super(properties);
        this.ambience = ambience;
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape shape = Shapes.empty();
            for (double[] b : boxes) {
                shape = Shapes.or(shape, switch (facing) {
                    case WEST -> Block.box(16 - b[5], b[1], b[0], 16 - b[2], b[4], b[3]);
                    case NORTH -> Block.box(16 - b[3], b[1], 16 - b[5], 16 - b[0], b[4], 16 - b[2]);
                    case EAST -> Block.box(b[2], b[1], 16 - b[3], b[5], b[4], 16 - b[0]);
                    default -> Block.box(b[0], b[1], b[2], b[3], b[4], b[5]);
                });
            }
            shapes.put(facing, shape);
        }
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.SOUTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        throw new UnsupportedOperationException("The shape and the effect of a decoration are code");
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state.getValue(FACING));
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        ambience.tick(level, pos, random);
    }
}
