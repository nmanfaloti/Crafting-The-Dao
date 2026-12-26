package net.ctd.ctdmod.formation.teleportation;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Watches who touches a rift, on one side of it. */
public final class RiftThreshold {
    /** Someone may be this far and still touch the rift in the next tick. */
    private static final double WATCHED_DISTANCE = 4;
    /** Who just arrived must go this far from the rift before taking it again. */
    private static final double LEAVING_DISTANCE = 0.8;

    private final ServerLevel level;
    private final RiftPlane plane;
    private final double margin;
    private final Predicate<Entity> concerned;
    private Map<UUID, Vec3> lastPositions = new HashMap<>();
    private final Set<UUID> arrivals = new HashSet<>();

    /**
     * @param margin    how far from the rift one already touches it, for one that stands against a wall
     * @param concerned who the rift does something to. The others just walk by
     */
    public RiftThreshold(ServerLevel level, RiftPlane plane, double margin, Predicate<Entity> concerned) {
        this.level = level;
        this.plane = plane;
        this.margin = margin;
        this.concerned = concerned;
    }

    /** Those standing in the rift when it opens do not go through it. */
    public void ignorePresent() {
        for (Entity entity : nearby()) {
            if (isTouched(entity, entity.position())) {
                arrivals.add(entity.getUUID());
            }
        }
    }

    public void addArrival(Entity entity) {
        arrivals.add(entity.getUUID());
    }

    /** Those who touched the rift since the last call, with where they came from. */
    public Map<Entity, Vec3> findEntering() {
        Map<UUID, Vec3> positions = new HashMap<>();
        Map<Entity, Vec3> entering = new HashMap<>();
        for (Entity entity : nearby()) {
            UUID id = entity.getUUID();
            Vec3 position = entity.position();
            Vec3 previous = lastPositions.getOrDefault(id, position);
            positions.put(id, position);
            if (arrivals.contains(id)) {
                if (hasLeft(entity)) {
                    arrivals.remove(id);
                }
            } else if (isTouched(entity, previous)) {
                entering.put(entity, previous);
            }
        }
        lastPositions = positions;
        arrivals.retainAll(positions.keySet());
        return entering;
    }

    private boolean isTouched(Entity entity, Vec3 previous) {
        return plane.isTouched(previous, entity.position(), entity.getBbWidth() + margin * 2);
    }

    private boolean hasLeft(Entity entity) {
        return Math.abs(plane.ahead(entity.position())) > LEAVING_DISTANCE + entity.getBbWidth() / 2
                || Math.abs(plane.aside(entity.position())) > RiftPlane.WIDTH / 2 + LEAVING_DISTANCE;
    }

    /** Everything near the rift that could go through by itself: a mount counts with its riders. */
    private List<Entity> nearby() {
        return level.getEntities((Entity) null, plane.around(WATCHED_DISTANCE),
                entity -> entity.isAlive() && !entity.isPassenger() && concerned.test(entity));
    }
}
