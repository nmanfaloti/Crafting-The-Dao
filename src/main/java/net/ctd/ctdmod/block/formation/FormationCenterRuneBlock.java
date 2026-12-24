package net.ctd.ctdmod.block.formation;

import javax.annotation.Nullable;

import net.ctd.ctdmod.blockentity.formation.FormationCenterRuneEntity;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Rune at the centre of a formation. Right-click it to use the running formation, or with an empty hand to turn it on
 * or off.
 */
public class FormationCenterRuneBlock extends FormationRuneBlock {
    public FormationCenterRuneBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return CTDBlockEntities.FORMATION_CENTER_RUNE.get().create(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide() ? super.getTicker(level, state, type)
                : (lvl, pos, st, rune) -> ((FormationCenterRuneEntity) rune).runner().serverTick();
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof FormationCenterRuneEntity rune) {
            rune.runner().onBroken();
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof FormationCenterRuneEntity rune)) {
            return InteractionResult.PASS;
        }
        if (rune.runner().useCenter(player)) {
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            rune.runner().toggle(serverPlayer);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
