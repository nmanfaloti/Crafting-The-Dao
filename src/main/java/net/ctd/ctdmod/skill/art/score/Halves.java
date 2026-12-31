package net.ctd.ctdmod.skill.art.score;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One of the two halves of the great ultimate, lying on the ground. Someone is in the one their middle is in.
 *
 * @param turn  in radians, from where x goes to where z does
 * @param white which half
 */
public record Halves(Vec3 centre, double radius, double turn, boolean white, double high) implements Zone {
    /** That of the small circle of the other ink in each half, as a share of the whole. */
    private static final double EYE = 0.15;

    @Override
    public boolean touches(AABB body) {
        Vec3 at = body.getCenter();
        return Zone.isLevel(body, centre.y, high) && Mth.length(at.x - centre.x, at.z - centre.z) <= radius && isWhite(centre, radius, turn, at) == white;
    }

    @Override
    public AABB bounds() {
        return Zone.box(centre, radius + 2, high);
    }

    /** Whether a place is in the white half. */
    public static boolean isWhite(Vec3 centre, double radius, double turn, Vec3 at) {
        double x = (at.x - centre.x) / radius;
        double z = (at.z - centre.z) / radius;
        double u = x * Math.cos(turn) + z * Math.sin(turn);
        double v = z * Math.cos(turn) - x * Math.sin(turn);
        double head = Mth.length(u, v - 0.5);
        double tail = Mth.length(u, v + 0.5);
        double half = v > 0 ? Math.max(u, 0.5 - head) : Math.min(u, tail - 0.5);
        return Math.max(Math.min(half, head - EYE), EYE - tail) > 0;
    }

    /** The turn that puts the line between them along a way. */
    public static double along(Vec3 way) {
        return Math.atan2(-way.x, way.z);
    }
}
