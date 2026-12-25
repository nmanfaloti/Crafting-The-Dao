package net.ctd.ctdmod.client.forge.weapon;

import net.minecraft.util.Mth;

/** A mortal dagger, one of a pair: a short leaf of steel, a guard whose wings turn to the point, and a ring at the end of its handle. */
final class PlainDagger extends PlainWeapon {
    private static final float LOW = 0.015f, TIP = 0.56f;
    /** Half width at the guard, at the waist and at the belly. */
    private static final float WIDE = 0.043f, WAIST = 0.031f, BELLY = 0.041f, WAIST_AT = 0.30f, BELLY_AT = 0.62f, RIDGE = 0.0135f;

    private static final float HANDLE_LOW = -0.225f, HANDLE_HIGH = -0.048f, HANDLE = 0.0215f, FLAT = 0.82f;
    private static final int TURNS = 12, SIDES = 24;
    private static final float RING_AT = -0.283f, RING = 0.034f, RING_THICK = 0.0088f;

    PlainDagger() {
        longueur = TIP;
        largeur = 2 * WIDE;
        doubleEdged(LOW, TIP, 48, PlainDagger::halfWidth, RIDGE);
        guard();
        turned(BRASS, SIDES, FLAT, -0.024f, 0.024f, -0.032f, 0.029f, -0.044f, 0.029f, -0.049f, 0.026f, -0.049f, 0.018f);
        wound(CORD, HANDLE_LOW, HANDLE_HIGH, TURNS, SIDES, FLAT, 0.0030f, k -> HANDLE + 0.0035f * Mth.sin(Mth.PI * k));
        ring();
        tassel(v(0, RING_AT - RING - 0.004, 0), v(0.010, RING_AT - RING - 0.050, 0.004), 0.075f, 22);
    }

    private static float halfWidth(float along) {
        if (along < WAIST_AT) {
            return Mth.lerp(smooth(along / WAIST_AT), WIDE, WAIST);
        }
        if (along < BELLY_AT) {
            return Mth.lerp(smooth((along - WAIST_AT) / (BELLY_AT - WAIST_AT)), WAIST, BELLY);
        }
        return BELLY * (1 - (float) Math.pow((along - BELLY_AT) / (1 - BELLY_AT), 1.75));
    }

    private static float smooth(float k) {
        return k * k * (3 - 2 * k);
    }

    /** Two small horns around the foot of the blade. */
    private void guard() {
        round(BRASS, ligne(40, k -> {
            float side = 2 * k - 1;
            float out = Math.abs(side);
            return v(0.088 * Math.sin(1.35 * side) / Math.sin(1.35), -0.010 + 0.052 * Math.pow(out, 2.6), 0);
        }), at -> v(0, 0, 1), PlainDagger::hornTall, k -> 1.05f * hornTall(k), 18);
        turned(BRASS, SIDES, 0.50f, -0.026f, 0.020f, -0.024f, 0.040f, -0.012f, 0.052f, 0.012f, 0.053f, 0.022f, 0.050f, 0.024f, 0.040f);
    }

    private static float hornTall(float k) {
        float out = Math.abs(2 * k - 1);
        return Mth.lerp(out, 0.0205f, 0.0095f) * Mth.sqrt(Math.max(0, 1 - (float) Math.pow(out, 14)));
    }

    private void ring() {
        turned(BRASS, SIDES, FLAT, -0.220f, 0.018f, -0.220f, 0.0265f, -0.225f, 0.0285f, -0.236f, 0.0270f, -0.246f, 0.0170f, -0.254f, 0.0110f);
        round(BRASS, ligne(36, k -> v(RING * Mth.sin(Mth.TWO_PI * k), RING_AT + RING * Mth.cos(Mth.TWO_PI * k), 0)), at -> v(0, 0, 1), k -> RING_THICK, k -> RING_THICK, 14);
    }
}
