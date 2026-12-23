package net.ctd.ctdmod.client.vfx;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.joml.Vector3f;

/** Un éclair ramifié : tracé fractal, branches effilées, coordonnées dans le repère de la scène. */
final class Foudre {

    /** Un tronçon continu. {@code s} : distance depuis l'origine (0 à 1), {@code k} : intensité. */
    record Trace(Vector3f[] pts, Vector3f[] lisse, float s0, float s1, float k0, float k1) {
    }

    final List<Trace> traces = new ArrayList<>();
    final float coeur;
    final float halo;

    Foudre(Random rnd, Vector3f a, Vector3f b, float coeur, float halo, int branches, float chaos, int niveaux) {
        this.coeur = coeur;
        this.halo = halo;
        tracer(rnd, chemin(a, b, niveaux, chaos, rnd), 0, 1, 1, .8F, 2, branches);
    }

    private static Vector3f[] chemin(Vector3f a, Vector3f b, int niveaux, float chaos, Random rnd) {
        Vector3f[] p = {a, b};
        float d = a.distance(b) * chaos;
        for (int n = 0; n < niveaux; n++) {
            Vector3f[] q = new Vector3f[p.length * 2 - 1];
            for (int i = 0; i < p.length; i++) {
                q[2 * i] = p[i];
                if (i + 1 < p.length) {
                    q[2 * i + 1] = new Vector3f(p[i]).lerp(p[i + 1], .5F).add(gauss(rnd, d), gauss(rnd, d), gauss(rnd, d));
                }
            }
            p = q;
            d *= .54F;
        }
        return p;
    }

    private static float gauss(Random rnd, float d) {
        return (float) rnd.nextGaussian() * .55F * d;
    }

    private static float entre(Random rnd, float a, float b) {
        return a + rnd.nextFloat() * (b - a);
    }

    private void tracer(Random rnd, Vector3f[] p, float s0, float s1, float k0, float k1, int profondeur, int branches) {
        int n = p.length;
        int r = Math.max(2, n / 16);
        int pas = Math.max(1, r / 2);
        List<Vector3f> doux = new ArrayList<>();
        for (int i = 0; i < n; i += pas) {
            Vector3f m = new Vector3f();
            int c = 0;
            for (int j = Math.max(0, i - r); j <= Math.min(n - 1, i + r); j++, c++) {
                m.add(p[j]);
            }
            doux.add(m.div(c));
        }
        traces.add(new Trace(p, doux.toArray(new Vector3f[0]), s0, s1, k0, k1));
        if (profondeur == 0) {
            return;
        }
        float longueur = 0;
        for (int i = 1; i < n; i++) {
            longueur += p[i].distance(p[i - 1]);
        }
        int combien = profondeur == 2 ? branches : 1 + rnd.nextInt(3);
        for (int c = 0; c < combien; c++) {
            int i = (int) (entre(rnd, .08F, .88F) * (n - 1));
            Vector3f d = new Vector3f(p[Math.min(n - 1, i + n / 8)]).sub(p[Math.max(0, i - n / 8)]).normalize();
            Vector3f lat = new Vector3f((float) rnd.nextGaussian(), (float) rnd.nextGaussian() * .6F, (float) rnd.nextGaussian() * .5F);
            lat.sub(new Vector3f(d).mul(lat.dot(d))).normalize();
            float l = longueur * entre(rnd, .12F, .34F) * (1 - .5F * i / n);
            Vector3f bout = d.mul(entre(rnd, .5F, 1)).add(lat.mul(entre(rnd, .5F, 1))).normalize().mul(l).add(p[i]);
            float u = (float) i / n;
            float s = s0 + (s1 - s0) * u;
            float k = (k0 + (k1 - k0) * u) * entre(rnd, .38F, .62F);
            tracer(rnd, chemin(p[i], bout, profondeur == 2 ? 5 : 4, .13F, rnd), s, s + (s1 - s0) * l / longueur, k, .03F, profondeur - 1, branches);
        }
    }
}
