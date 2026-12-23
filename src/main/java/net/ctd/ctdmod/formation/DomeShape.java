package net.ctd.ctdmod.formation;

import java.util.Optional;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The dome over a formation: half an ellipsoid standing on the ground. Positions are given from its centre.
 *
 * @param reach  how far it goes from the centre, on the ground
 * @param height height of its top
 */
public record DomeShape(float reach, float height) {
    /** The dome stands this far outside the circle of the corners. */
    private static final float OFFSET = 0.78f;
    /** Height of the dome, compared to its reach. */
    private static final float HEIGHT_RATIO = 0.8f;

    /** The dome of a formation whose corners are at this distance along each axis. */
    public static DomeShape of(int radius) {
        float reach = radius * Mth.SQRT_OF_TWO + OFFSET;
        return new DomeShape(reach, reach * HEIGHT_RATIO);
    }

    /** Where a move goes into the dome, or empty if it does not or if it starts inside. */
    public Optional<Vec3> entry(Vec3 from, Vec3 to) {
        // In a space where the dome is a sphere of radius 1: |start + t * move| = 1
        Vec3 start = toSphere(from);
        Vec3 move = toSphere(to).subtract(start);
        double a = move.lengthSqr();
        double halfB = start.dot(move);
        double c = start.lengthSqr() - 1;
        double discriminant = halfB * halfB - a * c;
        if (c <= 0 || halfB >= 0 || discriminant < 0) {
            return Optional.empty();
        }
        double share = (-halfB - Math.sqrt(discriminant)) / a;
        Vec3 point = from.lerp(to, share);
        return share <= 1 && point.y >= 0 ? Optional.of(point) : Optional.empty();
    }

    /** The direction pointing out of the dome at a place of its surface. */
    public Vec3 normal(Vec3 point) {
        return toSphere(toSphere(point)).normalize();
    }

    private Vec3 toSphere(Vec3 position) {
        return position.multiply(1 / reach, 1 / height, 1 / reach);
    }
}
