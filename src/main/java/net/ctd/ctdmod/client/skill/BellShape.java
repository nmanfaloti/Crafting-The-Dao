package net.ctd.ctdmod.client.skill;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleFunction;

import org.joml.Vector2f;
import org.joml.Vector3f;

import net.minecraft.util.Mth;

/** The bell itself: a surface of revolution whose mouth has eight lobes, and what is carved on it. A place on it is an angle and a height from 0 to 1. */
final class BellShape {
    /** In blocks. */
    static final float TALL = 2.62f;
    private static final float GROUND = 0.02f;
    private static final float LOBE = 0.13f;
    /** Heights, and how far from its axis it is there. */
    private static final float[][] PROFILE = {{0, 1.16f}, {0.03f, 1.09f}, {0.09f, 1.02f}, {0.20f, 0.96f}, {0.45f, 0.90f}, {0.70f, 0.85f}, {0.82f, 0.80f},
            {0.90f, 0.70f}, {0.955f, 0.52f}, {0.985f, 0.30f}, {1, 0.02f}};
    private static final float TURN = Mth.TWO_PI;

    /** What is carved. @param width half of it, in blocks @param places angle and height of each point */
    record Carving(float width, Vector2f[] places, Vector3f[] points, Vector3f[] normals) {
    }

    static final List<Carving> CARVINGS = carve();

    private BellShape() {
    }

    static float radius(float height) {
        float h = Mth.clamp(height, 0, 1);
        int i = 0;
        while (i < PROFILE.length - 2 && h > PROFILE[i + 1][0]) {
            i++;
        }
        float wide = PROFILE[i + 1][0] - PROFILE[i][0];
        float t = (h - PROFILE[i][0]) / wide;
        return (2 * t * t * t - 3 * t * t + 1) * PROFILE[i][1] + (t * t * t - 2 * t * t + t) * wide * slope(i)
                + (3 * t * t - 2 * t * t * t) * PROFILE[i + 1][1] + (t * t * t - t * t) * wide * slope(i + 1);
    }

    private static float slope(int i) {
        float[] before = PROFILE[Math.max(i - 1, 0)];
        float[] after = PROFILE[Math.min(i + 1, PROFILE.length - 1)];
        return (after[1] - before[1]) / (after[0] - before[0]);
    }

    static Vector3f at(float angle, float height) {
        float r = radius(height);
        double mouth = Math.pow(Math.max(0, 1 - height), 8) * LOBE * (1 - Math.pow(Math.abs(Mth.cos(4 * angle)), 1.5));
        return new Vector3f(r * Mth.cos(angle), TALL * height + GROUND + (float) mouth, r * Mth.sin(angle));
    }

    /** Which way is out. */
    static Vector3f normal(float angle, float height) {
        float step = 0.004f;
        float h = Mth.clamp(height, step, 1 - step);
        return at(angle, h + step).sub(at(angle, h - step)).cross(at(angle + step, h).sub(at(angle - step, h))).normalize();
    }

    // ------------------------------------------------------------------ what is carved, from the mouth to the crown

    private static List<Carving> carve() {
        List<Carving> all = new ArrayList<>();
        hoop(all, 0.028f, 0.011f);
        hoop(all, 0.052f, 0.005f);
        for (int i = 0; i < 16; i++) {
            cloud(all, TURN * i / 16);
        }
        hoop(all, 0.150f, 0.005f);
        hoop(all, 0.166f, 0.009f);
        for (int i = 0; i < 12; i++) {
            float c = TURN * i / 12;
            petal(all, c, 0.23f, 0.180f, 0.325f, 0.010f);
            petal(all, c, 0.11f, 0.192f, 0.275f, 0.006f);
            line(all, 0.006f, 6, t -> new Vector2f(c + TURN / 24, 0.275f + 0.05f * (float) t));
        }
        hoop(all, 0.345f, 0.009f);
        hoop(all, 0.362f, 0.005f);
        for (int i = 0; i < 8; i++) {
            panel(all, TURN * i / 8, i % 2 == 0);
        }
        hoop(all, 0.758f, 0.005f);
        hoop(all, 0.775f, 0.009f);
        for (int i = 0; i < 16; i++) {
            float c = TURN * i / 16;
            petal(all, c, 0.17f, 0.79f, 0.905f, 0.008f);
            line(all, 0.005f, 6, t -> new Vector2f(c, 0.80f + 0.06f * (float) t));
        }
        hoop(all, 0.93f, 0.010f);
        return all;
    }

    /** @param place where it is along the way, from 0 to 1 */
    private static void line(List<Carving> all, float width, int parts, DoubleFunction<Vector2f> place) {
        Vector2f[] places = new Vector2f[parts + 1];
        for (int i = 0; i <= parts; i++) {
            places[i] = place.apply((double) i / parts);
        }
        add(all, width, places);
    }

    private static void add(List<Carving> all, float width, Vector2f[] places) {
        Vector3f[] points = new Vector3f[places.length];
        Vector3f[] normals = new Vector3f[places.length];
        for (int i = 0; i < places.length; i++) {
            normals[i] = normal(places[i].x, places[i].y);
            points[i] = at(places[i].x, places[i].y).fma(0.006f, normals[i]);
        }
        all.add(new Carving(width, places, points, normals));
    }

    private static void hoop(List<Carving> all, float height, float width) {
        line(all, width, 96, t -> new Vector2f(TURN * (float) t, height));
    }

    private static void petal(List<Carving> all, float middle, float wide, float from, float to, float width) {
        for (int side = -1; side <= 1; side += 2) {
            int way = side;
            line(all, width, 14, t -> new Vector2f(middle + way * wide * (float) Math.pow(Math.max(0, Math.sin(Math.PI * t)), 0.75) * (1 - 0.25f * (float) t),
                    Mth.lerp((float) t, from, to)));
        }
    }

    private static void cloud(List<Carving> all, float middle) {
        Vector2f[] places = new Vector2f[33];
        for (int k = 0; k < 11; k++) {
            places[k] = new Vector2f(middle + 0.115f - 0.023f * k, 0.074f + 0.010f * Mth.sin(Mth.PI * k / 10));
        }
        for (int k = 0; k < 22; k++) {
            float left = 1 - k / 22f;
            places[11 + k] = new Vector2f(middle - 0.05f + 0.075f * left * Mth.cos(Mth.PI + k * 0.5f), 0.106f + 0.030f * left * Mth.sin(Mth.PI + 0.35f + k * 0.5f));
        }
        add(all, 0.0075f, places);
    }

    /** Eight of them: nine bosses in one, a flower on its stem between two scrolls in the next. */
    private static void panel(List<Carving> all, float middle, boolean flower) {
        float wide = 0.325f;
        float low = 0.385f;
        float high = 0.735f;
        float cut = 0.02f;
        float[][] corners = {{-wide, low + cut}, {-wide + 0.05f, low}, {wide - 0.05f, low}, {wide, low + cut}, {wide, high - cut}, {wide - 0.05f, high},
                {-wide + 0.05f, high}, {-wide, high - cut}, {-wide, low + cut}};
        for (float inner : new float[] {1, 0.88f}) {
            float flat = inner == 1 ? 1 : 0.92f;
            line(all, inner == 1 ? 0.010f : 0.004f, 48, t -> {
                float along = (float) t * 8;
                int i = Math.min(7, (int) along);
                float k = along - i;
                return new Vector2f(middle + inner * Mth.lerp(k, corners[i][0], corners[i + 1][0]), 0.56f + flat * (Mth.lerp(k, corners[i][1], corners[i + 1][1]) - 0.56f));
            });
        }
        if (flower) {
            flower(all, middle);
            return;
        }
        for (int u = -1; u <= 1; u++) {
            for (int v = 0; v <= 2; v++) {
                float x = middle + u * 0.175f;
                float y = 0.455f + v * 0.105f;
                for (float size : new float[] {0.050f, 0.016f}) {
                    line(all, size == 0.050f ? 0.006f : 0.009f, 18, t -> new Vector2f(x + size * Mth.cos(TURN * (float) t), y + size * 0.36f * Mth.sin(TURN * (float) t)));
                }
            }
        }
    }

    private static void flower(List<Carving> all, float middle) {
        for (float lean = -1; lean <= 1; lean += 0.5f) {
            float tip = 0.690f - 0.050f * Math.abs(lean);
            float aside = 0.17f * lean;
            for (int side = -1; side <= 1; side += 2) {
                int way = side;
                line(all, 0.007f, 10, t -> new Vector2f(middle + aside * (float) t + way * 0.045f * Mth.sin(Mth.PI * (float) t), Mth.lerp((float) t, 0.585f, tip)));
            }
        }
        line(all, 0.008f, 12, t -> new Vector2f(middle + 0.02f * Mth.sin(7 * (float) t), 0.585f - 0.165f * (float) t));
        for (int side = -1; side <= 1; side += 2) {
            int way = side;
            line(all, 0.007f, 19, t -> {
                float k = 19 * (float) t;
                float curl = Math.max(0, k - 10) * 0.5f;
                float out = k == 0 ? 0 : 0.02f + 0.13f * Mth.sin(Math.min(1.6f, k * 0.16f)) - 0.055f * (1 - Mth.cos(curl));
                return new Vector2f(middle + way * out, 0.44f + 0.062f * Mth.sin(Math.min(1.57f, k * 0.12f)) + 0.020f * Mth.sin(curl) - 0.004f * Math.max(0, k - 10));
            });
        }
    }
}
