package net.ctd.ctdmod.combat.feat;

import net.minecraft.world.phys.Vec3;

/** The water of Wudang: it carries around a place whoever is in it, from the right of who looks at them to the left. */
public final class Current {
    /** Share of the way to the circle that is done in a tick. */
    private static final double JOINS = 0.3;

    private Current() {
    }

    /**
     * The speed that keeps someone on a circle for a tick, in blocks per tick; upwards it is nothing.
     *
     * @param radius of the circle, in blocks @param turn how much of it they go in that tick, in radians
     */
    public static Vec3 around(Vec3 middle, Vec3 body, double radius, double turn) {
        Vec3 off = body.subtract(middle).multiply(1, 0, 1);
        double far = off.length();
        if (far < 1e-3) {
            return Vec3.ZERO;
        }
        double angle = Math.atan2(off.z, off.x) - turn;
        double next = far + (radius - far) * JOINS;
        return new Vec3(Math.cos(angle) * next, 0, Math.sin(angle) * next).subtract(off);
    }
}
