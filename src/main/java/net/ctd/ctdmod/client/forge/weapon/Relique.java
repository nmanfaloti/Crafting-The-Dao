package net.ctd.ctdmod.client.forge.weapon;

import java.lang.Math;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Outils de sculpture des armes et de leurs pouvoirs : barres, pics, blocs. La main tient l'origine, l'arme monte en +y, le tranchant regarde +x. */
class Relique extends Modele {
    /** Vide, pour qui bâtit ses propres formes. */
    Relique(int rang) {
        super(rang);
    }

    // ------------------------------------------------------------------ morceaux

    /** Pièce ronde le long d'une courbe. */
    void barre(int m, Vector3f[] c, float[] r, int cotes) {
        matiere = m;
        tube(PIECE, c, r, r, cotes);
    }

    void picM(int m, Vector3f p, Vector3f d, float lg, float r, int pans) {
        matiere = m;
        pic(PIECE, p, d, lg, r, pans, .4F);
    }

    /** Bloc chanfreiné, évasé vers le haut selon ev. */
    void bloc(int m, float x, float y, float z, float hx, float hy, float hz, float ev, int volutes) {
        matiere = m;
        motifs = volutes;
        float c = Math.min(hx, Math.min(hy, hz)) * .30F;
        float[] ys = {-hy, -hy + c, hy - c, hy};
        Vector3f[][] p = new Vector3f[4][9];
        for (int i = 0; i < 4; i++) {
            float r = i == 0 || i == 3 ? c : 0, e = Mth.lerp((ys[i] + hy) / (2 * hy), 1, ev), ax = hx * e - r, az = hz * e - r;
            float[] xs = {ax, ax, ax - c, c - ax, -ax, -ax, c - ax, ax - c, ax}, zs = {c - az, az - c, az, az, az - c, c - az, -az, -az, c - az};
            for (int j = 0; j < 9; j++) p[i][j] = v(x + xs[j], y + ys[i], z + zs[j]);
        }
        for (int i = 0; i < 3; i++) for (int j = 0; j < 8; j++) plat(2 * hy, p[i][j], p[i + 1][j], p[i + 1][j + 1], p[i][j + 1], ys[i] + hy, ys[i + 1] + hy, x, y, z);
        for (int i = 0; i < 4; i += 3) for (int j = 0; j < 4; j++) plat(2 * hy, p[i][j], p[i][j + 1], p[i][7 - j], p[i][(8 - j) % 8], 0, .03F, x, y, z);
        motifs = 0;
    }

    private void plat(float lg, Vector3f a, Vector3f b, Vector3f c, Vector3f d, float v0, float v1, float x, float y, float z) {
        Vector3f no = new Vector3f(c).sub(a).cross(new Vector3f(d).sub(b));
        if (no.lengthSquared() < 1e-16F) return;
        no.normalize();
        if (no.dot(new Vector3f(a).add(c).mul(.5F).sub(x, y, z)) < 0) no.negate();
        quad(PIECE, lg, new Vector3f[] {new Vector3f(a), new Vector3f(b), new Vector3f(c), new Vector3f(d)}, new Vector3f[] {no, no, no, no}, new float[] {-1, v0, -1, v1, 1, v1, 1, v0});
    }
}
