package net.ctd.ctdmod.cultivation.flight;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** How a flying artifact is seen to lean, from the way it really went: the same for its rider and for everyone who looks. In degrees. */
public final class Leaning {
    private static final float MOST = 55;
    private static final float DIVES = 60;
    /** How much it leans for a turn, standing still, and what each block per tick adds. */
    private static final float STILL = 3;
    private static final float FAST = 9;
    /** For each block per tick of slipping aside. */
    private static final float SLIPS = 14;
    private static final float FOLLOW = 0.27f;
    /** In blocks per tick: slower, its nose stays level. */
    private static final double MOVES = 0.05;
    private static final double SOFT = 0.25;
    /** Farther than this in one tick, it did not fly there. */
    public static final double LEAP = 8;

    private float roll;
    private float rollBefore;
    private float pitch;
    private float pitchBefore;
    private float yaw;
    private Vec3 place;

    Leaning(Vec3 place, float yaw) {
        this.place = place;
        this.yaw = yaw;
    }

    /** @param isRidden nobody on it: it lies flat */
    void tick(Vec3 now, float heading, boolean isRidden) {
        Vec3 gone = now.subtract(place);
        float turned = Mth.wrapDegrees(heading - yaw);
        place = now;
        yaw = heading;
        if (gone.length() > LEAP) {
            gone = Vec3.ZERO;
            turned = 0;
        }
        float wantedRoll = 0;
        float wantedPitch = 0;
        if (isRidden) {
            double slips = gone.dot(Vec3.directionFromRotation(0, heading + 90));
            wantedRoll = (float) (Math.atan(turned * Mth.DEG_TO_RAD * (STILL + FAST * gone.length())) * Mth.RAD_TO_DEG + SLIPS * slips);
            wantedPitch = gone.length() < MOVES ? 0 : (float) (Mth.atan2(-gone.y, Math.max(SOFT, gone.horizontalDistance())) * Mth.RAD_TO_DEG);
        }
        rollBefore = roll;
        pitchBefore = pitch;
        roll = Mth.lerp(FOLLOW, roll, Mth.clamp(wantedRoll, -MOST, MOST));
        pitch = Mth.lerp(FOLLOW, pitch, Mth.clamp(wantedPitch, -DIVES, DIVES));
    }

    /** To the right when it is positive. */
    public float roll(float partialTick) {
        return Mth.lerp(partialTick, rollBefore, roll);
    }

    /** Its nose down when it is positive. */
    public float pitch(float partialTick) {
        return Mth.lerp(partialTick, pitchBefore, pitch);
    }
}
