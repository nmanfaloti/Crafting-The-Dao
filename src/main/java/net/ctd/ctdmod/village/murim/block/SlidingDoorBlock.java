package net.ctd.ctdmod.village.murim.block;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A door that slides into the wall on the side of its hinge. For the rest it is a door of the game: villagers know how to use it. */
public class SlidingDoorBlock extends DoorBlock implements EntityBlock {
    /** While it moves, it is drawn by its block entity, and by nothing else. */
    public static final BooleanProperty SLIDING = BooleanProperty.create("sliding");
    /** Ticks it takes to open or to close. */
    public static final int SLIDE = 6;
    private static final int UPDATES = Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE;

    public SlidingDoorBlock(BlockSetType type, Properties properties) {
        super(type, properties);
        registerDefaultState(defaultBlockState().setValue(SLIDING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SLIDING);
    }

    /** The side it goes to when it opens. */
    public static Direction way(BlockState state) {
        Direction facing = state.getValue(FACING);
        return state.getValue(HINGE) == DoorHingeSide.LEFT ? facing.getCounterClockWise() : facing.getClockWise();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean across = state.getValue(FACING).getAxis() == Direction.Axis.X;
        if (!state.getValue(OPEN)) {
            return across ? box(7, 0, 0, 9, 16, 16) : box(0, 0, 7, 16, 16, 9);
        }
        boolean end = way(state).getAxisDirection() == Direction.AxisDirection.POSITIVE;
        double from = end ? 13 : 0;
        return across ? box(7, 0, from, 9, 16, from + 3) : box(from, 0, 7, from + 3, 16, 9);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        setOpen(player, level, state, pos, !isOpen(state));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void setOpen(@Nullable Entity entity, Level level, BlockState state, BlockPos pos, boolean open) {
        if (state.is(this) && isOpen(state) != open) {
            slide(entity, level, state.setValue(OPEN, open), pos);
            BlockPos beside = pos.relative(way(state).getOpposite());
            BlockState other = level.getBlockState(beside);
            if (isTwin(state, other) && isOpen(other) != open) {
                slide(entity, level, other.setValue(OPEN, open), beside);
            }
        }
    }

    /** The two leaves of a double door go together. */
    private boolean isTwin(BlockState state, BlockState other) {
        return other.is(this) && other.getValue(FACING) == state.getValue(FACING) && other.getValue(HALF) == state.getValue(HALF) && other.getValue(HINGE) != state.getValue(HINGE);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        BlockPos other = pos.relative(state.getValue(HALF) == DoubleBlockHalf.LOWER ? Direction.UP : Direction.DOWN);
        boolean powered = level.hasNeighborSignal(pos) || level.hasNeighborSignal(other);
        if (block == this || powered == state.getValue(POWERED)) {
            return;
        }
        BlockState next = state.setValue(POWERED, powered);
        if (powered == isOpen(state)) {
            level.setBlock(pos, next, Block.UPDATE_CLIENTS);
        } else {
            slide(null, level, next.setValue(OPEN, powered), pos);
        }
    }

    /** The other half of the door takes the same state by itself. */
    private void slide(@Nullable Entity entity, Level level, BlockState next, BlockPos pos) {
        boolean open = isOpen(next);
        level.setBlock(pos, next.setValue(SLIDING, true), UPDATES);
        level.scheduleTick(pos, this, SLIDE);
        level.playSound(entity, pos, open ? type().doorOpen() : type().doorClose(), SoundSource.BLOCKS, 1, level.getRandom().nextFloat() * 0.1f + 0.9f);
        level.gameEvent(entity, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(SLIDING)) {
            level.setBlock(pos, state.setValue(SLIDING, false), UPDATES);
        }
    }

    /** Only a door that has moved has one. */
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(SLIDING) ? new SlidingDoorEntity(pos, state) : null;
    }
}
