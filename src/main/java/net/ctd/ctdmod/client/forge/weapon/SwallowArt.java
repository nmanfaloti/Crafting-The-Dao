package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Vector3f;

import net.minecraft.util.Mth;

/** Draws a swallow of light: two long wings like blades, a thin body and a forked tail. */
final class SwallowArt {
    static final int SKY = 0x9FDCFF;
    /** Points along a wing. */
    private static final int WING = 6;
    private static final float SPAN = 1;
    private static final float SWEPT = 0.75f;
    private static final float DEEP = 0.34f;

    private SwallowArt() {
    }

    /**
     * @param way  where it flies, of length 1
     * @param size of a wing, in blocks
     * @param flap how high the wings are, -1 to 1
     */
    static void draw(LightBrush light, Vector3f at, Vector3f way, float size, float flap, int rgb, float strength, int seed) {
        Vector3f side = new Vector3f(way).cross(0, 1, 0);
        side = side.lengthSquared() < 1e-4f ? new Vector3f(1, 0, 0) : side.normalize();
        Vector3f up = new Vector3f(side).cross(way).normalize();
        for (int s = -1; s <= 1; s += 2) {
            Vector3f[] back = new Vector3f[WING];
            Vector3f[] front = new Vector3f[WING];
            for (int i = 0; i < WING; i++) {
                float k = 1 - (float) i / (WING - 1);                                    // the light is the brightest at the last one: the body
                float bow = Mth.sin(k * Mth.PI * 0.75f);
                Vector3f edge = new Vector3f(at).fma(size * (0.22f * bow - SWEPT * k * k), way).fma(s * size * SPAN * k, side).fma(size * flap * (0.75f * bow - 0.35f * k), up);
                front[i] = edge;
                back[i] = new Vector3f(edge).fma(-size * DEEP * (1 - k * k) - 0.01f, way);
            }
            light.trail(LightBrush.Light.SLASH, back, front, rgb, strength, seed);
            light.trail(LightBrush.Light.SLASH, back, front, 0xFFFFFF, 0.55f * strength, seed + 1);
            Vector3f rump = new Vector3f(at).fma(-0.25f * size, way);
            light.line(LightBrush.Light.CUT, rump, new Vector3f(at).fma(-1.05f * size, way).fma(s * 0.28f * size, side), 0.05f * size, rgb, strength, seed);
        }
        light.line(LightBrush.Light.CUT, new Vector3f(at).fma(-0.6f * size, way), new Vector3f(at).fma(0.5f * size, way), 0.12f * size, 0xFFFFFF, strength, seed);
    }
}
