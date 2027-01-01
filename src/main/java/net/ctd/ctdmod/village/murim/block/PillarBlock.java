package net.ctd.ctdmod.village.murim.block;

import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A round post, thinner than a block. Upright, it reaches out to the walls, the windows, the doors and the fences beside it, which hold to it as to a full block. */
public class PillarBlock extends RotatedPillarBlock {
    /** What closes the gap between the post and the block on one side. */
    public enum Joint implements StringRepresentable {
        NONE, RAIL, WALL;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final Map<Direction, EnumProperty<Joint>> JOINTS = Map.of(
            Direction.NORTH, EnumProperty.create("north", Joint.class), Direction.SOUTH, EnumProperty.create("south", Joint.class),
            Direction.WEST, EnumProperty.create("west", Joint.class), Direction.EAST, EnumProperty.create("east", Joint.class));

    private static final VoxelShape ALONG_X = box(0, 2, 2, 16, 14, 14);
    private static final VoxelShape ALONG_Y = box(2, 0, 2, 14, 16, 14);
    private static final VoxelShape ALONG_Z = box(2, 2, 0, 14, 14, 16);

    private final Map<BlockState, VoxelShape> shapes;

    public PillarBlock(Properties properties) {
        super(properties);
        BlockState state = defaultBlockState();
        for (EnumProperty<Joint> joint : JOINTS.values()) {
            state = state.setValue(joint, Joint.NONE);
        }
        registerDefaultState(state);
        shapes = getShapeForEachState(PillarBlock::shape);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        JOINTS.values().forEach(builder::add);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        for (Direction side : JOINTS.keySet()) {
            BlockPos beside = context.getClickedPos().relative(side);
            state = join(state, side, context.getLevel().getBlockState(beside), context.getLevel(), beside);
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos beside) {
        return side.getAxis().isVertical() ? state : join(state, side, neighbor, level, beside);
    }

    private static BlockState join(BlockState state, Direction side, BlockState neighbor, BlockGetter level, BlockPos beside) {
        return state.setValue(JOINTS.get(side), state.getValue(AXIS) == Direction.Axis.Y ? joint(side, neighbor, level, beside) : Joint.NONE);
    }

    private static Joint joint(Direction side, BlockState neighbor, BlockGetter level, BlockPos beside) {
        Block block = neighbor.getBlock();
        if (block instanceof PillarBlock) {
            return Joint.NONE;
        }
        if (block instanceof FenceBlock || block instanceof FenceGateBlock && neighbor.getValue(FenceGateBlock.FACING).getAxis() != side.getAxis()) {
            return Joint.RAIL;
        }
        boolean wall = block instanceof IronBarsBlock || block instanceof DoorBlock && neighbor.getValue(DoorBlock.FACING).getAxis() != side.getAxis()
                || neighbor.isFaceSturdy(level, beside, side.getOpposite());
        return wall ? Joint.WALL : Joint.NONE;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = super.rotate(state, rotation);
        for (Direction side : JOINTS.keySet()) {
            turned = turned.setValue(JOINTS.get(rotation.rotate(side)), state.getValue(JOINTS.get(side)));
        }
        return turned;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState turned = state;
        for (Direction side : JOINTS.keySet()) {
            turned = turned.setValue(JOINTS.get(mirror.mirror(side)), state.getValue(JOINTS.get(side)));
        }
        return turned;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state);
    }

    /** Windows and fences only hold to full faces. */
    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.block();
    }

    private static VoxelShape shape(BlockState state) {
        VoxelShape shape = switch (state.getValue(AXIS)) {
            case X -> ALONG_X;
            case Y -> ALONG_Y;
            case Z -> ALONG_Z;
        };
        for (Direction side : JOINTS.keySet()) {
            shape = switch (state.getValue(JOINTS.get(side))) {
                case NONE -> shape;
                case RAIL -> Shapes.or(shape, reach(side, 1.5));
                case WALL -> Shapes.or(shape, reach(side, 3));
            };
        }
        return shape;
    }

    /** From the post to this side, this far on each side of the middle. */
    private static VoxelShape reach(Direction side, double half) {
        double low = 8 - half;
        double high = 8 + half;
        return switch (side) {
            case NORTH -> box(low, 0, 0, high, 16, 2);
            case SOUTH -> box(low, 0, 14, high, 16, 16);
            case WEST -> box(0, 0, low, 2, 16, high);
            default -> box(14, 0, low, 16, 16, high);
        };
    }

    /** The game takes what is not a full block for a way through. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
