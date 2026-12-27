package net.ctd.ctdmod.skill.art.score;

import net.minecraft.world.phys.Vec3;

/**
 * What an art does to the way someone moves, in blocks per tick.
 *
 * @param from   the place it pushes away from, or draws to if the strength is negative; nothing if it pushes one way
 * @param throwing whether they are thrown once; if not, it adds to their own motion as long as it lasts
 */
public record Force(Vec3 from, Vec3 way, double strength, double lift, boolean throwing) {
    public static Force away(Vec3 from, double strength, double lift) {
        return new Force(from, null, strength, lift, true);
    }

    public static Force along(Vec3 way, double strength, double lift) {
        return new Force(null, way, strength, lift, true);
    }

    public static Force draw(Vec3 to, double strength) {
        return new Force(to, null, -strength, 0, false);
    }

    public Vec3 on(Vec3 body) {
        Vec3 aim = way != null ? way : body.subtract(from).multiply(1, 0, 1);
        double far = aim.length();
        // it does not make them go back and forth over the very middle
        double much = strength < 0 ? Math.max(strength, -far * 0.5) : strength;
        return (far < 1e-3 ? Vec3.ZERO : aim.scale(much / far)).add(0, lift, 0);
    }
}
