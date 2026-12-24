package net.ctd.ctdmod.formation.breach;

import java.util.Arrays;

/**
 * Something that turns around the middle of the seal. Its angle is in turns and never wraps, so that it can be
 * smoothed. It remembers where it was, to judge what a player did when they saw it.
 */
final class Orbit {
    /** How far back a player may have seen it, in ticks: the delay of the network. */
    static final int MEMORY = 8;

    private final float[] past = new float[MEMORY + 1];
    private float angle;
    private float speed;

    /** @param speed in turns per tick, negative for the other way */
    Orbit(float angle, float speed) {
        this.speed = speed;
        moveTo(angle);
    }

    /** Puts it somewhere at once, as if it had always been there. */
    void moveTo(float newAngle) {
        angle = newAngle;
        Arrays.fill(past, newAngle);
    }

    void tick() {
        System.arraycopy(past, 0, past, 1, MEMORY);
        angle += speed;
        past[0] = angle;
    }

    void reverse() {
        speed = -speed;
    }

    void turnAt(float newSpeed) {
        speed = newSpeed;
    }

    float speed() {
        return speed;
    }

    float angle() {
        return angle;
    }

    /** Where it was some ticks ago, at most {@link #MEMORY}. */
    float angleAgo(float ticks) {
        int whole = Math.min((int) ticks, MEMORY - 1);
        return past[whole] + (past[whole + 1] - past[whole]) * (ticks - whole);
    }
}
