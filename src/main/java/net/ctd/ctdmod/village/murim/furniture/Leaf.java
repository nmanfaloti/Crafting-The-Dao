package net.ctd.ctdmod.village.murim.furniture;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/**
 * A door, a lid or a drawer, on a piece of furniture whose front is to the south.
 *
 * @param name  of its model, after that of the furniture
 * @param hinge a point it turns around, in sixteenths of a block
 * @param axis  it turns around
 * @param angle once open, in degrees
 * @param slide how far it goes, in sixteenths of a block
 */
public record Leaf(String name, Vec3 hinge, Direction.Axis axis, float angle, Vec3 slide) {
    static Leaf turning(String name, double x, double y, double z, Direction.Axis axis, float angle) {
        return new Leaf(name, new Vec3(x, y, z), axis, angle, Vec3.ZERO);
    }

    /** Pulled towards the one who opens it. */
    static Leaf drawer(double far) {
        return new Leaf("drawer", Vec3.ZERO, Direction.Axis.Y, 0, new Vec3(0, 0, far));
    }
}
