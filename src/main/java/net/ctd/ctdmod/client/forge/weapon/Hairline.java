package net.ctd.ctdmod.client.forge.weapon;

import org.joml.Vector3f;

import net.minecraft.util.Mth;

/** The light of a blade so sharp that nothing is seen of the cut but a hair: one line, very bright, that grows finer until it is gone. */
final class Hairline {
    /** How much smoother than told the line is. */
    private static final int PARTS = 3;
    private static final int WHITE = 0xFFFFFF;
    /** The share of the light that stays white over the colour of the weapon. */
    private static final float GLOW = 0.55f;

    private Hairline() {
    }

    /**
     * @param line where the point of the blade went
     * @param half half of its width with its glow, in blocks, @param left from 1, just drawn, to 0, gone
     */
    static void draw(LightBrush light, Vector3f[] line, float half, int rgb, float left) {
        Vector3f[] outer = smooth(line);
        float whole = left * left;
        light.ribbon(LightBrush.Light.CUT, outer, k -> half * (0.35f + 0.65f * left), rgb, k -> whole, true, 1);
        light.ribbon(LightBrush.Light.CUT, outer, k -> half * 0.45f * left, WHITE, k -> GLOW * whole, true, 2);
    }

    /** The same line with more places: a thin one shows its corners. */
    private static Vector3f[] smooth(Vector3f[] told) {
        int last = told.length - 1;
        Vector3f[] out = new Vector3f[last * PARTS + 1];
        for (int i = 0; i < out.length; i++) {
            int at = Math.min(last - 1, i / PARTS);
            float part = (float) (i - at * PARTS) / PARTS;
            Vector3f a = told[Math.max(0, at - 1)];
            Vector3f b = told[at];
            Vector3f c = told[at + 1];
            Vector3f d = told[Math.min(last, at + 2)];
            out[i] = new Vector3f(Mth.catmullrom(part, a.x, b.x, c.x, d.x), Mth.catmullrom(part, a.y, b.y, c.y, d.y), Mth.catmullrom(part, a.z, b.z, c.z, d.z));
        }
        return out;
    }
}
