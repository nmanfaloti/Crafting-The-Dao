package net.ctd.ctdmod.formation.fusion;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.meditation.MeditationServerHandler;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** The lotus of a running {@link DaoLotusPower}. All that it remembers is saved with the formations. */
final class DaoLotus implements FusionTicker {
    private static final String MESSAGE = "message.ctdmod.formation.lotus.";
    /** The players are not warned again before. */
    private static final int WARNING_TICKS = 10 * SharedConstants.TICKS_PER_SECOND;
    /** The flower is large: one can pick it from this much farther than a block. */
    private static final double PICK_MARGIN = 3;

    private final Fusion fusion;
    private final DaoLotusPower power;
    private long nextWarning;

    DaoLotus(Fusion fusion, DaoLotusPower power) {
        this.fusion = fusion;
        this.power = power;
    }

    @Override
    public void tick(ServerLevel level) {
        if (!fusion.isLookTime(level.getGameTime())) {
            return;
        }
        int grown = DaoLotusPower.grownIn(fusion.data());
        int change = grown > 0 && isTrampled() ? -power.trampleSeconds()
                : grown < power.growSeconds() ? meditating() : 0;
        if (change == 0) {
            return;
        }
        if (change < 0) {
            warn(level);
        }
        grow(level, Math.clamp(grown + change, 0, power.growSeconds()));
    }

    private boolean isTrampled() {
        return power.trampleSeconds() > 0 && !fusion.enemiesAround(fusion.middle(), power.trampleReach()).isEmpty();
    }

    private int meditating() {
        return (int) fusion.friends().stream().filter(MeditationServerHandler::estEnMeditation).count();
    }

    /** The players are only told about a new stage. */
    private void grow(ServerLevel level, int seconds) {
        int before = power.stageIn(fusion.data());
        CompoundTag data = DaoLotusPower.save(seconds, DaoLotusPower.stageStartIn(fusion.data()));
        int stage = power.stageIn(data);
        if (stage == before) {
            fusion.keepData(data);
            return;
        }
        fusion.setData(DaoLotusPower.save(seconds, level.getGameTime()));
        if (stage < before) {
            return;
        }
        fusion.show(level, fusion.middle(), DaoLotusPower.ACT_GROWN);
        playSound(level, SoundEvents.AMETHYST_BLOCK_CHIME, 0.6f + 0.15f * stage);
        if (stage == DaoLotusPower.STAGES) {
            tellFriends("ripe");
        }
    }

    private void warn(ServerLevel level) {
        playSound(level, SoundEvents.AZALEA_LEAVES_BREAK, 0.7f);
        if (level.getGameTime() >= nextWarning) {
            nextWarning = level.getGameTime() + WARNING_TICKS;
            tellFriends("trampled");
        }
    }

    /** Also tells the owner, who may be somewhere else. */
    private void tellFriends(String message) {
        Set<ServerPlayer> told = new HashSet<>(fusion.friends());
        fusion.first().onlineOwner().ifPresent(told::add);
        told.forEach(player -> FormationRunner.tell(player, Component.translatable(MESSAGE + message)));
    }

    // PICKING

    @Override
    public void onUsed(ServerLevel level, ServerPlayer player) {
        Vec3 place = fusion.middle();
        if (power.stageIn(fusion.data()) < DaoLotusPower.STAGES || !FormationFriends.isFriend(fusion.first(), player)
                || !player.canInteractWithBlock(BlockPos.containing(place), PICK_MARGIN)) {
            return;
        }
        fusion.setData(DaoLotusPower.save(0, level.getGameTime()));
        Set<ServerPlayer> fed = new HashSet<>(fusion.friends());
        fed.add(player); // They may reach it from the edge of the zones
        for (ServerPlayer friend : fed) {
            float qi = friend.getData(CTDAttachments.CULTIVATION).maxQi() * power.qi();
            CultivationUtil.modifyQi(friend, qi);
            FormationRunner.tell(friend, Component.translatable(MESSAGE + "picked", Math.round(qi)));
            fusion.show(level, place, DaoLotusPower.ACT_PICKED, friend);
        }
        playSound(level, SoundEvents.PLAYER_LEVELUP, 0.8f);
        fusion.first().onUsed();
        fusion.second().onUsed();
    }

    private void playSound(ServerLevel level, SoundEvent sound, float pitch) {
        Vec3 place = fusion.middle();
        level.playSound(null, place.x, place.y, place.z, sound, SoundSource.BLOCKS, 1, pitch);
    }
}
