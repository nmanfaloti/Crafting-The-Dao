package net.ctd.ctdmod.formation.teleportation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Where a rift stands: an upright opening behind the centre of a formation.
 * <p>
 * Going through a rift keeps the place and the direction of the traveller compared to it, so what is in front of one
 * rift is in front of the other.
 *
 * @param center  the centre of the formation
 * @param facing the front of the rift, a horizontal direction
 */
public record RiftPlane(BlockPos center, Direction facing) {
    public static final double WIDTH = 4;
    public static final double HEIGHT = 4;
    /** From the middle of the centre: leaves one block to walk between both. */
    private static final double BEHIND_CENTER = 1.5;
    /** A traveller may come from a little lower than the floor of the formation. */
    private static final double DEPTH = 0.5;

    /** Middle of the bottom of the rift. */
    public Vec3 base() {
        return center.getBottomCenter().relative(facing, -BEHIND_CENTER);
    }

    /** Distance of a position in front of the rift, negative behind it. */
    public double ahead(Vec3 position) {
        Vec3 offset = position.subtract(base());
        return offset.x * facing.getStepX() + offset.z * facing.getStepZ();
    }

    /** Distance of a position to the side of the middle of the rift. */
    public double aside(Vec3 position) {
        Vec3 offset = position.subtract(base());
        return offset.x * facing.getStepZ() - offset.z * facing.getStepX();
    }

    /** The position at these distances from the rift. The opposite of {@link #ahead} and {@link #aside}. */
    public Vec3 at(double ahead, double aside, double up) {
        return base().add(facing.getStepX() * ahead + facing.getStepZ() * aside, up,
                facing.getStepZ() * ahead - facing.getStepX() * aside);
    }

    /** Whether something of this width touched the rift when it moved. */
    public boolean isTouched(Vec3 from, Vec3 to, double width) {
        double start = ahead(from);
        double end = ahead(to);
        double reach = width / 2;
        if (start * end > 0 && Math.abs(end) > reach) {
            return false;
        }
        double share = start * end > 0 || start == end ? 1 : start / (start - end);
        Vec3 crossing = from.lerp(to, share);
        double height = crossing.y - base().y;
        return Math.abs(aside(crossing)) <= WIDTH / 2 && height >= -DEPTH && height < HEIGHT;
    }

    /** The space around the rift. */
    public AABB around(double distance) {
        return new AABB(base(), base().add(0, HEIGHT, 0)).inflate(WIDTH / 2 + distance, distance,
                WIDTH / 2 + distance);
    }

    /** The same opening, with its front on the other side. */
    public RiftPlane turned() {
        return new RiftPlane(center.relative(facing, -(int) (2 * BEHIND_CENTER)), facing.getOpposite());
    }

    /** Angle around the vertical axis from this rift to another one, in degrees, as entities count it. */
    public float turnTo(RiftPlane other) {
        return Mth.wrapDegrees(other.facing.toYRot() - facing.toYRot());
    }

    /** Turns a movement so that it goes on in the same way from the other rift. */
    public Vec3 turnTo(RiftPlane other, Vec3 movement) {
        return movement.yRot(-turnTo(other) * Mth.DEG_TO_RAD);
    }
}
