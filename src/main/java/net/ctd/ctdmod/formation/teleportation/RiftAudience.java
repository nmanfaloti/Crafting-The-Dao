package net.ctd.ctdmod.formation.teleportation;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

import net.ctd.ctdmod.formation.concealment.Concealments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** The players who know a rift, on one side of it. */
public final class RiftAudience {
    /** Players closer than this know that the rift is open. */
    private static final double SEEN_DISTANCE = 96;
    /** Players closer than this get the view, a little before they can see it. */
    public static final double VIEW_DISTANCE = 24;

    private final ServerLevel level;
    private final BlockPos center;
    private final Vec3 place;
    private final Set<ServerPlayer> watchers = new HashSet<>();

    /** @param center of what holds the rift: a concealment that hides it also hides the rift */
    public RiftAudience(ServerLevel level, BlockPos center, Vec3 place) {
        this.level = level;
        this.center = center;
        this.place = place;
    }

    /**
     * Looks who is around now.
     *
     * @param greet told about each player who did not know the rift
     * @return those close enough to see through it
     */
    public Set<ServerPlayer> update(Consumer<ServerPlayer> greet) {
        watchers.removeIf(player -> !isThere(player));
        Set<ServerPlayer> close = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            double distance = Math.sqrt(player.distanceToSqr(place));
            if (distance > SEEN_DISTANCE || Concealments.hides(player, center)) {
                continue;
            }
            if (watchers.add(player)) {
                greet.accept(player);
            }
            if (distance <= VIEW_DISTANCE) {
                close.add(player);
            }
        }
        return close;
    }

    /** Does something for each player who knows the rift. */
    public void forEach(Consumer<ServerPlayer> action) {
        watchers.stream().filter(this::isThere).forEach(action);
    }

    private boolean isThere(ServerPlayer player) {
        return !player.hasDisconnected() && player.level() == level;
    }
}
