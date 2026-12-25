package net.ctd.ctdmod.formation.effect;

import java.util.function.Predicate;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.network.SightPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;

/** Lets the friends of a formation see an entity better than the others do. */
public final class FormationSight {
    /** The friends farther than this from the centre cannot see the enemies of the zone. */
    private static final double SIGHT_DISTANCE = 160;

    private FormationSight() {
    }

    /** Shows the outline of an entity, even through the walls. */
    public static void highlight(ActiveFormation formation, LivingEntity entity, int ticks) {
        show(formation, entity, SightPayload.Sight.HIGHLIGHTED, ticks);
    }

    /** Shows an invisible entity. */
    public static void reveal(ActiveFormation formation, LivingEntity entity, int ticks) {
        show(formation, entity, SightPayload.Sight.REVEALED, ticks);
    }

    /** Shows the outline of an entity to the friends who are close to it. */
    public static void highlightNear(ActiveFormation formation, LivingEntity entity, int ticks, double distance) {
        show(formation, entity, SightPayload.Sight.HIGHLIGHTED, ticks,
                friend -> friend.position().closerThan(entity.position(), distance));
    }

    private static void show(ActiveFormation formation, LivingEntity entity, SightPayload.Sight sight, int ticks) {
        show(formation, entity, sight, ticks, friend ->
                friend.position().closerThan(formation.shape().core().getCenter(), SIGHT_DISTANCE));
    }

    private static void show(ActiveFormation formation, LivingEntity entity, SightPayload.Sight sight, int ticks,
            Predicate<ServerPlayer> filter) {
        SightPayload payload = new SightPayload(entity.getId(), sight, ticks);
        for (ServerPlayer friend : FormationFriends.friendlyPlayers(formation)) {
            if (filter.test(friend)) {
                PacketDistributor.sendToPlayer(friend, payload);
            }
        }
    }
}
