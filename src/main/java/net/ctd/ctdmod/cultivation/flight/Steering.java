package net.ctd.ctdmod.cultivation.flight;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Where a flying artifact goes from one tick to the next: it comes round to where its rider looks, at its own pace, and carries on. */
public final class Steering {
    /** How much of what is left to turn is asked at each tick, and how fast the turn itself changes. */
    private static final float EASE = 0.22f;
    private static final float SWING = 0.30f;
    private static final double LIFT = 0.24;
    /** In blocks per tick: slower than this, it no longer brakes but goes backwards. */
    private static final double STOPPED = 0.05;

    /** What is asked of it. {@code yaw} and {@code pitch}: where the rider looks, {@code rise}: up or down, in blocks per tick. */
    public record Wish(float yaw, float pitch, float ahead, float left, double rise) {
    }

    private float heading;
    private float turning;
    /** Down when it is positive, as looks are. */
    private float nose;

    public Steering(float heading) {
        this.heading = heading;
    }

    /** Where it points, in degrees. */
    public float heading() {
        return heading;
    }

    /**
     * @param now     its movement, in blocks per tick
     * @param fastest in blocks per tick, @param turn the fastest it turns, in degrees per tick
     * @return its next movement
     */
    public Vec3 next(Handling handling, Vec3 now, double fastest, float turn, Wish wish) {
        turning = Mth.lerp(SWING, turning, Mth.clamp(Mth.wrapDegrees(wish.yaw - heading) * EASE, -turn, turn));
        heading += turning;
        float level = handling.levelWithin();
        float tilt = wish.ahead > 0 && Math.abs(wish.pitch) > level ? Mth.clamp(wish.pitch - Math.signum(wish.pitch) * level, -handling.steepest(), handling.steepest()) : 0;
        nose = Mth.lerp(EASE, nose, tilt);

        now = now.yRot(-turning * handling.carve() * Mth.DEG_TO_RAD);
        Vec3 front = Vec3.directionFromRotation(0, heading);
        Vec3 side = front.yRot(Mth.HALF_PI);
        double along = now.dot(front);
        double wanted = ahead(handling, along, fastest, wish.ahead);
        along = Mth.lerp(wish.ahead < 0 ? handling.brakes() : wanted > along ? handling.speedsUp() : handling.slowsDown(), along, wanted);
        double aside = Mth.lerp(handling.grip(), now.dot(side), wish.left * handling.aside() * fastest);
        double rise = wish.rise - Math.tan(nose * Mth.DEG_TO_RAD) * Math.max(0, along);
        return front.scale(along).add(side.scale(aside)).add(0, Mth.lerp(LIFT, now.y, rise), 0);
    }

    private double ahead(Handling handling, double along, double fastest, float asked) {
        if (asked < 0) {
            return along > STOPPED ? 0 : asked * handling.backwards() * fastest;
        }
        double sin = Math.sin(nose * Mth.DEG_TO_RAD);
        return asked * fastest * Math.cos(nose * Mth.DEG_TO_RAD) * (1 + sin * (sin > 0 ? handling.dive() : handling.climbLoss()));
    }
}
