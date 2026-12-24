package net.ctd.ctdmod.formation.effect;

import java.util.List;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.rune.effect.AlertFriendsEffect;
import net.ctd.ctdmod.formation.teleportation.TeleportationInsight;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** What a formation tells its owner about its visitors, wherever the owner is. */
public final class OwnerAlert {
    /** A formation tells about the same visitor once in this time at most. */
    private static final int SILENCE_TICKS = 1200;

    private OwnerAlert() {
    }

    /**
     * Tells about a visitor, unless it was done a moment ago. Nothing is kept for an owner who is offline.
     *
     * @param messageKey translated with the name of the formation, the name of the visitor and where they are
     */
    public static void tell(ActiveFormation formation, Player visitor, String messageKey) {
        List<ServerPlayer> listeners = listenersOf(formation);
        if (!listeners.isEmpty() && Cooldowns.start(formation, visitor, "alert", SILENCE_TICKS)) {
            Component message = Component.translatable(messageKey, formation.displayName(), visitor.getName(),
                    placeOf(visitor));
            listeners.forEach(listener -> send(listener, message));
        }
    }

    /** Those who are told, among the players who are online: the owner, and all the friends with some runes. */
    public static List<ServerPlayer> listenersOf(ActiveFormation formation) {
        if (formation.runes().effects(AlertFriendsEffect.class).findAny().isEmpty()) {
            return formation.onlineOwner().stream().toList();
        }
        return ((ServerLevel) formation.level()).getServer().getPlayerList().getPlayers().stream()
                .filter(player -> FormationFriends.isFriend(formation, player)).toList();
    }

    /** Sends an alert, with its sound. */
    static void send(ServerPlayer listener, Component message) {
        listener.sendSystemMessage(message);
        listener.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1f, 1f);
    }

    /** Where an entity is, to be read by a player. */
    public static Component placeOf(LivingEntity entity) {
        return TeleportationInsight.placeName(GlobalPos.of(entity.level().dimension(), entity.blockPosition()));
    }
}
