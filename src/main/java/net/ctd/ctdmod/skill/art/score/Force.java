package net.ctd.ctdmod.skill.art.score;

import net.minecraft.world.phys.Vec3;

/**
 * What an art does to the way someone moves, in blocks per tick.
 *
 * @param from     the place it pushes away from, or draws to if the strength is negative; nothing if it pushes one way
 * @param throwing whether they are thrown once; if not, it adds to their own motion as long as it lasts
 * @param course   how the strength is counted
 */
public record Force(Vec3 from, Vec3 way, double strength, double lift, boolean throwing, Course course) {
    /** Straight; by how far away they are; or round the place, from the right of who looks at them to the left. */
    private enum Course { STRAIGHT, BY_DISTANCE, ROUND }

    /** The most someone is thrown back, in blocks per tick. */
    private static final double MOST_BACK = 2.4;

    private Force(Vec3 from, Vec3 way, double strength, double lift, boolean throwing) {
        this(from, way, strength, lift, throwing, Course.STRAIGHT);
    }

    public static Force away(Vec3 from, double strength, double lift) {
        return new Force(from, null, strength, lift, true);
    }

    public static Force along(Vec3 way, double strength, double lift) {
        return new Force(null, way, strength, lift, true);
    }

    public static Force draw(Vec3 to, double strength) {
        return new Force(to, null, -strength, 0, false);
    }

    /** Held down, as long as it lasts: one who jumps does not leave the ground. */
    public static Force weigh(double weight) {
        return new Force(null, Vec3.ZERO, 0, -weight, false);
    }

    /** Snatched to a place: their own motion is lost, however far they are. */
    public static Force snatch(Vec3 to, double strength) {
        return new Force(to, null, -strength, 0, true);
    }

    /** Thrown to a place, the faster the farther they are. @param share of the way, in a tick */
    public static Force back(Vec3 to, double share, double lift) {
        return new Force(to, null, -share, lift, true, Course.BY_DISTANCE);
    }

    /** Carried round a place. */
    public static Force round(Vec3 middle, double strength, double lift) {
        return new Force(middle, null, strength, lift, false, Course.ROUND);
    }

    public Vec3 on(Vec3 body) {
        Vec3 aim = way != null ? way : body.subtract(from).multiply(1, 0, 1);
        double far = aim.length();
        double wanted = switch (course) {
            case BY_DISTANCE -> Math.max(-MOST_BACK, strength * far);
            default -> strength;
        };
        // it does not make them go back and forth over the very middle
        double much = wanted < 0 ? Math.max(wanted, -far * 0.5) : wanted;
        Vec3 straight = far < 1e-3 ? Vec3.ZERO : aim.scale(much / far);
        return (course == Course.ROUND ? new Vec3(straight.z, 0, -straight.x) : straight).add(0, lift, 0);
    }
}
