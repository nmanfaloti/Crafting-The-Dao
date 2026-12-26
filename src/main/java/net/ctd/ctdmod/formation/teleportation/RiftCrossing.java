package net.ctd.ctdmod.formation.teleportation;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.extermination.ExterminationHandler;
import net.ctd.ctdmod.formation.trap.Confinement;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/** What all the rifts do with travellers. */
public final class RiftCrossing {
    /** A faster traveller is slowed down on arrival, in blocks per tick. */
    private static final double MAX_SPEED = 1;
    /** Strength of the push that keeps someone out. */
    private static final double PUSH = 0.45;
    private static final double PUSH_UP = 0.1;

    private RiftCrossing() {
    }

    /** The players among an entity and its riders. */
    public static List<ServerPlayer> playersOf(Entity entity) {
        return entity.getSelfAndPassengers()
                .filter(ServerPlayer.class::isInstance).map(ServerPlayer.class::cast)
                .filter(player -> !player.isSpectator()).toList();
    }

    /** What holds an entity where it is, if something does: no rift takes it away. */
    public static Optional<Component> hold(Entity traveler) {
        if (Confinement.around(traveler).isPresent()) {
            return Optional.of(Component.translatable("message.ctdmod.formation.prison.held"));
        }
        return ExterminationHandler.isTrapped(traveler) ? Optional.of(ExterminationHandler.refusal())
                : Optional.empty();
    }

    /**
     * Takes a traveller to the other side. Returns who arrived: a new entity in another dimension. Empty if there is no
     * room for them.
     *
     * @param position where the traveller entered the rift, coming from {@code previous}
     */
    public static Optional<Entity> move(Entity entity, Vec3 position, Vec3 previous, RiftPlane entrance,
            ServerLevel level, RiftPlane exit) {
        // Who comes from the front leaves from the back
        int side = entrance.ahead(previous) > 0 ? -1 : 1;
        Optional<Vec3> spot = RiftArrival.find(level, exit, entity.getDimensions(entity.getPose()), side,
                entrance.aside(position), position.y - entrance.base().y);
        if (spot.isEmpty()) {
            return Optional.empty();
        }
        Vec3 movement = position.subtract(previous);
        Vec3 speed = movement.length() > MAX_SPEED ? movement.normalize().scale(MAX_SPEED) : movement;
        DimensionTransition transition = new DimensionTransition(level, spot.get(), entrance.turnTo(exit, speed),
                entity.getYRot() + entrance.turnTo(exit), entity.getXRot(), DimensionTransition.DO_NOTHING);
        Entity arrived = entity.changeDimension(transition);
        if (arrived == null) {
            return Optional.empty();
        }
        arrived.setDeltaMovement(transition.speed());
        arrived.hurtMarked = true; // Tells the client its speed
        return Optional.of(arrived);
    }

    /** Sends someone back where they came from, and tells them why. */
    public static void pushBack(Entity traveler, Vec3 previous, RiftPlane rift, Component reason) {
        double side = rift.ahead(previous) > 0 ? 1 : -1;
        Vec3 push = Vec3.atLowerCornerOf(rift.facing().getNormal()).scale(side * PUSH);
        traveler.setDeltaMovement(push.x, PUSH_UP, push.z);
        traveler.hurtMarked = true;
        playersOf(traveler).forEach(player -> FormationRunner.tell(player, reason));
    }
}
