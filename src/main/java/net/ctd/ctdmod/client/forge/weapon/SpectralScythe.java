package net.ctd.ctdmod.client.forge.weapon;

import java.util.stream.IntStream;

import org.joml.Vector3f;

import net.minecraft.util.Mth;

/** Draws a scythe of light, as great as asked: the same lines as the real one. */
final class SpectralScythe {
    /** Along the way of the point, then along the shaft; the head of the shaft is at 1. */
    private static final float[][] BACK = {{-0.10f, 1.0f}, {0.00f, 0.96f}, {0.26f, 0.985f}, {0.55f, 0.91f}, {0.80f, 0.72f}, {0.90f, 0.61f}};
    private static final float[][] EDGE = {{-0.02f, 0.86f}, {0.06f, 0.875f}, {0.32f, 0.885f}, {0.52f, 0.85f}, {0.74f, 0.73f}, {0.90f, 0.61f}};
    private static final float[][] SHAFT = {{0, 0.30f}, {0, 0.50f}, {-0.03f, 0.70f}, {-0.11f, 1.05f}};
    private static final int FINE = 5;
    /** Where the light of its blade begins and ends, on the way of the point and along the shaft. */
    static final float[] INNER = {0.45f, 0.90f};
    static final float[] POINT = {0.90f, 0.61f};

    private SpectralScythe() {
    }

    /**
     * @param foot where the hands are
     * @param out  where the shaft goes, and {@code way} where its point goes, both of length 1
     * @param size of the shaft, in blocks
     */
    static void draw(LightBrush light, Vector3f foot, Vector3f out, Vector3f way, float size, int rgb, float strength) {
        Vector3f[] back = line(BACK, foot, out, way, size);
        Vector3f[] edge = line(EDGE, foot, out, way, size);
        Vector3f[] shaft = line(SHAFT, foot, out, way, size);
        // it comes out of nothing: no hand holds it
        light.ribbon(LightBrush.Light.CUT, shaft, k -> 0.075f * size, rgb, k -> strength * k, true, 1);
        light.trail(LightBrush.Light.VEIL, back, edge, rgb, 0.9f * strength, 2);
        // and from its point: that light goes out towards its beginning
        light.trail(LightBrush.Light.VEIL, turned(edge), turned(back), rgb, 0.9f * strength, 2);
        light.trail(LightBrush.Light.SLASH, back, edge, rgb, 0.8f * strength, 6);
        // the edge itself, the brightest of all, thinner towards its point
        light.ribbon(LightBrush.Light.CUT, edge, k -> 0.05f * size * (1 - 0.6f * k), rgb, k -> strength, true, 3);
        light.ribbon(LightBrush.Light.CUT, back, k -> 0.022f * size, rgb, k -> 0.6f * strength, true, 4);
    }

    private static Vector3f[] turned(Vector3f[] line) {
        return IntStream.range(0, line.length).mapToObj(i -> line[line.length - 1 - i]).toArray(Vector3f[]::new);
    }

    static Vector3f at(float[] place, Vector3f foot, Vector3f out, Vector3f way, float size) {
        return new Vector3f(foot).fma(place[0] * size, way).fma(place[1] * size, out);
    }

    /** The same points, with others between them on a smooth curve. */
    private static Vector3f[] line(float[][] told, Vector3f foot, Vector3f out, Vector3f way, float size) {
        int last = (told.length - 1) * FINE;
        return IntStream.rangeClosed(0, last).mapToObj(i -> {
            int n = Math.min(told.length - 2, i / FINE);
            float k = (float) i / FINE - n;
            float[] a = told[Math.max(0, n - 1)], b = told[n], c = told[n + 1], d = told[Math.min(told.length - 1, n + 2)];
            return at(new float[] {Mth.catmullrom(k, a[0], b[0], c[0], d[0]), Mth.catmullrom(k, a[1], b[1], c[1], d[1])}, foot, out, way, size);
        }).toArray(Vector3f[]::new);
    }
}
