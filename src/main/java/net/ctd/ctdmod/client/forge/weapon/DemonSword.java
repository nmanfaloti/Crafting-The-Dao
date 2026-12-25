package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;

import java.util.function.Function;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The primordial sword: a broad dark blade with a panel of pale steel, a guard shaped as a roof that bears a face, and a handle in knots like bamboo.
 * What is drawn on it (runes, name, face) comes from a picture made by tools/models3d/demon_sword_ink.py: here each point only tells where it is.
 */
final class DemonSword extends Relique {
    /** Its own kind of surface for the shader, with its own matters. */
    private static final int SURFACE = 15;
    private static final int DARK = 0, PALE = 1, LACQUER = 2, IRON = 3, WISP = 4;
    /** Told to the shader for what looks backwards: there the drawing is turned round, to be read from that side. */
    private static final int BACK = 1;

    private static final float LOW = 0.05f, TIP = 1.95f, SHOULDER = 1.60f, WIDE = 0.080f;
    private static final float PANEL_LOW = 0.44f, PANEL_SHOULDER = 1.56f, PANEL_TIP = 1.86f, PANEL_WIDE = 0.047f;
    /** Half thickness of the blade, then of its panel, at its rim and on its ridge. */
    private static final float THICK = 0.018f, RIM = 0.022f, RIDGE = 0.026f;
    private static final int ALONG = 60;

    /** Outline of the roof, from its top to its corner. */
    private static final float[][] ROOF = {{0, 0.212f}, {0.022f, 0.180f}, {0.048f, 0.150f}, {0.080f, 0.122f}, {0.118f, 0.100f}, {0.158f, 0.086f}, {0.172f, 0.090f}};
    private static final float EAVES = 0.006f;
    /** Height and radius of the handle, from the guard down. */
    private static final float[][] HANDLE = {{0.01f, 0.031f}, {-0.02f, 0.031f}, {-0.10f, 0.028f}, {-0.185f, 0.032f}, {-0.30f, 0.027f}, {-0.40f, 0.031f}, {-0.46f, 0.031f}, {-0.525f, 0.040f}, {-0.535f, 0.036f}};
    private static final float[] KNOTS = {-0.012f, -0.195f, -0.405f, -0.520f};
    private static final int SIDES = 20;

    private static final int WISPS = 6;

    DemonSword() {
        super(5);
        longueur = TIP;
        largeur = 2 * WIDE;
        blade();
        panel();
        guard();
        handle();
        wisps();
    }

    // ------------------------------------------------------------------ surfaces

    /** A flat face, on the side of its normal; {@code back} turns the drawing. */
    private void face(int matter, boolean back, Vector3f... corners) {
        Vector3f normal = new Vector3f(corners[2]).sub(corners[0]).cross(new Vector3f(corners[3]).sub(corners[1]));
        if (normal.lengthSquared() < 1e-14f) {
            return;
        }
        normal.normalize();
        float[] uv = new float[8];
        for (int i = 0; i < 4; i++) {
            uv[2 * i] = back ? -corners[i].x : corners[i].x;
            uv[2 * i + 1] = corners[i].y;
        }
        matiere = matter;
        motifs = back ? BACK : 0;
        quad(SURFACE, 1, corners, new Vector3f[] {normal, normal, normal, normal}, uv);
    }

    /** The same section all along, front and back: {@code section} gives x and z of its points at a height, from one edge to the other. */
    private void profile(int matter, float low, float high, Function<Float, float[][]> section) {
        for (int i = 0; i < ALONG; i++) {
            float y0 = Mth.lerp((float) i / ALONG, low, high);
            float y1 = Mth.lerp((i + 1f) / ALONG, low, high);
            float[][] a = section.apply(y0);
            float[][] b = section.apply(y1);
            for (int j = 0; j + 1 < a.length; j++) {
                for (int side = -1; side <= 1; side += 2) {
                    face(matter, side < 0, v(a[j][0], y0, side * a[j][1]), v(b[j][0], y1, side * b[j][1]), v(b[j + 1][0], y1, side * b[j + 1][1]), v(a[j + 1][0], y0, side * a[j + 1][1]));
                }
            }
        }
    }

    // ------------------------------------------------------------------ parts

    /** Straight, then drawn in to a point. */
    private static float narrows(float y, float shoulder, float tip, float bend) {
        float k = Mth.clamp((y - shoulder) / (tip - shoulder), 0, 1);
        return 1 - (float) Math.pow(k, bend);
    }

    private void blade() {
        profile(DARK, LOW, TIP, y -> {
            float w = WIDE * narrows(y, SHOULDER, TIP, 1.55f) * Mth.lerp(Mth.clamp(y / SHOULDER, 0, 1), 0.92f, 1);
            float z = THICK * Math.min(1, w / (0.4f * WIDE));
            return new float[][] {{-w, 0}, {-0.74f * w, z}, {0.74f * w, z}, {w, 0}};
        });
    }

    private void panel() {
        Function<Float, float[][]> section = y -> {
            float w = PANEL_WIDE * narrows(y, PANEL_SHOULDER, PANEL_TIP, 1.35f);
            float k = Math.min(1, w / (0.5f * PANEL_WIDE));
            float under = THICK * 0.8f * k;
            return new float[][] {{-w, under}, {-w, RIM * k}, {0, RIDGE * k}, {w, RIM * k}, {w, under}};
        };
        profile(PALE, PANEL_LOW, PANEL_TIP, section);
        float[][] end = section.apply(PANEL_LOW);
        for (int side = -1; side <= 1; side += 2) {                                 // where it starts, cut straight
            for (int j = 1; j < 3; j++) {
                face(DARK, side < 0, v(end[j][0], PANEL_LOW, 0), v(end[j][0], PANEL_LOW, side * end[j][1]), v(end[j + 1][0], PANEL_LOW, side * end[j + 1][1]), v(end[j + 1][0], PANEL_LOW, 0));
            }
        }
    }

    private void guard() {
        for (int half = -1; half <= 1; half += 2) {
            for (int i = 0; i + 1 < ROOF.length; i++) {
                float x0 = half * ROOF[i][0];
                float x1 = half * ROOF[i + 1][0];
                float top0 = ROOF[i][1];
                float top1 = ROOF[i + 1][1];
                float z0 = depth(ROOF[i][0]);
                float z1 = depth(ROOF[i + 1][0]);
                float rim = 0.010f;
                for (int side = -1; side <= 1; side += 2) {
                    face(PALE, side < 0, v(x0, EAVES, side * z0), v(x0, top0 - rim, side * z0), v(x1, top1 - rim, side * z1), v(x1, EAVES, side * z1));
                    face(PALE, side < 0, v(x0, top0 - rim, side * z0), v(x0, top0, side * (z0 - rim)), v(x1, top1, side * (z1 - rim)), v(x1, top1 - rim, side * z1));
                }
                face(IRON, false, v(x0, top0, rim - z0), v(x0, top0, z0 - rim), v(x1, top1, z1 - rim), v(x1, top1, rim - z1));
                face(IRON, false, v(x0, EAVES, -z0), v(x0, EAVES, z0), v(x1, EAVES, z1), v(x1, EAVES, -z1));
            }
            float[] corner = ROOF[ROOF.length - 1];
            float z = depth(corner[0]);
            face(IRON, false, v(half * corner[0], EAVES, -z), v(half * corner[0], EAVES, z), v(half * corner[0], corner[1], z - 0.01f), v(half * corner[0], corner[1], 0.01f - z));
            box(DARK, half * 0.150f, -0.012f, 0.026f, 0.030f, 0.032f);              // feet, hooked inwards
            box(DARK, half * 0.120f, -0.004f, 0.012f, 0.012f, 0.026f);
        }
        box(IRON, 0, -0.002f, 0.100f, 0.010f, 0.030f);
    }

    /** Half thickness of the guard: it swells in the middle, where the face is. */
    private static float depth(float x) {
        return Mth.lerp(Mth.clamp(x / 0.17f, 0, 1), 0.056f, 0.030f);
    }

    private void box(int matter, float x, float y, float hx, float hy, float hz) {
        for (int side = -1; side <= 1; side += 2) {
            face(matter, side < 0, v(x - hx, y - hy, side * hz), v(x - hx, y + hy, side * hz), v(x + hx, y + hy, side * hz), v(x + hx, y - hy, side * hz));
            face(matter, false, v(x + side * hx, y - hy, -hz), v(x + side * hx, y + hy, -hz), v(x + side * hx, y + hy, hz), v(x + side * hx, y - hy, hz));
            face(matter, false, v(x - hx, y + side * hy, -hz), v(x - hx, y + side * hy, hz), v(x + hx, y + side * hy, hz), v(x + hx, y + side * hy, -hz));
        }
    }

    private void handle() {
        turned(LACQUER, HANDLE);
        for (float y : KNOTS) {
            float r = 0.0355f + (y < -0.5f ? 0.007f : 0);
            turned(IRON, new float[][] {{y + 0.011f, r - 0.006f}, {y + 0.007f, r}, {y - 0.007f, r}, {y - 0.011f, r - 0.006f}});
        }
        float[] end = HANDLE[HANDLE.length - 1];
        turned(IRON, new float[][] {{end[0], end[1]}, {end[0] - 0.004f, 0.0001f}});
    }

    /** Turned on a lathe, a little flat; {@code shape} is made of heights and radii, from the top down. */
    private void turned(int matter, float[][] shape) {
        for (int i = 0; i + 1 < shape.length; i++) {
            for (int j = 0; j < SIDES; j++) {
                Vector3f[] p = new Vector3f[4];
                Vector3f[] n = new Vector3f[4];
                float[] uv = new float[8];
                boolean back = Mth.sin(Mth.TWO_PI * (j + 0.5f) / SIDES) < 0;
                for (int c = 0; c < 4; c++) {
                    float[] at = shape[c == 1 || c == 2 ? i + 1 : i];
                    float angle = Mth.TWO_PI * (j + (c >= 2 ? 1 : 0)) / SIDES;
                    p[c] = v(at[1] * Mth.cos(angle), at[0], 0.86f * at[1] * Mth.sin(angle));
                    n[c] = v(Mth.cos(angle), slope(shape, c == 1 || c == 2 ? i + 1 : i), Mth.sin(angle)).normalize();
                    uv[2 * c] = back ? -p[c].x : p[c].x;
                    uv[2 * c + 1] = p[c].y;
                }
                matiere = matter;
                motifs = back ? BACK : 0;
                quad(SURFACE, 1, p, n, uv);
            }
        }
    }

    /** How the surface leans at a height, between its two neighbours: no facet shows. */
    private static float slope(float[][] shape, int at) {
        float[] above = shape[Math.max(0, at - 1)];
        float[] below = shape[Math.min(shape.length - 1, at + 1)];
        return (below[1] - above[1]) / (above[0] - below[0]);
    }

    /** Sickles of black and red energy that run along the blade. The shader makes them come and go. */
    private void wisps() {
        int n = 16;
        for (int i = 0; i < WISPS; i++) {
            int side = i % 2 * 2 - 1;
            float foot = 0.22f + 1.15f * i / WISPS;
            float tall = 0.52f + 0.16f * alea(i + 3);
            float out = 0.030f + 0.030f * alea(i + 21);
            float z = 0.05f * (alea(i + 40) - 0.5f);
            Vector3f[][] rim = new Vector3f[2][n + 1];
            for (int k = 0; k <= n; k++) {
                float t = (float) k / n;
                float x = side * (WIDE * 0.80f + out * Mth.sin(Mth.PI * 0.85f * t));
                float half = 0.013f * (float) Math.pow(Mth.sin(Mth.PI * Math.min(0.999f, t * 0.96f + 0.04f)), 0.8);
                rim[0][k] = v(x - half, foot + tall * t, z);
                rim[1][k] = v(x + half, foot + tall * t, z + 0.02f * Mth.sin(3 * t));
            }
            matiere = WISP;
            motifs = 0;
            for (int k = 0; k < n; k++) {
                Vector3f normal = v(0, 0, 1);
                quad(SURFACE, 0.1f + 0.14f * i, new Vector3f[] {rim[0][k], rim[0][k + 1], rim[1][k + 1], rim[1][k]}, new Vector3f[] {normal, normal, normal, normal},
                        new float[] {-side, (float) k / n, -side, (k + 1f) / n, side, (k + 1f) / n, side, (float) k / n});
            }
        }
    }
}
