package net.ctd.ctdmod.client.vfx;

import net.minecraft.util.Mth;

/** Petites courbes d'animation : suites de couples (image, valeur). */
final class Courbe {

    private Courbe() {
    }

    /** Interpolation linéaire entre les clés {@code image, valeur, image, valeur…}. */
    static float lin(float f, float... cles) {
        return lire(f, false, cles);
    }

    /** Interpolation adoucie entre les clés. */
    static float doux(float f, float... cles) {
        return lire(f, true, cles);
    }

    private static float lire(float f, boolean adoucir, float[] c) {
        if (f <= c[0]) {
            return c[1];
        }
        for (int i = 2; i < c.length; i += 2) {
            if (f <= c[i]) {
                float u = (f - c[i - 2]) / (c[i] - c[i - 2]);
                return Mth.lerp(adoucir ? lisse(u) : u, c[i - 1], c[i + 1]);
            }
        }
        return c[c.length - 1];
    }

    static float lisse(float u) {
        float v = borne(u);
        return v * v * (3 - 2 * v);
    }

    static float borne(float u) {
        return Mth.clamp(u, 0, 1);
    }

    static float puis(float a, float b) {
        return (float) Math.pow(Math.max(0, a), b);
    }

    static float fract(float a) {
        return a - (float) Math.floor(a);
    }

    static float sin(double a) {
        return (float) Math.sin(a);
    }

    static float cos(double a) {
        return (float) Math.cos(a);
    }
}
