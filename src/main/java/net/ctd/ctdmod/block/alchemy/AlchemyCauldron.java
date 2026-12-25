package net.ctd.ctdmod.block.alchemy;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.blockentity.component.DroppedItemIntake;
import net.ctd.ctdmod.alchemy.CauldronTier;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.multiblock.ModelShapes;
import net.ctd.ctdmod.multiblock.MultiblockBuilds;
import net.ctd.ctdmod.multiblock.MultiblockPartBlock;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An alchemy cauldron core (clay, bronze, jade, dragon): its {@link CauldronTier} comes from data.
 * When it is the controller of a formed structure, it turns invisible and its renderer draws the
 * whole structure.
 */
public class AlchemyCauldron extends BaseEntityBlock {
    public static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 14, 16);
    public static final MapCodec<AlchemyCauldron> CODEC = simpleCodec(AlchemyCauldron::new);
    /** The cauldron's structure is formed: the renderer draws the structure's model instead. */
    public static final BooleanProperty FORMED = MultiblockPartBlock.FORMED;

    public AlchemyCauldron(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FORMED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FORMED);
    }

    /** Formed, the shape comes from the structure, so it must not be cached per block state. */
    @Override
    public boolean hasDynamicShape() {
        return true;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(FORMED) && level.getBlockEntity(pos) instanceof AlchemyCauldronEntity cauldron) {
            return cauldron.formedShape(BlockPos.ZERO);
        }
        return ModelShapes.of(this, SHAPE);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    // BLOCK ENTITY

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(FORMED) ? RenderShape.ENTITYBLOCK_ANIMATED : RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return CTDBlockEntities.ALCHEMY_CAULDRON.get().create(pos, state);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        // Drop the contents unless the block is only changing state
        if (state.getBlock() != newState.getBlock()) {
            if (level.getBlockEntity(pos) instanceof AlchemyCauldronEntity blockEntity) {
                blockEntity.disassemble();
                blockEntity.dropContents();
                level.updateNeighbourForOutputSignal(pos, this);
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    // INTERACTION (the server is authoritative; the client only swings the arm)

    /** Right-click with an item: put the held stack in (nothing goes in while refining). */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(level.getBlockEntity(pos) instanceof AlchemyCauldronEntity blockEntity)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            if (blockEntity.isFusing()) {
                blockEntity.useDuringFusion(serverPlayer);
            } else {
                blockEntity.addObject(stack, player);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * Right-click with an empty hand: start refining when the inputs match a recipe (or join the
     * refining in progress), or repairing when it is worn and holds the right metal; otherwise take the output or the last input. Sneaking takes, except on
     * an unfinished structure, where it builds the missing parts from the player's inventory, and on an
     * empty cauldron, where it opens or closes the lid.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof AlchemyCauldronEntity blockEntity)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            if (blockEntity.isFusing()) {
                blockEntity.useDuringFusion(serverPlayer);
            } else if (player.isShiftKeyDown() && !blockEntity.isAssembled()) {
                MultiblockBuilds.toggle(serverPlayer, pos);
            } else if (!player.isShiftKeyDown() && (blockEntity.isRefining() || blockEntity.getCurrentRecipe() != null)) {
                blockEntity.tryRefine(serverPlayer);
            } else if (!player.isShiftKeyDown() && (blockEntity.repairing().isRunning() || blockEntity.repairing().isReady())) {
                blockEntity.repairing().tryStart(serverPlayer);
            } else if (!player.isShiftKeyDown() || !blockEntity.toggleLid()) {
                blockEntity.takeOutputOrLastInput(player); // The inputs stay locked while refining
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    // DROPPED ITEMS

    /**
     * Called each time an entity lands on (or rests on) this block. Item entities lying on the
     * cauldron are pulled in; nothing runs while no item is there.
     */
    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        super.updateEntityAfterFallOn(level, entity);
        DroppedItemIntake.onEntityFallOn(this, level, entity);
    }

    // COMPARATOR

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof AlchemyCauldronEntity blockEntity
                ? blockEntity.getInventory().comparatorSignal()
                : 0;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, CTDBlockEntities.ALCHEMY_CAULDRON.get(),
                (lvl, pos, st, be) -> be.tick());
    }
}
