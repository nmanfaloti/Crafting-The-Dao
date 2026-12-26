package net.ctd.ctdmod.formation;

import java.util.List;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A place around the core of a formation, with the same {@link ZoneForm} at each height. */
public interface Zone {
    BlockPos core();

    /** Distance from the core to its corners, along each axis. */
    int radius();

    /** How many blocks it goes beyond its corners. */
    int margin();

    ZoneForm form();

    /** The box around it. Some of it may be out of the zone. */
    AABB bounds();

    boolean contains(Vec3 position);

    /** From the middle of the core to the edge. */
    default double reach() {
        return form().reach(radius()) + margin();
    }

    /** How many blocks the zone goes on each side of the core. */
    default int blockReach() {
        return (int) reach();
    }

    /** Its width, in blocks. */
    default int side() {
        return blockReach() * 2 + 1;
    }

    /** How far a place is from the middle of the core, whatever its height, see {@link ZoneForm#distance}. */
    default double distanceFromCore(double x, double z) {
        return form().distance(x - core().getX() - 0.5, z - core().getZ() - 0.5);
    }

    /** Whether some of a box is less than this far from the zone. */
    default boolean isNear(AABB box, double distance) {
        AABB zone = bounds();
        return box.minY < zone.maxY + distance && box.maxY > zone.minY - distance
                && distanceFromCore(Mth.clamp(core().getX() + 0.5, box.minX, box.maxX),
                        Mth.clamp(core().getZ() + 0.5, box.minZ, box.maxZ)) < reach() + distance;
    }

    /** The entities of a kind that are in it. */
    default <T extends Entity> List<T> entities(Level level, Class<T> kind, Predicate<? super T> filter) {
        return level.getEntitiesOfClass(kind, bounds(),
                entity -> contains(entity.position()) && filter.test(entity));
    }
}
