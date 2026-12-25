package net.ctd.ctdmod.formation.effect;

import java.util.List;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.journal.FormationEvent;
import net.ctd.ctdmod.formation.journal.FormationEventKind;
import net.ctd.ctdmod.formation.journal.MissedAlerts;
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

/** What a formation tells its owner about its visitors and what happens to it, wherever the owner is. */
public final class OwnerAlert {
    /** A formation tells about the same visitor once in this time at most. */
    private static final int SILENCE_TICKS = 1200;

    /** And about attacks once in this one. */
    private static final int ATTACK_SILENCE_TICKS = 200;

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

    /**
     * Tells about something that happened to a formation, and writes it in its journal.
     *
     * @param detail what this kind of event says more
     */
    public static void tellEvent(ActiveFormation formation, FormationEventKind kind, String detail) {
        write(formation, kind, detail);
        if (formation.journal().hasAlerts()) {
            Component message = kind.alert(formation.displayName(), TeleportationInsight.placeName(coreOf(formation)),
                    detail);
            listenersOf(formation).forEach(listener -> send(listener, message));
        }
    }

    /** Writes an event in the journal of a formation. An owner who is offline is told about it later. */
    private static void write(ActiveFormation formation, FormationEventKind kind, String detail) {
        formation.journal().add(new FormationEvent(kind, detail, formation.level().getGameTime()));
        if (formation.journal().hasAlerts() && formation.owner() != null && formation.onlineOwner().isEmpty()) {
            MissedAlerts.of(((ServerLevel) formation.level()).getServer())
                    .add(formation.owner(), coreOf(formation), formation.displayName());
        }
    }

    private static GlobalPos coreOf(ActiveFormation formation) {
        return GlobalPos.of(formation.level().dimension(), formation.shape().core());
    }

    /** Tells that a player is breaking a block of a formation, unless it was done a moment ago. */
    public static void tellAttack(ActiveFormation formation, Player attacker) {
        tellLasting(formation, FormationEventKind.ATTACKED, "attacked", attacker, ATTACK_SILENCE_TICKS);
    }

    /** Tells that a player is looking for a way to breach it, unless it was done a moment ago. */
    public static void tellProbe(ActiveFormation formation, Player enemy) {
        tellLasting(formation, FormationEventKind.PROBED, "probed", enemy, SILENCE_TICKS);
    }

    /** @param name of the message, also counting the time without any */
    private static void tellLasting(ActiveFormation formation, FormationEventKind kind, String name, Player enemy,
            int silenceTicks) {
        write(formation, kind, enemy.getGameProfile().getName());
        if (!formation.journal().hasAlerts()) {
            return;
        }
        Component message = Component.translatable("message.ctdmod.formation." + name, enemy.getName(),
                formation.displayName(), placeOf(enemy));
        listenersOf(formation).stream()
                .filter(listener -> Cooldowns.start(formation, listener, name, silenceTicks))
                .forEach(listener -> send(listener, message));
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
