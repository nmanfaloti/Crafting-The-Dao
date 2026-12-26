package net.ctd.ctdmod.client.forge.weapon;

import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The mortal katana: a long curved blade with one edge and its wavy temper line, a four-lobed guard of brass and a handle laced in diamonds. */
final class PlainKatana extends PlainWeapon {
    static final float LOW = 0.015f, TIP = 1.20f;
    private static final float POINT = 0.93f;
    private static final float WIDE = 0.074f, NARROWED = 0.76f, RIDGE = 0.0125f, RIDGE_AT = 0.34f;
    /** How far the point leans to the back of the blade. */
    private static final float CURVE = 0.135f;
    private static final int ROWS = 90;

    private static final float GUARD = 0.082f;
    private static final float HANDLE_LOW = -0.420f, HANDLE_HIGH = -0.052f, HANDLE = 0.0285f, FLAT = 0.74f;
    private static final int LACES = 4, CROSSINGS = 3;

    PlainKatana() {
        longueur = TIP;
        largeur = WIDE;
        blade();
        collar();
        guard();
        handle();
        cap();
    }

    static float lean(float y) {
        float k = Math.max(0, y) / TIP;
        return -CURVE * k * k;
    }

    /** Where a sheath of the same curve is, slid off the blade: by nothing at 0, up to its point at 1. */
    static Matrix4f slid(float part) {
        return slid(part, 1);
    }

    /** @param longer how many times longer than here the blade is shown */
    static Matrix4f slid(float part, float longer) {
        float far = part * TIP;
        return new Matrix4f().translation(lean(far), far * longer, 0).rotateZ((float) Math.atan(2 * CURVE * far / (TIP * TIP * longer)));
    }

    static float width(float k) {
        float point = Mth.clamp((k - POINT) / (1 - POINT), 0, 1);
        return WIDE * Mth.lerp(Math.min(1, k / POINT), 1, NARROWED) * (1 - (float) Math.pow(point, 1.9));
    }

    static Vector3f back(float k) {
        float y = Mth.lerp(k, LOW, TIP);
        return v(lean(y) - WIDE / 2, y, 0);
    }

    /** The fire leans with the blade. */
    @Override
    FlameSheath.Silhouette silhouette(float low, int rows) {
        float from = (low - LOW) / (TIP - LOW);
        Vector3f[] back = ligne(ROWS, k -> back(Mth.lerp(k, from, 1)));
        return FlameSheath.Silhouette.curved(back, ligne(ROWS, k -> back(Mth.lerp(k, from, 1)).add(width(Mth.lerp(k, from, 1)), 0, 0)), RIDGE, rows);
    }

    private void blade() {
        singleEdged(ligne(ROWS, PlainKatana::back), ligne(ROWS, k -> back(k).add(width(k), 0, 0)), RIDGE, RIDGE_AT, PlainKatana::temper, 1);
    }

    /** The temper line: uneven waves along the edge. */
    private static float temper(float k) {
        return 0.70f + 0.050f * Mth.sin(k * 74) + 0.030f * Mth.sin(k * 131 + 1.3f);
    }

    private void collar() {
        float[] heights = {-0.004f, 0.052f, 0.056f, 0.056f};
        float[] sizes = {1.05f, 1, 0.95f, 0.70f};
        float[][] rim = {{0.52f, 0}, {0.20f, 0.0125f}, {-0.16f, 0.0165f}, {-0.50f, 0.0125f}, {-0.54f, 0}, {-0.50f, -0.0125f}, {-0.16f, -0.0165f}, {0.20f, -0.0125f}, {0.52f, 0}};
        surface(BRASS, grid(3, 8, (k, across) -> {
            int row = Math.round(3 * k);
            float[] at = rim[Math.round(8 * across)];
            return v(at[0] * (WIDE + 0.007f) * sizes[row], heights[row], at[1] * sizes[row]);
        }), true);
    }

    /** A plate with four lobes and a raised rim. */
    private void guard() {
        float[][] shape = {{0.30f, 0.001f}, {0.80f, 0.001f}, {0.86f, 0.005f}, {0.96f, 0.005f}, {1, 0.001f}, {1, -0.015f}, {0.96f, -0.019f}, {0.86f, -0.019f}, {0.80f, -0.015f}, {0.30f, -0.015f}};
        surface(IRON, grid(shape.length - 1, 64, (k, across) -> {
            float[] at = shape[Math.round(k * (shape.length - 1))];
            float angle = Mth.TWO_PI * across;
            float radius = GUARD * at[0] * (1 - 0.13f * (float) Math.pow(Math.abs(Mth.cos(2 * angle)), 6) * at[0]);
            return v(radius * Mth.cos(angle), at[1], 0.92f * radius * Mth.sin(angle));
        }), true);
        turned(BRASS, 28, 0.62f, 0.001f, 0.050f, 0.006f, 0.050f, 0.008f, 0.047f, 0.008f, 0.030f);
        turned(BRASS, 28, 0.62f, -0.015f, 0.044f, -0.021f, 0.044f, -0.023f, 0.041f, -0.023f, 0.025f);
        turned(BRASS, 28, FLAT, -0.023f, 0.0385f, -0.027f, 0.0405f, -0.054f, 0.0400f, -0.059f, 0.0385f, -0.059f, 0.022f);
    }

    /** Slimmer in its middle. */
    private static float radius(float y) {
        float k = (y - HANDLE_LOW) / (HANDLE_HIGH - HANDLE_LOW);
        return HANDLE + 0.0035f * (2 * k - 1) * (2 * k - 1);
    }

    /** Leather under flat laces that go around it both ways and cross on its flats. */
    private void handle() {
        tone = 0.15f;
        surface(LEATHER, grid(16, 28, (k, across) -> around(Mth.lerp(k, HANDLE_LOW, HANDLE_HIGH), Mth.TWO_PI * across, 0)), true);
        tone = 1;
        for (int i = 0; i < LACES; i++) {
            for (int way = -1; way <= 1; way += 2) {
                lace(way, Mth.TWO_PI * i / LACES);
            }
        }
    }

    private static Vector3f around(float y, float angle, float above) {
        float radius = radius(y);
        return v((radius + above) * Mth.cos(angle), y, (FLAT * radius + above) * Mth.sin(angle));
    }

    private void lace(int way, float from) {
        int rows = 26 * CROSSINGS;
        float half = 0.0165f;
        float[] along = new float[rows + 1];
        for (int i = 0; i <= rows; i++) {
            along[i] = 0.5f + 0.0001f * i;                                            // in the middle of a turn, all along: a flat lace, not a round cord
        }
        surface(CORD, grid(rows, 4, (k, across) -> {
            float angle = from + way * Mth.TWO_PI * k * CROSSINGS / 2;
            float y = Mth.clamp(Mth.lerp(k, HANDLE_LOW, HANDLE_HIGH) + half * (2 * across - 1), HANDLE_LOW, HANDLE_HIGH);
            float over = 0.0042f + way * 0.0014f * Mth.cos(LACES * angle);                // now above the other one, now under
            return around(y, angle, over - 0.0042f * (float) Math.pow(Math.abs(2 * across - 1), 3));
        }), false, along);
    }

    private void cap() {
        turned(BRASS, 28, FLAT, -0.412f, 0.022f, -0.412f, 0.0395f, -0.417f, 0.0410f, -0.444f, 0.0395f, -0.456f, 0.0345f, -0.463f, 0.0220f, -0.466f, 0);
        tassel(v(0, -0.464, 0), v(0.012, -0.515, 0.004), 0.085f, 26);
    }
}
