package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Vector3f;

import net.minecraft.util.Mth;

/** What is left of a wide trail when it comes apart: fine threads along the way of the blade, that go out one after the other. */
final class Threads {
    private static final int COUNT = 8;
    /** Half of it, as a share of the width of the trail. */
    private static final float WIDTH = 0.014f;
    /** The first one goes out this far before the last one, as a share of the time they have. */
    private static final float SPREAD = 0.45f;
    /** How far they drift apart, in blocks. */
    private static final float DRIFT = 0.10f;
    private static final float STRENGTH = 0.8f;

    private Threads() {
    }

    /**
     * @param inner where one end of the blade went, its head last, and {@code outer} the other one
     * @param shown 1 while the blade cuts, then down to 0
     */
    static void draw(LightBrush light, Vector3f[] inner, Vector3f[] outer, int rgb, float shown) {
        float loose = 1 - shown;
        if (loose <= 0) {
            return;
        }
        float width = WIDTH * inner[inner.length - 1].distance(outer[outer.length - 1]);
        for (int i = 0; i < COUNT; i++) {
            float across = (i + Modele.alea(i, 0.15f, 0.85f)) / COUNT;
            float life = 1 - SPREAD * Modele.alea(i + 20, 0, 1);
            float left = Mth.clamp(1 - loose / life, 0, 1) * Math.min(1, loose * 6);
            if (left <= 0) {
                continue;
            }
            float off = DRIFT * loose * Modele.alea(i + 40, -1, 1);
            Vector3f[] thread = new Vector3f[outer.length];
            for (int n = 0; n < thread.length; n++) {
                thread[n] = new Vector3f(inner[n]).lerp(outer[n], across + off);
            }
            light.ribbon(LightBrush.Light.CUT, thread, k -> width * (0.5f + across) * Mth.sin(Mth.PI * (0.05f + 0.9f * k)), rgb, k -> STRENGTH * left * k, true, i);
        }
    }
}
