package net.ctd.ctdmod.client.forge.weapon;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** The mortal sword: a straight jian of clear steel with two edges, a small winged guard of brass and a handle wound with cord. */
final class PlainSword extends PlainWeapon {
    private static final float LOW = 0.02f, TIP = 1.16f, POINT = 0.885f;
    /** Half width of the blade at the guard, and what is left of it where the point begins. */
    private static final float WIDE = 0.047f, NARROWED = 0.80f, RIDGE = 0.0145f;

    private static final float GUARD_WIDE = 0.128f, GUARD_RISE = 0.034f;
    private static final float FLAT = 0.80f;
    private static final float HANDLE_LOW = -0.335f, HANDLE_HIGH = -0.055f, HANDLE = 0.0245f, SWELL = 0.0045f, TURN_RELIEF = 0.0030f;
    private static final int TURNS = 21;
    private static final int SIDES = 24;

    private static final float POMMEL_END = -0.427f;
    private static final int FRINGE = 26;

    PlainSword() {
        longueur = TIP;
        largeur = 2 * WIDE;
        doubleEdged(LOW, TIP, 48, PlainSword::halfWidth, RIDGE);
        collar();
        guard();
        handle();
        pommel();
        tassel();
    }

    /** It narrows slowly, then draws in to a point. */
    private static float halfWidth(float along) {
        float point = Mth.clamp((along - POINT) / (1 - POINT), 0, 1);
        return WIDE * Mth.lerp(Math.min(1, along / POINT), 1, NARROWED) * (1 - (float) Math.pow(point, 1.7));
    }

    /** Holds the blade tight in the guard. */
    private void collar() {
        float wide = WIDE + 0.006f;
        float[] heights = {-0.006f, 0.066f, 0.071f, 0.071f};
        float[] sizes = {1.04f, 1, 0.96f, 0.80f};
        surface(BRASS, grid(3, 8, (k, across) -> {
            int row = Math.round(3 * k);
            float[][] rim = {{1, 0}, {0.72f, 0.0125f}, {0, 0.0185f}, {-0.72f, 0.0125f}, {-1, 0}, {-0.72f, -0.0125f}, {0, -0.0185f}, {0.72f, -0.0125f}, {1, 0}};
            float[] at = rim[Math.round(8 * across)];
            float middle = 1 - Math.abs(at[0]);
            return v(at[0] * wide * sizes[row], heights[row] + (row > 0 ? 0.018f * middle : 0), at[1] * sizes[row]);
        }), true);
    }

    /** Two short wings that rise towards the blade and end in a round lobe. */
    private void guard() {
        surface(BRASS, grid(44, 24, (k, across) -> {
            float side = 2 * k - 1;
            float out = Math.abs(side);
            float end = Mth.sqrt(Math.max(0, 1 - (float) Math.pow(Mth.clamp((out - 0.80f) / 0.20f, 0, 1), 2)));
            float lobe = (float) Math.exp(-Math.pow((out - 0.84f) / 0.12f, 2));
            float tall = (Mth.lerp(smooth(out / 0.62f), 0.036f, 0.0135f) + 0.0105f * lobe) * end;
            float deep = (Mth.lerp(smooth(out / 0.70f), 0.037f, 0.019f) + 0.004f * lobe) * end;
            float angle = Mth.TWO_PI * across;
            return v(GUARD_WIDE * side, -0.012f + GUARD_RISE * out * out + tall * rounded(Mth.sin(angle)), deep * rounded(Mth.cos(angle)));
        }), true);
    }

    private static float smooth(float k) {
        float t = Mth.clamp(k, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Between a circle and a square. */
    private static float rounded(float k) {
        return Math.signum(k) * (float) Math.pow(Math.abs(k), 0.72);
    }

    private void handle() {
        turned(BRASS, SIDES, FLAT, -0.030f, 0.026f, -0.040f, 0.032f, -0.052f, 0.032f, -0.058f, 0.029f, -0.058f, 0.022f);
        wound(CORD, HANDLE_LOW, HANDLE_HIGH, TURNS, SIDES, FLAT, TURN_RELIEF, k -> HANDLE + SWELL * Mth.sin(Mth.PI * k));
    }

    private void pommel() {
        turned(BRASS, SIDES, FLAT, -0.328f, 0.022f, -0.328f, 0.029f, -0.334f, 0.031f, -0.343f, 0.031f, -0.349f, 0.0265f, -0.358f, 0.0265f,
                -0.372f, 0.033f, -0.390f, 0.0415f, -0.402f, 0.0440f, -0.412f, 0.0425f, -0.420f, 0.036f, -0.425f, 0.022f, POMMEL_END, 0);
    }

    /** A short one, tied under the pommel. */
    private void tassel() {
        Vector3f tie = v(0, POMMEL_END + 0.006, 0);
        Vector3f knot = v(0.010, POMMEL_END - 0.050, 0.004);
        thread(HAIR, 0.0042f, 6, line(8, tie, v(0.009, POMMEL_END - 0.022, 0.002), knot));
        round(HAIR, line(8, new Vector3f(knot).add(0, 0.012f, 0), new Vector3f(knot).add(0, -0.016f, 0)), at -> v(0, 0, 1), PlainSword::bead, PlainSword::bead, 10);
        for (int i = 0; i < FRINGE; i++) {
            float angle = i * 2.4f;
            float spread = Mth.sqrt((i + 0.5f) / FRINGE);
            Vector3f out = v(Mth.cos(angle), 0, Mth.sin(angle)).mul(spread);
            float length = 0.090f + 0.012f * alea(i);
            Vector3f top = new Vector3f(knot).add(0, -0.010f, 0);
            Vector3f[] thread = line(5, new Vector3f(top).add(new Vector3f(out).mul(0.005f)), new Vector3f(top).add(new Vector3f(out).mul(0.013f)).add(0, -0.4f * length, 0),
                    new Vector3f(top).add(new Vector3f(out).mul(0.016f)).add(0, -length, 0));
            round(HAIR, thread, at -> v(0.1, 0, 1), k -> 0.0032f * (1 - 0.5f * k), k -> 0.0032f * (1 - 0.5f * k), 4);
        }
    }

    private static float bead(float k) {
        return 0.0125f * Mth.sqrt(Math.max(0, 1 - (2 * k - 1) * (2 * k - 1)));
    }
}
