package net.ctd.ctdmod.multiblock;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A block that is a piece of a multiblock structure (a cauldron leg, a wall...). Shown normally
 * until its structure forms; then it turns invisible (the controller draws the whole structure),
 * forwards clicks to the controller and tells it when it is removed.
 */
public class MultiblockPartBlock extends BaseEntityBlock {
    /** The structure this part belongs to is formed: the part is drawn by its controller. */
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");
    public static final MapCodec<MultiblockPartBlock> CODEC = simpleCodec(MultiblockPartBlock::new);
    /** Shape of a formed part outside the model: a thin floor. */
    private static final VoxelShape EMPTY_PART = Block.box(0, 0, 0, 16, 1, 16);

    public MultiblockPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FORMED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FORMED);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(FORMED) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    /** The shape depends on the structure, so it must not be cached per block state. */
    @Override
    public boolean hasDynamicShape() {
        return true;
    }

    /** Formed, the part takes its piece of the structure's shape (see {@link MultiblockShapes}). */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape formed = formedShape(state, level, pos);
        return formed == null ? super.getShape(state, level, pos, context) : formed;
    }

    @Nullable
    private static VoxelShape formedShape(BlockState state, BlockGetter level, BlockPos pos) {
        if (!state.getValue(FORMED) || !(level.getBlockEntity(pos) instanceof MultiblockPartEntity part)) {
            return null;
        }
        VoxelShape shape = part.formedShape();
        // A part the model does not reach keeps a thin floor, so that it can still be aimed at and broken
        return shape == null || !shape.isEmpty() ? shape : EMPTY_PART;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MultiblockPartEntity(pos, state);
    }

    /** Marks the part as joined to (or left from) a structure. Server side. */
    public static void setFormed(Level level, BlockPos pos, @Nullable BlockPos controller) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MultiblockPartBlock)
                || !(level.getBlockEntity(pos) instanceof MultiblockPartEntity part)) {
            return;
        }
        part.setController(controller);
        level.setBlock(pos, state.setValue(FORMED, controller != null), Block.UPDATE_ALL);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (state.getBlock() != newState.getBlock()
                && level.getBlockEntity(pos) instanceof MultiblockPartEntity part
                && part.controller() != null
                && level.getBlockEntity(part.controller()) instanceof MultiblockController controller) {
            BlockPos partPos = pos.immutable();
            super.onRemove(state, level, pos, newState, isMoving);
            controller.onPartRemoved(partPos);
            return;
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    // INTERACTION: a formed part acts as its controller

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos controller = formedController(state, level, pos);
        if (controller == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return level.getBlockState(controller).useItemOn(stack, level, player, hand, hit.withPosition(controller));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        BlockPos controller = formedController(state, level, pos);
        if (controller == null) {
            return InteractionResult.PASS;
        }
        return level.getBlockState(controller).useWithoutItem(level, player, hit.withPosition(controller));
    }

    @Nullable
    private static BlockPos formedController(BlockState state, Level level, BlockPos pos) {
        return state.getValue(FORMED) && level.getBlockEntity(pos) instanceof MultiblockPartEntity part
                ? part.controller()
                : null;
    }
}
