package net.ctd.ctdmod.combat;

/** How firmly someone stands. Blows wear it, calm restores it; at nothing, they are broken. */
public final class Posture {
    public static final float MAX = 100;
    /** Ticks without losing any before it comes back. */
    private static final int CALM = 40;
    /** What comes back at each tick. */
    private static final float RETURN = 0.9f;
    /** The client may be this far ahead of the server while it comes back; further, some was lost. */
    private static final float AHEAD = 3 * RETURN;

    private float value = MAX;
    private int calm;

    public float value() {
        return value;
    }

    public void set(float value) {
        this.value = Math.clamp(value, 0, MAX);
    }

    /** What the server told: after a loss, the client too waits for calm. */
    public void follow(float told) {
        if (told < value - AHEAD) {
            calm = 0;
        }
        set(told);
    }

    /** Tells whether it has just come to nothing. */
    public boolean lose(float amount) {
        if (amount <= 0 || value <= 0) {
            return false;
        }
        calm = 0;
        set(value - amount);
        return value <= 0;
    }

    public void regain(float amount) {
        set(value + amount);
    }

    /** @param ease how well someone recovers, 1 as usual */
    public void tick(float ease) {
        if (++calm > CALM) {
            regain(RETURN * ease);
        }
    }
}
