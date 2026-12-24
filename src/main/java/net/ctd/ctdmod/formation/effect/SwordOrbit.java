package net.ctd.ctdmod.formation.effect;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Where the swords of a {@link SwordArrayEffect} turn, the same on both sides. They form two rings when many. */
public final class SwordOrbit {
    /** The swords never go higher than this over the floor of the centre, in blocks. */
    public static final float TOP = 4.5f;

    private static final float HEIGHT = 3.2f;
    private static final float SECOND_RING_HEIGHT = 0.7f;
    private static final float FLOATING = 0.2f;
    private static final int FLOATING_TICKS = 60;

    /** Distance from the centre to the first ring, as a share of the radius of the formation. */
    private static final float DISTANCE = 0.8f;
    private static final float MAX_DISTANCE = 5;
    private static final float SECOND_RING = 0.65f;
    /** With more swords than this, every other one is in the second ring. */
    private static final int ONE_RING = 6;
    private static final int TURN_TICKS = 240;

    private SwordOrbit() {
    }

    /** Position of a sword, from the middle of the floor of the centre. */
    public static Vec3 position(int sword, int count, int radius, long time, float partialTick) {
        boolean isSecondRing = count > ONE_RING && sword % 2 != 0;
        float turn = (float) sword / count
                + (isSecondRing ? -1 : 1) * (time % TURN_TICKS + partialTick) / TURN_TICKS;
        float distance = Math.min(radius * DISTANCE, MAX_DISTANCE) * (isSecondRing ? SECOND_RING : 1);
        float floating = Mth.sin((time % FLOATING_TICKS + partialTick) / FLOATING_TICKS * Mth.TWO_PI + sword);
        return new Vec3(distance * Mth.cos(turn * Mth.TWO_PI),
                HEIGHT + (isSecondRing ? SECOND_RING_HEIGHT : 0) + FLOATING * floating,
                distance * Mth.sin(turn * Mth.TWO_PI));
    }
}
