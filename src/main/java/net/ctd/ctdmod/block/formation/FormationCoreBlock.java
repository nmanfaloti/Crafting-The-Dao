package net.ctd.ctdmod.block.formation;

import javax.annotation.Nullable;

import net.ctd.ctdmod.block.CTDMultiBlockControllerBlock;
import net.ctd.ctdmod.blockentity.formation.FormationCoreEntity;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.formation.FormationFuel;
import net.ctd.ctdmod.items.formation.FormationPlanItem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Centre of a formation. Turns clicks into actions of its {@link FormationCoreEntity}. */
public class FormationCoreBlock extends CTDMultiBlockControllerBlock implements EntityBlock {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 12, 16);

    public FormationCoreBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    // BLOCK ENTITY

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return CTDBlockEntities.FORMATION_CORE.get().create(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (type != CTDBlockEntities.FORMATION_CORE.get()) {
            return null;
        }
        return level.isClientSide()
                ? (lvl, pos, st, blockEntity) -> ((FormationCoreEntity) blockEntity).clientTick()
                : (lvl, pos, st, blockEntity) -> ((FormationCoreEntity) blockEntity).serverTick();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
            ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && placer instanceof Player player
                && level.getBlockEntity(pos) instanceof FormationCoreEntity core) {
            core.runner().setOwner(player);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof FormationCoreEntity core) {
            core.onBroken();
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int value) {
        BlockEntity core = level.getBlockEntity(pos);
        return core != null && core.triggerEvent(id, value);
    }

    // INTERACTION (the server is authoritative; the client only swings the arm)

    /** Right-click with a plan or fuel: put it in. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!FormationPlanItem.isPlan(stack) && !FormationFuel.isFuel(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof FormationCoreEntity core) {
            core.insert(stack, serverPlayer);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * Right-click: use the running formation, or with an empty hand turn it on or off. Sneaking with an empty hand:
     * take the contents back.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof FormationCoreEntity core)) {
            return InteractionResult.PASS;
        }
        boolean emptyHand = player.getMainHandItem().isEmpty();
        boolean takesBack = emptyHand && player.isShiftKeyDown();
        if (!takesBack && core.runner().useCenter(player)) {
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!emptyHand) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            if (takesBack) {
                core.takeBack(serverPlayer);
            } else {
                core.runner().toggle(serverPlayer);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
