package net.ctd.ctdmod.client.forge.weapon;

import java.lang.Math;
import java.util.function.Function;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Outils de sculpture des armes : plaques, cornes, ailes, flammes. La main tient l'origine, l'arme monte en +y, le tranchant regarde +x. */
class Relique extends Modele {
    static final int FER = 0, ROUILLE = 1, ACIER = 2, JADE = 3, CRISTAL = 4, OMBRE = 5, DORE = 6, SOLEIL = 7, BOIS = 8, SANGLE = 9, OS = 10, BRONZE = 11, ROUGE = 12, TOILE = 13,
        CORDE = 14, ASTRE = 15, AZUR = 16, PENNE = 17, JOYAU = 18, FEU = 19, ECLAIR = 20, VENIN = 21, NUIT = 22, FEU_OR = 23, JADE_VIF = 24, NUIT_FER = 1;
    private static final float D = Mth.DEG_TO_RAD;
    /** Matière des montures selon le rang. */
    final int monture;
    /** Bouts de l'arc. */
    final Vector3f haut = new Vector3f(), bas = new Vector3f();

    /** Vide, pour qui bâtit ses propres formes. */
    Relique(int rang) {
        super(rang);
        monture = new int[] {FER, BRONZE, ASTRE, DORE, OS, NUIT_FER}[rang];
    }

    // ------------------------------------------------------------------ morceaux

    /** Plaque forgée entre deux bords du plan xy ; biseau en blocs de chaque côté, 0 : tranche droite. */
    void plaque(int m, Vector3f[] a, Vector3f[] b, float ep, float ba, float bb, int volutes) {
        matiere = m;
        motifs = volutes;
        int n = a.length - 1;
        float[] s = new float[n + 1];
        for (int i = 1; i <= n; i++) s[i] = s[i - 1] + new Vector3f(a[i]).add(b[i]).mul(.5F).distance(new Vector3f(a[i - 1]).add(b[i - 1]).mul(.5F));
        float[] u = {ba > 0 ? -1 : -.71F, -.71F, .71F, bb > 0 ? 1 : .71F};
        Vector3f[][] c = new Vector3f[n + 1][4];
        for (int i = 0; i <= n; i++) {
            Vector3f d = new Vector3f(b[i]).sub(a[i]);
            float w = d.length(), max = Math.max(ba, bb), e = max > 0 ? ep * Math.min(1, w / (2.2F * max)) : ep;
            if (w > 1e-6F) d.div(w);
            float xa = Math.min(ba, .45F * w), xb = Math.min(bb, .45F * w);
            c[i][0] = new Vector3f(a[i]).add(0, 0, ba > 0 ? 0 : e);
            c[i][1] = new Vector3f(a[i]).add(d.x * xa, d.y * xa, e);
            c[i][2] = new Vector3f(b[i]).add(-d.x * xb, -d.y * xb, e);
            c[i][3] = new Vector3f(b[i]).add(0, 0, bb > 0 ? 0 : e);
        }
        for (int i = 0; i < n; i++) for (int z = -1; z <= 1; z += 2) for (int j = 0; j < 3; j++) {
            if (j == 0 && ba <= 0 || j == 2 && bb <= 0) continue;
            face(PLAQUE, s[n], new Vector3f[] {c[i][j], c[i + 1][j], c[i + 1][j + 1], c[i][j + 1]}, z, new float[] {u[j], s[i], u[j], s[i + 1], u[j + 1], s[i + 1], u[j + 1], s[i]});
        }
        for (int i = 0; i < n; i++) for (int j = 0; j < 4; j += 3) if ((j == 0 ? ba : bb) <= 0) tranche(s[n], c[i][j], c[i + 1][j], s[i]);
        for (int i = 0; i <= n; i += n) for (int j = 0; j < 3; j++) tranche(s[n], c[i][j], c[i][j + 1], s[i]);
        motifs = 0;
    }

    void face(int genre, float lg, Vector3f[] q, int z, float[] uv) {
        Vector3f[] p = new Vector3f[4];
        for (int i = 0; i < 4; i++) p[i] = v(q[i].x, q[i].y, q[i].z * z);
        Vector3f no = new Vector3f(p[2]).sub(p[0]).cross(new Vector3f(p[3]).sub(p[1]));
        if (no.lengthSquared() < 1e-16F) return;
        no.normalize();
        if (no.z * z < 0) no.negate();
        quad(genre, lg, p, new Vector3f[] {no, no, no, no}, uv);
    }

    void tranche(float lg, Vector3f a, Vector3f b, float s) {
        Vector3f[] p = {v(a.x, a.y, a.z), v(b.x, b.y, b.z), v(b.x, b.y, -b.z), v(a.x, a.y, -a.z)};
        Vector3f no = new Vector3f(p[2]).sub(p[0]).cross(new Vector3f(p[3]).sub(p[1]));
        if (no.lengthSquared() < 1e-16F) return;
        no.normalize();
        quad(PIECE, lg, p, new Vector3f[] {no, no, no, no}, new float[] {-.5F, s, .5F, s, .5F, s + .03F, -.5F, s + .03F});
    }

    /** Polyligne x, y, x, y… en points réguliers. */
    static Vector3f[] trait(int n, double... xy) {
        int k = xy.length / 2;
        float[] s = new float[k];
        for (int i = 1; i < k; i++) s[i] = s[i - 1] + (float) Math.hypot(xy[2 * i] - xy[2 * i - 2], xy[2 * i + 1] - xy[2 * i - 1]);
        Vector3f[] p = new Vector3f[n + 1];
        for (int i = 0, c = 0; i <= n; i++) {
            float w = s[k - 1] * i / n;
            while (c < k - 2 && w > s[c + 1]) c++;
            float t = s[c + 1] > s[c] ? (w - s[c]) / (s[c + 1] - s[c]) : 0;
            p[i] = v(Mth.lerp(t, xy[2 * c], xy[2 * c + 2]), Mth.lerp(t, xy[2 * c + 1], xy[2 * c + 3]), 0);
        }
        return p;
    }

    /** Courbe lisse par les points donnés (Catmull-Rom). */
    static Vector3f[] souple(int n, double... xy) {
        int k = xy.length / 2 - 1;
        return ligne(n, u -> {
            int i = Math.min(k - 1, (int) (u * k));
            float t = u * k - i;
            double[] r = new double[2];
            for (int c = 0; c < 2; c++) {
                double p1 = xy[2 * i + c], p2 = xy[2 * i + 2 + c], p0 = i > 0 ? xy[2 * i - 2 + c] : 2 * p1 - p2, p3 = i + 2 <= k ? xy[2 * i + 4 + c] : 2 * p2 - p1;
                r[c] = .5 * (2 * p1 + (p2 - p0) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t + (3 * p1 - p0 - 3 * p2 + p3) * t * t * t);
            }
            return v(r[0], r[1], 0);
        });
    }

    /** Entailles en V dans un bord, vers l'autre : places (0 à 1), profondeur. */
    static void ebrecher(Vector3f[] a, Vector3f[] b, float prof, float large, float... places) {
        int n = a.length - 1;
        for (float q : places) for (int i = 0; i <= n; i++) {
            float k = 1 - Math.abs((float) i / n - q) / large;
            if (k > 0) a[i].add(vers(a[i], b[i]).mul(prof * k));
        }
    }

    /** Pièce ronde le long d'une courbe. */
    void barre(int m, Vector3f[] c, float[] r, int cotes) {
        matiere = m;
        tube(PIECE, c, r, r, cotes);
    }

    void corne(int m, float r, int cotes, Vector3f... c) {
        int n = c.length - 1;                                                                        // courbe lisse par les points
        if (n < 2) { barre(m, c, larges(n, k -> r * (1 - k * .97F)), cotes); return; }
        int q = n * 6;
        barre(m, ligne(q, u -> {
            int i = Math.min(n - 1, (int) (u * n));
            float t = u * n - i;
            Vector3f p1 = c[i], p2 = c[i + 1], p0 = i > 0 ? c[i - 1] : new Vector3f(p1).mul(2).sub(p2), p3 = i + 2 <= n ? c[i + 2] : new Vector3f(p2).mul(2).sub(p1);
            return new Vector3f(p1).mul(2).add(new Vector3f(p2).sub(p0).mul(t)).add(new Vector3f(p0).mul(2).sub(new Vector3f(p1).mul(5)).add(new Vector3f(p2).mul(4)).sub(p3).mul(t * t))
                .add(new Vector3f(p1).mul(3).sub(p0).sub(new Vector3f(p2).mul(3)).add(p3).mul(t * t * t)).mul(.5F);
        }), larges(q, k -> r * (1 - k * .97F)), cotes);
    }

    void anneau(int m, float y, float r, float h) {
        matiere = m;
        tube(PIECE, new Vector3f[] {v(0, y - h, 0), v(0, y - h * .7F, 0), v(0, y + h * .7F, 0), v(0, y + h, 0)}, new float[] {r * .82F, r, r, r * .82F}, new float[] {r * .82F, r, r, r * .82F}, 8);
    }

    void bouleM(int m, float x, float y, float z, float r, float etire) {
        matiere = m;
        boule(PIECE, x, y, z, r, etire);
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

    /** Aile : pennes en éventail, de l'angle a0 (le plus bas, le plus court) à a1, en degrés depuis +y. */
    void aile(int m, float cote, float x, float y, float z, int n, float a0, float a1, float lg, float large) {
        for (int i = 0; i < n; i++) {
            float k = n == 1 ? 1 : (float) i / (n - 1), a = Mth.lerp(k, a0, a1) * D, l = lg * (.45F + .55F * Mth.sin(Mth.PI * (.18F + .62F * k)));
            Vector3f p = v(cote * x, y, 0);
            Vector3f[] c = ligne(12, t -> new Vector3f(p).add(cote * Mth.sin(a - .30F * t * t) * l * t, Mth.cos(a - .30F * t * t) * l * t, 0));
            Vector3f[] g = new Vector3f[13], d = new Vector3f[13];
            for (int j = 0; j <= 12; j++) {
                float t = j / 12F, la = large * (t < .62F ? .45F + .9F * t : (1 - t) / .38F);
                Vector3f di = new Vector3f(c[Math.min(12, j + 1)]).sub(c[Math.max(0, j - 1)]).normalize();
                g[j] = new Vector3f(c[j]).add(-di.y * la, di.x * la, 0);
                d[j] = new Vector3f(c[j]).add(di.y * la, -di.x * la, 0);
            }
            Matrix4f garde = repere;
            repere = (garde == null ? new Matrix4f() : new Matrix4f(garde)).translate(0, 0, z + .006F * i);
            plaque(m, g, d, .007F, large * .5F, large * .5F, 0);
            repere = garde;
        }
    }

    /** Éclair brisé entre deux points. */
    void foudre(Vector3f a, Vector3f b, float ample, int graine) {
        int n = 7;
        Vector3f[] p = new Vector3f[n + 1];
        for (int i = 0; i <= n; i++) {
            float k = (float) i / n, e = ample * Mth.sin(Mth.PI * k) * (i % 2 == 0 ? 1 : -1);
            p[i] = new Vector3f(a).lerp(b, k).add(e * alea(graine + i, .4F, 1), e * .4F * alea(graine + i + 40, -1, 1), e * alea(graine + i + 80, -1, 1));
        }
        matiere = ECLAIR;
        tube(PIECE, p, larges(n, k -> .0065F * (1 - .7F * k)), larges(n, k -> .0065F * (1 - .7F * k)), 4);
    }

    /** Langues de feu, ou de brume, plantées le long d'une ligne et couchées vers d. */
    void flammes(int m, Vector3f[] c, Vector3f d, float lg, float large, int n) {
        matiere = m;
        for (int i = 0; i < n; i++) {
            float k = (i + .5F) / n, l = lg * alea(i + n * 7, .55F, 1.15F);
            Vector3f p = c[Math.round(k * (c.length - 1))];
            float ph = i * 1.9F;
            tube(PIECE, ligne(8, t -> new Vector3f(p).add(d.x * l * t + .22F * l * t * Mth.sin(t * 4 + ph), d.y * l * t, .12F * l * t * Mth.cos(ph))), larges(8, t -> large * (1 - t) * (.7F + 1.2F * t) + .001F), larges(8, t -> large * .30F * (1 - t) + .001F), 6);
        }
    }

    /** Lanière ou ruban qui pend. */
    void ruban(int m, float large, Vector3f... c) {
        matiere = m;
        int n = c.length - 1;
        Vector3f[] p = ligne(12, u -> { int i = Math.min(n - 1, (int) (u * n)); return new Vector3f(c[i]).lerp(c[i + 1], u * n - i); });
        tube(PIECE, p, larges(12, k -> large * (1 - .35F * k)), larges(12, k -> .003F), 4);
    }

    void poignee(int m, float bas, float haut, float r) {
        matiere = m;
        tube(PIECE, ligne(6, k -> v(0, Mth.lerp(k, bas, haut), 0)), plein(7, r), plein(7, r * .86F), 12);
    }

    /** Pommeau : bloc de fer, bloc de jade, puis pointe de cristal ou d'or. */
    void pommeau(float bas, float r) {
        if (rang == 0) bloc(FER, 0, bas - r * .8F, 0, r * 1.25F, r, r, 1, 0);
        else if (rang == 1) bloc(JADE_VIF, 0, bas - r * .9F, 0, r * 1.35F, r * 1.1F, r, 1, 1);
        else {
            anneau(monture, bas, r * 1.15F, r * .5F);
            Vector3f[] g = trait(24, 0, bas - r * .2, -r * 1.35, bas - r * 1.5, 0, bas - r * 3.6), d = trait(24, 0, bas - r * .2, r * 1.35, bas - r * 1.5, 0, bas - r * 3.6);
            plaque(rang == 2 ? CRISTAL : DORE, g, d, r * .8F, r * .7F, r * .7F, 0);
        }
    }

    // ------------------------------------------------------------------ armes

    void joyau(float x, float y, float z, float r) {
        for (int s = -1; s <= 1; s += 2) bouleM(JOYAU, x, y, s * z, r, 1);
    }

}
