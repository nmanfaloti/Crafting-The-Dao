package net.ctd.ctdmod.village.murim.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Things are kept in it, as in a chest. */
public record Storing(SoundEvent open, SoundEvent close) implements Role {
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof StorageEntity storage) {
            if (storage.isForEach() && player instanceof ServerPlayer someone) {
                OwnLoot.INSTANCE.open(storage, someone);
            } else {
                player.openMenu(storage);
            }
            player.awardStat(Stats.OPEN_CHEST);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity entity(BlockPos pos, BlockState state) {
        return new StorageEntity(pos, state);
    }
}
