package net.ctd.ctdmod.client.forge.weapon;

import java.lang.Math;
import java.util.function.Function;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Armes détaillées, six rangs : mortel, terrestre, céleste, divin, immortel, primordial. Une silhouette propre à chaque rang. */
class Merveille extends Relique {
    private static final float D = Mth.DEG_TO_RAD, TAU = Mth.TWO_PI;
    /** Formes de trou. */
    static final int ROND = 0, FENTE = 1, LOSANGE = 2, FLAMME = 3;

    /** Trou : distance le long de la lame, demi-longueur, demi-largeur, écart au milieu, forme. */
    record Trou(float s, float l, float w, float x, int forme) {
        float demi(float t) {
            float a = 1 - t * t;
            return a <= 0 ? 0 : w * switch (forme) {
                case FENTE -> Math.min(1, Mth.sqrt((1 - Math.abs(t)) * 5));
                case LOSANGE -> 1 - Math.abs(t);
                case FLAMME -> Mth.sqrt(a) * (1 - .45F * t);
                default -> Mth.sqrt(a);
            };
        }
        float centre(float t) { return x + (forme == FLAMME ? w * 1.1F * Mth.sin(t * 2.6F) : 0); }
    }

    Merveille(int rang) { super(rang); }

    Merveille(int arme, int rang) {
        super(rang);
        if (arme == 0) {
            switch (rang) { case 0 -> epeeMortelle(); case 1 -> epeeTerrestre(); case 2 -> epeeCeleste(); case 3 -> epeeDivine(); case 4 -> epeeImmortelle(); default -> epeePrimordiale(); }
        } else {
            switch (rang) { case 0 -> sabreMortel(); case 1 -> sabreTerrestre(); default -> sabreCeleste(); }
        }
        repere = null;
    }

    // ------------------------------------------------------------------ outils

    void dans(Matrix4f m, Runnable r) {
        Matrix4f garde = repere;
        repere = garde == null ? m : new Matrix4f(garde).mul(m);
        r.run();
        repere = garde;
    }

    static Matrix4f en(double x, double y, double z) { return new Matrix4f().translate((float) x, (float) y, (float) z); }

    /** Plaque percée de part en part ; chaque trou a ses parois et, si ourlet > 0, un bord relevé. */
    void ajouree(int m, Vector3f[] a, Vector3f[] b, float ep, float ba, float bb, int volutes, int matOurlet, float ourlet, Trou... trous) {
        int n = a.length - 1;
        float[] s = new float[n + 1], de = new float[n + 1], ce = new float[n + 1];
        Vector3f[] mi = new Vector3f[n + 1], di = new Vector3f[n + 1];
        for (int i = 0; i <= n; i++) {
            mi[i] = new Vector3f(a[i]).add(b[i]).mul(.5F);
            di[i] = new Vector3f(b[i]).sub(a[i]);
            if (di[i].length() > 1e-6F) di[i].normalize(); else di[i].set(1, 0, 0);
            if (i > 0) s[i] = s[i - 1] + mi[i].distance(mi[i - 1]);
        }
        for (int i = 0; i <= n; i++) for (Trou t : trous) {
            float q = (s[i] - t.s) / t.l;
            if (Math.abs(q) < 1) { de[i] = t.demi(q); ce[i] = t.centre(q); }
        }
        for (int i = 0; i <= n; i++) if (de[i] == 0) for (int j = Math.max(0, i - 1); j <= Math.min(n, i + 1); j++) if (de[j] > 0) ce[i] = ce[j];
        matiere = m;
        Vector3f[][] c = new Vector3f[n + 1][6];
        for (int i = 0; i <= n; i++) {
            float w = a[i].distance(b[i]), max = Math.max(ba, bb), e = max > 0 ? ep * Math.min(1, w / (2.2F * max)) : ep, xa = Math.min(ba, .45F * w), xb = Math.min(bb, .45F * w);
            float g = Mth.clamp(ce[i] - de[i], xa - w / 2, w / 2 - xb), d = Mth.clamp(ce[i] + de[i], xa - w / 2, w / 2 - xb);
            c[i][0] = new Vector3f(a[i]).add(0, 0, ba > 0 ? 0 : e);
            c[i][1] = new Vector3f(a[i]).add(di[i].x * xa, di[i].y * xa, e);
            c[i][2] = new Vector3f(mi[i]).add(di[i].x * g, di[i].y * g, e);
            c[i][3] = new Vector3f(mi[i]).add(di[i].x * d, di[i].y * d, e);
            c[i][4] = new Vector3f(b[i]).add(-di[i].x * xb, -di[i].y * xb, e);
            c[i][5] = new Vector3f(b[i]).add(0, 0, bb > 0 ? 0 : e);
        }
        float[] u = {ba > 0 ? -1 : -.71F, -.71F, 0, 0, .71F, bb > 0 ? 1 : .71F};
        for (int i = 0; i < n; i++) {
            motifs = volutes;
            for (int z = -1; z <= 1; z += 2) for (int j = 0; j < 5; j++) {
                if (j == 2 || j == 0 && ba <= 0 || j == 4 && bb <= 0) continue;
                face(PLAQUE, s[n], new Vector3f[] {c[i][j], c[i + 1][j], c[i + 1][j + 1], c[i][j + 1]}, z, new float[] {u[j], s[i], u[j], s[i + 1], u[j + 1], s[i + 1], u[j + 1], s[i]});
            }
            motifs = 0;
            if (ba <= 0) tranche(s[n], c[i][0], c[i + 1][0], s[i]);
            if (bb <= 0) tranche(s[n], c[i][5], c[i + 1][5], s[i]);
            if (de[i] > 0 || de[i + 1] > 0) { tranche(s[n], c[i][2], c[i + 1][2], s[i]); tranche(s[n], c[i][3], c[i + 1][3], s[i]); }
        }
        for (int i = 0; i <= n; i += n) for (int j = 0; j < 5; j++) tranche(s[n], c[i][j], c[i][j + 1], s[i]);
        if (ourlet > 0) for (Trou t : trous) {
            int k = 0;
            while (k < n && s[k] < t.s) k++;
            Vector3f o = mi[k], x = di[k], y = v(-x.y, x.x, 0);
            for (int z = -1; z <= 1; z += 2) {
                int zz = z;
                barre(matOurlet, ligne(36, q -> { float w = q * TAU, h = Mth.cos(w), l = (Mth.sin(w) >= 0 ? 1 : -1) * t.demi(h * .999F) + t.centre(h); return new Vector3f(o).add(new Vector3f(x).mul(l)).add(new Vector3f(y).mul(h * t.l)).add(0, 0, zz * ep); }), plein(37, ourlet), 6);
            }
        }
    }

    /** Point d'une plaque : k le long, u en travers (-1 à 1). */
    static Vector3f sur(Vector3f[] a, Vector3f[] b, float k, float u) {
        float q = Mth.clamp(k, 0, 1) * (a.length - 1);
        int i = Math.min(a.length - 2, (int) q);
        return new Vector3f(a[i]).lerp(a[i + 1], q - i).lerp(new Vector3f(b[i]).lerp(b[i + 1], q - i), (u + 1) / 2);
    }

    /** Point à la distance s le long de l'axe d'une plaque, à x du milieu : le repère des trous. */
    static Vector3f axe(Vector3f[] a, Vector3f[] b, float s, float x) {
        float d = 0;
        for (int i = 1; i < a.length; i++) {
            Vector3f p = new Vector3f(a[i]).add(b[i]).mul(.5F);
            d += p.distance(new Vector3f(a[i - 1]).add(b[i - 1]).mul(.5F));
            if (d >= s) return p.add(vers(a[i], b[i]).mul(x));
        }
        return new Vector3f(a[a.length - 1]);
    }

    /** Filet en relief, sur les deux faces. */
    void filet(int m, float r, float z, Vector3f... p) {
        for (int c = -1; c <= 1; c += 2) {
            Vector3f[] q = new Vector3f[p.length];
            for (int i = 0; i < q.length; i++) q[i] = new Vector3f(p[i].x, p[i].y, c * z);
            barre(m, q, plein(q.length, r), 5);
        }
    }

    /** Filet qui suit une ligne d'égale position en travers. */
    void lisere(int m, float r, float z, Vector3f[] a, Vector3f[] b, float k0, float k1, float u) { filet(m, r, z, ligne(50, k -> sur(a, b, Mth.lerp(k, k0, k1), u))); }

    /** Volutes de nuage en relief. */
    void nuage(int m, float x, float y, float t, float sens, float z, float r) {
        filet(m, r, z, ligne(26, k -> v(x + sens * t * (1 - .85F * k) * Mth.cos(k * 9.5F), y + t * (1 - .85F * k) * Mth.sin(k * 9.5F), 0)));
        filet(m, r, z, ligne(12, k -> v(x + sens * t * (1 - 1.9F * k), y - t * (.55F * Mth.sin(k * Mth.PI) + .9F * k), 0)));
    }

    void rivet(int m, float x, float y, float z, float r) { for (int c = -1; c <= 1; c += 2) bouleM(m, x, y, c * z, r, 1); }

    /** Tore autour de p, d'axe d. */
    void tore(int m, Vector3f p, Vector3f d, float r, float ep) {
        dans(en(p.x, p.y, p.z).rotate(new Quaternionf().rotationTo(v(0, 0, 1), new Vector3f(d).normalize())), () -> { matiere = m; tube(PIECE, cercle(r, 0, 36), plein(37, ep), plein(37, ep), 7); });
    }

    /** Anneau passé dans un trou près du dos : il pend, un peu tourné. */
    void annelet(int m, Vector3f p, float r, float ep, int g) {
        tore(m, new Vector3f(p).add(-r * .75F, -r * .25F, 0), v(.15 * alea(g, -1, 1), 1, .55 + .4 * alea(g + 3, -1, 1)), r, ep);
    }

    /** Fusée tressée : âme, deux cordons croisés, bagues. */
    void fusee(int ame, int cordon, int bague, float bas, float haut, float r, int tours) {
        poignee(ame, bas, haut, r);
        for (int s = -1; s <= 1; s += 2) for (int d = 0; d < 2; d++) {
            int ss = s;
            float dd = d * .35F;
            barre(cordon, ligne(tours * 14, k -> v(r * 1.05 * Mth.cos(ss * k * tours * TAU + dd), Mth.lerp(k, bas + .015F, haut - .015F), r * .92 * Mth.sin(ss * k * tours * TAU + dd))), plein(tours * 14 + 1, r * .16F), 5);
        }
        for (float y : new float[] {bas, haut}) for (int i = -1; i <= 1; i++) anneau(bague, y + i * .013F, r * (i == 0 ? 1.45F : 1.28F), .008F);
    }

    /** Gland : cordon, nœud, perle, franges. */
    void gland(int m, int perle, Vector3f a, float dx, float lg, float t) {
        Vector3f b = v(a.x + dx, a.y - lg * .42, a.z + .02);
        barre(m, ligne(14, k -> new Vector3f(a).lerp(b, k).add(.10F * dx * Mth.sin(k * 6), -.05F * lg * Mth.sin(k * Mth.PI), 0)), plein(15, t * .16F), 5);
        bouleM(perle, b.x, b.y, b.z, t * .62F, 1);
        tore(m, v(b.x, b.y + t * .8, b.z), v(0, 0, 1), t * .42F, t * .14F);
        anneau2(m, v(b.x, b.y - t * .85, b.z), t * .5F, t * .3F);
        for (int i = 0; i < 16; i++) {
            float w = i * 2.4F, r = t * .55F * Mth.sqrt(i / 16F);
            corne(m, t * .17F, 4, v(b.x + r * Mth.cos(w), b.y - lg * (.52 + .10 * alea(i)) - t, b.z + r * Mth.sin(w)), v(b.x + r * 1.1 * Mth.cos(w), b.y - lg * .3 - t, b.z + r * 1.1 * Mth.sin(w)), v(b.x + r * .5 * Mth.cos(w), b.y - t, b.z + r * .5 * Mth.sin(w)), v(b.x, b.y - t * .7, b.z));
        }
    }

    void anneau2(int m, Vector3f p, float r, float h) { dans(en(p.x, p.y, p.z), () -> anneau(m, 0, r, h)); }

    void maillons(int m, Vector3f a, Vector3f b, float creux, float t) {
        int n = Math.max(3, (int) (a.distance(b) / (t * 2.1F)));
        for (int i = 0; i < n; i++) {
            Vector3f p = new Vector3f(a).lerp(b, (i + .5F) / n).add(0, -creux * Mth.sin(Mth.PI * (i + .5F) / n), 0);
            int ii = i;
            dans(en(p.x, p.y, p.z).rotate(new Quaternionf().rotationTo(v(0, 1, 0), new Vector3f(b).sub(a).normalize())).rotateY(ii % 2 * Mth.HALF_PI + .4F).scale(1, 1.5F, 1), () -> { matiere = m; tube(PIECE, cercle(t, 0, 12), plein(13, t * .32F), plein(13, t * .32F), 5); });
        }
    }

    /** Pièce venue de Blender : sa matière, celle de ses creux, celle de ses dents. */
    void sculpture(Sculpture forme, int m, int creux, int dents) {
        Vector3f[] p = new Vector3f[4], n = new Vector3f[4];
        float[] uv = new float[8];
        int[] i = {0};
        forme.triangles((lieu, normale, clarte, arete, genre) -> {
            int k = i[0]++ % 3;
            p[k] = lieu; n[k] = normale; uv[2 * k] = lieu.x * 2; uv[2 * k + 1] = lieu.z + lieu.y * .5F;
            if (k < 2) return;
            p[3] = p[2]; n[3] = n[2]; uv[6] = uv[4]; uv[7] = uv[5];
            matiere = switch (genre) {
                case Sculpture.DARK -> creux;
                case Sculpture.TOOTH, Sculpture.HORN -> dents;
                case Sculpture.EYE -> JOYAU;
                case Sculpture.TONGUE -> ROUGE;
                default -> m;
            };
            quad(PIECE, 1, p, n, uv);
        });
    }

    /** Tête de dragon, gueule ouverte vers +y, front vers -x : ce qui sort de la gueule passe entre les mâchoires. */
    void dragon(int m, int crocs, float t) {
        dans(new Matrix4f().scale(t).mul(new Matrix4f(0, 0, -1, 0, -1, 0, 0, 0, 0, 1, 0, 0, -.18F, 0, 0, 1)), () -> sculpture(Sculpture.DRAGON_SMALL, m, NOIRCI, crocs));
    }

    /** Tête entière au bout d'un corps : regarde +y, le dos vers +x. */
    void teteLibre(int m, int crocs, float t) { dragon(m, crocs, t); }

    /** Corps de dragon : tube écailleux avec crête, tête au bout. */
    void corpsDragon(int m, Vector3f[] c, float r, float queue, boolean tete) {
        int n = c.length - 1;
        motifs = 99;
        matiere = m;
        tube(PIECE, c, larges(n, k -> r * Math.min(1, queue + k * 3) * (1 - .15F * k)), larges(n, k -> r * Math.min(1, queue + k * 3) * (1 - .15F * k)), 12);
        motifs = 0;
        for (int i = 2; i < n - 2; i += 2) {
            Vector3f ax = v(0, c[i].y, 0), d = new Vector3f(c[i]).sub(ax).normalize(), t = new Vector3f(c[i + 1]).sub(c[i - 1]).normalize();
            float q = r * Math.min(1, queue + 3F * i / n);
            corne(m, q * .42F, 4, new Vector3f(c[i]).add(new Vector3f(d).mul(q * .7F)), new Vector3f(c[i]).add(new Vector3f(d).mul(q * 1.6F)).add(new Vector3f(t).mul(-q * .5F)), new Vector3f(c[i]).add(new Vector3f(d).mul(q * 2.1F)).add(new Vector3f(t).mul(-q * 1.6F)));
        }
        if (tete) dans(en(c[n].x, c[n].y, c[n].z).rotate(new Quaternionf().rotationTo(v(0, 1, 0), new Vector3f(c[n]).sub(c[n - 2]).normalize())), () -> teteLibre(m, OS, r * 3.4F));
    }

    /** Soleil : disque et rayons alternés, dans le plan de la lame. */
    void soleil(int m, float x, float y, float z, float r, int n) {
        dans(en(x, y, z), () -> {
            matiere = m;
            tube(PIECE, cercle(r, 0, 48), plein(49, r * .10F), plein(49, r * .10F), 7);
            tube(PIECE, cercle(r * .78F, 0, 48), plein(49, r * .045F), plein(49, r * .045F), 5);
            for (int i = 0; i < n; i++) {
                float w = TAU * i / n;
                float l = r * (i % 2 == 0 ? .62F : .34F);
                dans(new Matrix4f().rotateZ(w).translate(0, r * 1.02F, 0), () -> plaque(m, trait(8, -r * .13, 0, -r * .10, l * .4, 0, l), trait(8, r * .13, 0, r * .10, l * .4, 0, l), r * .06F, r * .04F, r * .04F, 0));
            }
        });
    }

    /** Lotus : couronnes de pétales autour du manche, ouvertes vers le haut. */
    void lotus(int m, float y, float t, int rangs) {
        for (int j = 0; j < rangs; j++) for (int i = 0; i < 8 + 2 * j; i++) {
            int jj = j;
            float w = TAU * (i + .5F * (j % 2)) / (8 + 2 * j);
            dans(en(0, y - .10F * t * j, 0).rotateY(w).translate(0, 0, t * (.26F + .06F * j)).rotateX(.42F + .42F * j), () ->
                plaque(m, ligne(12, k -> v(-t * .22F * Mth.sin(Mth.PI * (.12F + .88F * k)) * (1 - .25F * k), t * (.75F + .10F * jj) * k, .10F * t * k * k)), ligne(12, k -> v(t * .22F * Mth.sin(Mth.PI * (.12F + .88F * k)) * (1 - .25F * k), t * (.75F + .10F * jj) * k, .10F * t * k * k)), t * .035F, t * .06F, t * .06F, 0));
        }
    }

    /** Ruban de soie qui flotte en ondulant. */
    void soie(int m, float large, float ondes, Vector3f... c) {
        double[] q = new double[c.length * 2];
        for (int i = 0; i < c.length; i++) { q[2 * i] = c[i].x; q[2 * i + 1] = c[i].y; }
        Vector3f[] l = souple(60, q);
        float z0 = c[0].z;
        for (int i = 0; i < 60; i++) {
            Vector3f[] p = new Vector3f[4];
            float[] uv = new float[8];
            for (int j = 0; j < 4; j++) {
                float k = (i + (j == 1 || j == 2 ? 1 : 0)) / 60F, e = (j >= 2 ? 1 : -1) * large * (k > .93F ? (1 - k) / .07F * .6F + .4F : 1);
                Vector3f o = l[Math.round(k * 60)], t = new Vector3f(l[Math.min(60, Math.round(k * 60) + 1)]).sub(l[Math.max(0, Math.round(k * 60) - 1)]).normalize();
                float to = ondes * k * 5;
                p[j] = v(o.x - t.y * e * Mth.cos(to), o.y + t.x * e * Mth.cos(to), z0 + .07 * Mth.sin(ondes * k * 6) + e * Mth.sin(to));
                uv[2 * j] = e / large; uv[2 * j + 1] = k;
            }
            Vector3f no = new Vector3f(p[1]).sub(p[0]).cross(new Vector3f(p[3]).sub(p[0])).normalize();
            if (no.z < 0) no.negate();
            matiere = m;
            quad(PIECE, 1, p, new Vector3f[] {no, no, no, no}, uv);
        }
    }

    /** Cristal taillé, plat, à arête centrale. */
    void eclat(int m, double x0, double y0, double x1, double y1, float large, float ep) {
        Vector3f a = v(x0, y0, 0), b = v(x1, y1, 0), n = v(-(y1 - y0), x1 - x0, 0).normalize();
        plaque(m, ligne(10, k -> new Vector3f(a).lerp(b, k).add(new Vector3f(n).mul(large * (k < .3F ? k / .3F : (1 - k) / .7F)))), ligne(10, k -> new Vector3f(a).lerp(b, k).add(new Vector3f(n).mul(-large * (k < .45F ? k / .45F : (1 - k) / .55F)))), ep, large, large, 0);
    }

    /** Petite rune : quelques traits en relief. */
    void rune(int m, float x, float y, float t, int g, float z) {
        filet(m, t * .09F, z, v(x - t * .5, y + t * .5, 0), v(x + t * .5, y + t * .5, 0));
        filet(m, t * .09F, z, v(x, y + t * .8, 0), v(x, y - t * .7, 0));
        if (g % 2 == 0) filet(m, t * .09F, z, v(x - t * .45, y, 0), v(x + t * .45, y - .1 * t, 0));
        if (g % 3 != 0) filet(m, t * .09F, z, v(x, y - t * .1, 0), v(x - t * .5, y - t * .7, 0));
        if (g % 3 != 1) filet(m, t * .09F, z, v(x, y - t * .1, 0), v(x + t * .5, y - t * .7, 0));
    }

    void oeil(int m, float x, float y, float z, float r) {
        rivet(JOYAU, x, y, z, r);
        for (int c = -1; c <= 1; c += 2) for (int s = -1; s <= 1; s += 2) {
            int cc = c, ss = s;
            barre(m, ligne(16, k -> v(x + r * 1.9 * (2 * k - 1), y + ss * r * 1.15 * Mth.sin(Mth.PI * k), cc * (z + r * .55 * Mth.sin(Mth.PI * k)))), larges(16, k -> r * .22F * (.35F + Mth.sin(Mth.PI * k))), 6);
            plaque2(NOIRCI, x, y, cc * (z + r * .93F), r * .13F, r * .62F);
        }
    }
    static final int NOIRCI = 27;

    private void plaque2(int m, float x, float y, float z, float w, float h) {
        dans(en(x, y, z), () -> plaque(m, trait(8, 0, -h, -w, 0, 0, h), trait(8, 0, -h, w, 0, 0, h), .012F, 0, 0, 0));
    }

    // ------------------------------------------------------------------ sabres

    private void sabreMortel() {
        double l = .125;
        float f = 1.02F;
        longueur = f;
        largeur = .125F;
        Vector3f[] dos = trait(240, -l * .62, 0, -l * .72, f * .55, -l * 1.02, f * .66, -l * .50, f * .73, -l * .25, f * .86, l * .55, f), til = souple(240, l * .55, 0, l * .66, f * .30, l * 1.02, f * .58, l * 1.25, f * .80, l * .57, f + .002);
        ebrecher(til, dos, .026F, .016F, .55F);
        ebrecher(til, dos, .014F, .010F, .22F, .37F, .72F, .83F);
        ebrecher(dos, til, .014F, .012F, .20F, .47F);
        Trou[] t = {new Trou(.26F, .021F, .021F, -.045F, ROND), new Trou(.40F, .021F, .021F, -.048F, ROND), new Trou(.54F, .021F, .021F, -.052F, ROND), new Trou(.68F, .024F, .024F, -.060F, ROND)};
        ajouree(FER, dos, til, .026F, 0, .044F, 0, FER, .006F, t);
        for (int i = 0; i < 4; i++) if (i != 2) annelet(FER, axe(dos, til, t[i].s, t[i].x), .052F, .0095F, i);
        { Vector3f p = axe(dos, til, t[2].s, t[2].x); maillons(FER, p, new Vector3f(p).add(-.09F, -.06F, .02F), .02F, .014F); maillons(FER, new Vector3f(p).add(-.09F, -.06F, .02F), new Vector3f(p).add(-.10F, -.20F, .02F), 0, .014F); }                                 // le troisième trou n'a plus qu'un bout de chaîne
        lisere(FER, .005F, .026F, dos, til, .10F, .80F, .28F);
        filet(FER, .004F, .026F, v(-.02, .62, 0), v(.03, .66, 0), v(.02, .70, 0), v(.07, .755, 0));      // fêlure
        filet(FER, .004F, .026F, v(.03, .66, 0), v(.055, .645, 0));
        // talon : chape rivetée
        plaque(FER, trait(20, -.092, -.01, -.096, .15, -.03, .19), trait(20, .085, -.01, .088, .15, .03, .19), .036F, .008F, .008F, 0);
        for (float[] r : new float[][] {{-.058F, .035F}, {.052F, .035F}, {-.058F, .115F}, {.052F, .115F}, {0, .165F}}) rivet(FER, r[0], r[1], .036F, .012F);
        // garde martelée
        plaque(FER, trait(20, -.215, -.050, -.19, -.034, .19, -.034, .215, -.050), trait(20, -.215, .030, -.19, .018, .19, .018, .215, .030), .058F, .012F, .012F, 0);
        for (int s = -1; s <= 1; s += 2) { bloc(FER, s * .205F, -.010F, 0, .030F, .056F, .062F, 1, 0); rivet(FER, s * .13F, -.008F, .058F, .013F); }
        fusee(SANGLE, CORDE, FER, -.33F, -.055F, .031F, 5);
        tore(FER, v(0, -.408, 0), v(0, 0, 1), .056F, .017F);
        tore(FER, v(0, -.475, .01), v(1, 0, .4), .030F, .008F);
        soie(ROUGE, .024F, 1.1F, v(.02, -.46, .01), v(.10, -.52, 0), v(.09, -.64, 0), v(.17, -.76, 0));
        soie(ROUGE, .018F, 1.5F, v(.0, -.46, -.01), v(.03, -.56, 0), v(.0, -.66, 0), v(.05, -.80, 0));
    }

    private void sabreTerrestre() {
        double l = .14;
        float f = 1.10F;
        longueur = f;
        largeur = .14F;
        Vector3f[] dos = souple(300, -l * .55, .06, -l * .66, f * .35, -l * .92, f * .62, -l * .50, f * .85, l * .60, f), til = souple(300, l * .55, .06, l * .66, f * .32, l * 1.0, f * .60, l * 1.22, f * .82, l * .62, f + .002);
        for (int i = 0; i < 7; i++) ebrecher(dos, til, -.026F, .030F, .22F + .095F * i);                  // échine
        Trou[] t = new Trou[6];
        for (int i = 0; i < 5; i++) t[i] = new Trou(.24F + .125F * i, .024F, .024F, -.050F - .004F * i, ROND);
        t[5] = new Trou(.90F, .075F, .026F, .0F, FLAMME);
        ajouree(JADE_VIF, dos, til, .030F, .010F, .046F, 0, BRONZE, .008F, t);
        for (int i = 0; i < 5; i++) annelet(BRONZE, axe(dos, til, t[i].s, t[i].x), .054F, .0105F, i + 5);
        for (int i = 0; i < 4; i++) nuage(BRONZE, .040F + .006F * i, .31F + .135F * i, .036F + .003F * i, i % 2 * 2 - 1, .030F, .0055F);
        lisere(BRONZE, .006F, .029F, dos, til, .10F, .93F, .46F);
        // gueule d'où sort la lame
        dans(en(0, -.02, 0), () -> dragon(BRONZE, OS, .20F));
        fusee(JADE_VIF, BRONZE, BRONZE, -.36F, -.10F, .032F, 3);
        for (int s = -1; s <= 1; s += 2) corne(BRONZE, .030F, 8, v(0, -.365, 0), v(s * .066, -.40, 0), v(s * .072, -.47, 0), v(s * .030, -.505, 0));
        bouleM(JOYAU, 0, -.445F, 0, .027F, 1);
        gland(ROUGE, JADE_VIF, v(.05, -.42, .02), .07F, .34F, .034F);
        tore(JADE_VIF, v(-.09, -.56, .02), v(0, 0, 1), .038F, .014F);
        barre(CORDE, new Vector3f[] {v(-.05, -.42, .02), v(-.09, -.48, .02), v(-.09, -.52, .02)}, plein(3, .006F), 5);
        flammes(FEU, ligne(20, k -> sur(dos, til, .60F + .38F * k, -1)), v(-.9, 1, 0), .11F, .024F, 8);
    }

    private void sabreCeleste() {
        // lame en morceaux : cinq tessons décalés que la foudre tient ensemble
        float[][] q = {{0, .02F, -.075F, .20F, .085F, .10F, .080F, .26F}, {-.012F, .235F, -.092F, .44F, .098F, .29F, .098F, .50F}, {.012F, .475F, -.108F, .66F, .128F, .535F, .142F, .74F}, {-.006F, .70F, -.142F, .84F, .152F, .775F, .162F, .94F}};
        longueur = 1.22F;
        largeur = .15F;
        for (float[] a : q) {
            Vector3f[] g = trait(40, a[2] * .82, a[1], a[2] * 1.05, (a[1] + a[3]) / 2 + .02, a[2], a[3]), d = trait(40, a[4] * .9, a[5], a[6] * 1.04, (a[5] + a[7]) / 2, a[6], a[7]);
            dans(en(a[0], 0, 0).rotateZ(a[0] * 3), () -> { plaque(CRISTAL, g, d, .034F, .034F, .052F, 0); filet(CRISTAL, .005F, .034F, sur(g, d, .1F, .1F), sur(g, d, .45F, -.25F), sur(g, d, .9F, .2F)); filet(CRISTAL, .004F, .034F, sur(g, d, .45F, -.25F), sur(g, d, .6F, .5F)); });
        }
        Vector3f[] g = trait(40, -.150, .88, -.075, 1.02, -.045, 1.10, .155, 1.30), d = trait(40, .165, .98, .185, 1.08, .19, 1.18, .156, 1.302);
        plaque(CRISTAL, g, d, .034F, .034F, .052F, 0);
        for (int i = 0; i < 9; i++) { float y = .16F + .115F * i; eclat(CRISTAL, -.16 - .03 * (i % 3), y, -.23 - .05 * (i % 2) - .012 * i, y + .10 + .02 * (i % 3), .020F + .006F * (i % 3), .014F); }   // éclats en orbite, du côté du dos
        for (int i = 0; i < 5; i++) foudre(v(-.02 + .02 * (i % 2), .05 + .22 * i, .045), v(.06 - .10 * (i % 2), .33 + .22 * i, .045), .06F, i * 7 + 3);
        for (int i = 0; i < 4; i++) foudre(v(.17, .30 + .22 * i, 0), v(.10, .52 + .22 * i, .03), .10F, i * 9 + 41);
        // garde : griffe de cristal, longue d'un côté, courte de l'autre
        plaque(ASTRE, souple(40, .02, -.06, .13, -.08, .24, -.02, .30, .12, .27, .30), souple(40, .02, .05, .12, .03, .185, .06, .225, .15, .27, .30), .040F, .018F, .018F, 0);
        plaque(ASTRE, souple(30, -.02, -.06, -.11, -.09, -.20, -.16, -.24, -.28), souple(30, -.02, .05, -.10, .02, -.155, -.06, -.24, -.28), .040F, .018F, .018F, 0);
        for (int i = 0; i < 4; i++) eclat(CRISTAL, .10 + .05 * i, -.05 + .02 * i * i, .14 + .07 * i, -.17 + .035 * i * i, .024F, .020F);
        for (int i = 0; i < 3; i++) eclat(CRISTAL, -.07 - .05 * i, .00 - .035 * i, -.12 - .07 * i, .12 - .05 * i, .024F, .020F);
        dans(en(0, 0, 0), () -> { for (int s = -1; s <= 1; s += 2) picM(JOYAU, v(0, 0, s * .03), v(0, 0, s), .055F, .055F, 6); tore(ASTRE, v(0, 0, 0), v(0, 0, 1), .068F, .016F); });
        poignee(ASTRE, -.36F, -.06F, .030F);
        for (int j = 0; j < 3; j++) { int jj = j; barre(CRISTAL, ligne(40, k -> v(.036 * Mth.cos(k * 9 + jj * 2.09F), -.35 + .28 * k, .034 * Mth.sin(k * 9 + jj * 2.09F))), plein(41, .008F), 5); }
        for (int i = 0; i < 7; i++) picM(CRISTAL, v(0, -.36, 0), v(.75 * Mth.cos(i * 1.05F) * (i > 0 ? 1 : 0), -1, .75 * Mth.sin(i * 1.05F) * (i > 0 ? 1 : 0)), i == 0 ? .22F : .10F + .03F * (i % 3), i == 0 ? .034F : .022F, 5);
    }

    static final int ECLAIR_FIXE = OS;

    // ------------------------------------------------------------------ épées

    /** Bords d'une lame droite ; p : début de la pointe. */
    private static Vector3f[][] droite(int n, double la, double y0, double lg, double p, double taille) {
        return new Vector3f[][] {trait(n, -la, y0, -la * taille, lg * p, 0, lg), trait(n, la, y0, la * taille, lg * p, 0, lg)};
    }

    private void epeeMortelle() {
        float f = 1.16F;
        longueur = f;
        largeur = .10F;
        Vector3f[][] e = droite(240, .100, .02, f, .84, .94);
        ebrecher(e[1], e[0], .036F, .016F, .70F);
        ebrecher(e[1], e[0], .014F, .010F, .20F, .34F, .51F, .84F);
        ebrecher(e[0], e[1], .018F, .012F, .27F, .60F);
        ebrecher(e[0], e[1], .010F, .008F, .40F, .77F);
        ajouree(FER, e[0], e[1], .027F, .034F, .034F, 0, FER, .005F, new Trou(.30F, .13F, .011F, 0, FENTE), new Trou(.60F, .10F, .011F, 0, FENTE), new Trou(.80F, .020F, .020F, 0, ROND));
        for (int s = -1; s <= 1; s += 2) lisere(FER, .004F, .027F, e[0], e[1], .14F, .74F, s * .36F);
        filet(FER, .004F, .027F, v(.03, .74, 0), v(-.01, .775, 0), v(-.025, .83, 0), v(-.05, .85, 0));
        // langue rivetée
        plaque(FER, trait(20, -.072, 0, -.066, .13, 0, .20), trait(20, .072, 0, .066, .13, 0, .20), .038F, .010F, .010F, 0);
        for (float[] r : new float[][] {{-.036F, .045F}, {.036F, .045F}, {0, .105F}}) rivet(FER, r[0], r[1], .038F, .012F);
        // garde aux bouts en tête de clou
        plaque(FER, trait(24, -.22, -.062, -.12, -.036, .12, -.036, .22, -.062), trait(24, -.22, .040, -.12, .020, .12, .020, .22, .040), .050F, .012F, .012F, 0);
        for (int s = -1; s <= 1; s += 2) { bloc(FER, s * .225F, -.012F, 0, .034F, .078F, .058F, 1, 0); picM(FER, v(s * .255, -.012, 0), v(s, 0, 0), .050F, .030F, 4); rivet(FER, s * .10F, -.008F, .050F, .013F); }
        for (int i = 0; i < 3; i++) barre(CORDE, ligne(20, k -> v(.034 * Mth.cos(k * TAU) * 1.7 - .0, -.01 + .02 * Mth.sin(k * TAU * 2), .064 * Mth.sin(k * TAU))), plein(21, .007F), 5);
        fusee(SANGLE, CORDE, FER, -.34F, -.055F, .031F, 5);
        bloc(FER, 0, -.385F, 0, .052F, .040F, .046F, 1, 0);
        for (int i = 0; i < 4; i++) picM(FER, v(0, -.385, 0), v(Mth.cos(i * Mth.HALF_PI), 0, Mth.sin(i * Mth.HALF_PI)), .075F, .020F, 4);
        rivet(FER, 0, -.385F, .046F, .016F);
        soie(TOILE, .020F, 1.3F, v(.03, -.30, .03), v(.10, -.36, 0), v(.09, -.48, 0), v(.16, -.60, 0));
        maillons(FER, v(-.03, -.42, .02), v(-.07, -.60, .02), 0, .014F);
    }

    private void epeeTerrestre() {
        float f = 1.26F;
        longueur = f;
        largeur = .125F;
        Vector3f[][] e = droite(300, .125, .05, f, .82, .98);
        ajouree(JADE, e[0], e[1], .032F, .040F, .040F, 0, BRONZE, .008F, new Trou(.27F, .050F, .032F, 0, LOSANGE), new Trou(.54F, .050F, .032F, 0, LOSANGE), new Trou(.81F, .050F, .032F, 0, LOSANGE), new Trou(1.02F, .050F, .016F, 0, FENTE));
        for (int s = -1; s <= 1; s += 2) {
            lisere(BRONZE, .0065F, .032F, e[0], e[1], .06F, .86F, s * .52F);
            for (int i = 0; i < 6; i++) nuage(JADE_VIF, s * .034F, .185F + .135F * i, .024F, s * (i % 2 * 2 - 1), .032F, .0055F);
        }
        for (int i = 0; i < 4; i++) plaque(BRONZE, trait(12, -.127, .195 + .27 * i, -.06, .175 + .27 * i, 0, .195 + .27 * i, .06, .175 + .27 * i, .127, .195 + .27 * i), trait(12, -.127, .215 + .27 * i, -.06, .197 + .27 * i, 0, .220 + .27 * i, .06, .197 + .27 * i, .127, .215 + .27 * i), .040F, .006F, .006F, 0);    // brides
        // garde : masque de taotie
        plaque(JADE_VIF, souple(40, -.26, -.10, -.19, -.055, -.09, -.080, 0, -.110, .09, -.080, .19, -.055, .26, -.10), souple(40, -.26, .085, -.17, .055, -.09, .085, 0, .135, .09, .085, .17, .055, .26, .085), .060F, .014F, .014F, 0);
        for (int s = -1; s <= 1; s += 2) {
            corne(BRONZE, .034F, 8, v(s * .20, .0, 0), v(s * .30, .02, 0), v(s * .335, .12, 0), v(s * .27, .19, 0), v(s * .22, .16, 0));
            corne(BRONZE, .026F, 8, v(s * .20, -.03, 0), v(s * .29, -.07, 0), v(s * .30, -.16, 0), v(s * .25, -.19, 0));
            rivet(JOYAU, s * .080F, .020F, .060F, .022F);
            filet(BRONZE, .010F, .060F, v(s * .025, .045, 0), v(s * .080, .062, 0), v(s * .145, .040, 0), v(s * .165, .000, 0));
            nuage(BRONZE, s * .145F, -.020F, .026F, s, .060F, .007F);
            for (int z = -1; z <= 1; z += 2) for (int i = 0; i < 2; i++) corne(OS, .013F, 5, v(s * (.025 + .035 * i), -.035, z * .058), v(s * (.028 + .035 * i), -.065, z * .070), v(s * (.022 + .035 * i), -.105, z * .062));
        }
        filet(BRONZE, .012F, .060F, v(0, .075, 0), v(0, .015, 0), v(-.020, -.015, 0), v(.020, -.015, 0), v(0, .015, 0));
        plaque(BRONZE, trait(20, -.128, .06, -.10, .12, 0, .21), trait(20, .128, .06, .10, .12, 0, .21), .044F, .012F, .012F, 0);
        joyau(0, .125F, .044F, .024F);
        fusee(JADE_VIF, CORDE, BRONZE, -.40F, -.115F, .033F, 4);
        tore(JADE_VIF, v(0, -.485, 0), v(0, 0, 1), .056F, .024F);
        bloc(BRONZE, 0, -.425F, 0, .036F, .020F, .030F, 1, 0);
        gland(ROUGE, JADE_VIF, v(.0, -.53, .01), .10F, .34F, .036F);
        for (int i = 0; i < 2; i++) { int ii = i; dans(en(-.10 - .055 * i, -.40 - .06 * i, .03).rotateZ(-.12F - .1F * i), () -> { plaque(OS, trait(8, -.032, 0, -.032, -.20), trait(8, .032, 0, .032, -.20), .004F, 0, 0, 0); rune(NOIRCI, 0, -.06F, .036F, ii, .005F); rune(NOIRCI, 0, -.14F, .036F, ii + 1, .005F); }); }   // talismans de papier
        barre(CORDE, new Vector3f[] {v(-.03, -.38, .03), v(-.09, -.385, .03), v(-.155, -.455, .03)}, plein(3, .005F), 5);
    }

    private void epeeCeleste() {
        longueur = 1.50F;
        largeur = .16F;
        // gerbe de cristal : un grand prisme brisé en trois, d'autres qui poussent de travers, aucune aile
        double[][] q = {{-.125, .06, -.15, .40, .10, .06, .165, .34, .20}, {-.135, .47, -.120, .82, .150, .41, .125, .74, .05}, {-.105, .90, -.02, 1.24, .115, .82, .105, 1.10, 0}};
        for (double[] a : q) {
            Vector3f[] g = trait(40, a[0], a[1], a[2], a[3]), d = trait(40, a[4], a[5], a[6], a[7]);
            plaque(CRISTAL, g, d, .040F, .060F, .060F, 0);
            filet(CRISTAL, .005F, .040F, sur(g, d, .05F, .2F), sur(g, d, .35F, -.2F), sur(g, d, .7F, .15F), sur(g, d, .97F, -.05F));
            filet(CRISTAL, .004F, .040F, sur(g, d, .35F, -.2F), sur(g, d, .5F, -.42F));
            filet(CRISTAL, .004F, .040F, sur(g, d, .7F, .15F), sur(g, d, .62F, .42F));
        }
        eclat(CRISTAL, .055, 1.10, .035, 1.56, .062F, .030F);                                            // pointe fourchue
        eclat(CRISTAL, -.035, 1.22, -.10, 1.42, .030F, .020F);
        for (int i = 0; i < 6; i++) for (int s = -1; s <= 1; s += 2) if ((i + s) % 3 != 0) { float y = .16F + .16F * i; eclat(CRISTAL, s * .13, y, s * (.24 + .03 * (i % 2)), y + .17 + .03 * (i % 3), .028F, .020F); }   // repousses
        for (int i = 0; i < 9; i++) { int s = i % 2 * 2 - 1; eclat(CRISTAL, s * (.27 + .06 * alea(i)), .42 + .12 * i, s * (.29 + .07 * alea(i)), .52 + .12 * i, .018F, .012F); }
        for (int i = 0; i < 7; i++) foudre(v((i % 2 * 2 - 1) * .10, .08 + .19 * i, .05), v((i % 2 * 2 - 1) * -.13, .30 + .19 * i, .05), .09F, i * 13 + 2);
        // garde : étoile de cristaux, irrégulière, autour d'un noyau à facettes
        for (int i = 0; i < 14; i++) { float w = (i * 25.7F + 8 * alea(i)) * D, h = Mth.sin(w), lg = .17F + .15F * alea(i + 7) * (Math.abs(Mth.cos(w)) > .5F ? 1.4F : .7F); if (h > .75F) continue; picM(i % 3 == 0 ? ASTRE : CRISTAL, v(.05 * Mth.cos(w), .01 + .05 * h, .02 * (i % 3 - 1)), v(Mth.cos(w), h * .8, .25 * (i % 3 - 1)), lg, .030F, 5); }
        for (int s = -1; s <= 1; s += 2) picM(JOYAU, v(0, .01, s * .03), v(0, 0, s), .075F, .070F, 6);
        tore(ASTRE, v(0, .01, 0), v(0, 0, 1), .088F, .018F);
        tore(ASTRE, v(0, .01, 0), v(.5, .2, 1), .125F, .008F);
        poignee(ASTRE, -.40F, -.07F, .031F);
        for (int j = 0; j < 3; j++) { int jj = j; barre(CRISTAL, ligne(44, k -> v(.037 * Mth.cos(k * 10 + jj * 2.09F), -.39 + .31 * k, .035 * Mth.sin(k * 10 + jj * 2.09F))), plein(45, .008F), 5); }
        for (int i = 0; i < 8; i++) picM(CRISTAL, v(0, -.40, 0), v(.8 * Mth.cos(i * .9F) * (i > 0 ? 1 : 0), -1, .8 * Mth.sin(i * .9F) * (i > 0 ? 1 : 0)), i == 0 ? .25F : .10F + .035F * (i % 3), i == 0 ? .036F : .022F, 5);
    }

    private void epeeDivine() {
        float f = 1.74F;
        longueur = f;
        largeur = .16F;
        // grande feuille d'or, une seule arête, et le soleil qui se lève sur la garde
        Vector3f[] g = souple(300, -.105, .10, -.095, .42, -.150, .86, -.140, 1.24, 0, f), d = souple(300, .105, .10, .095, .42, .150, .86, .140, 1.24, 0, f);
        ajouree(DORE, g, d, .034F, .052F, .052F, 0, DORE, .008F, new Trou(.40F, .34F, .022F, 0, FENTE));
        barre(SOLEIL, new Vector3f[] {v(0, .36, 0), v(0, .66, 0)}, plein(2, .010F), 6);                  // braise dans la fente
        for (int s = -1; s <= 1; s += 2) {                                                               // deux ailes d'une seule pièce
            Vector3f[] haut = souple(40, s * .05, .13, s * .20, .13, s * .36, .24, s * .47, .47), dessous = souple(40, s * .05, -.07, s * .24, -.03, s * .41, .13, s * .47, .47);
            plaque(DORE, s > 0 ? dessous : haut, s > 0 ? haut : dessous, .050F, .020F, .020F, 0);
        }
        soleil(DORE, 0, .04F, 0, .17F, 16);
        bouleM(DORE, 0, .04F, 0, .098F, .8F);
        for (int z = -1; z <= 1; z += 2) joyau(0, .04F, z * .062F, .060F);
        fusee(SANGLE, DORE, DORE, -.52F, -.12F, .036F, 6);
        bouleM(DORE, 0, -.56F, 0, .052F, .9F);
        gland(ROUGE, DORE, v(.0, -.60, .0), .04F, .30F, .030F);
    }

    private void epeeImmortelle() {
        float f = 1.96F;
        longueur = f;
        largeur = .09F;
        // jian mince, sept étoiles sur l'arête, qui jaillit d'un croissant de lune
        Vector3f[][] e = droite(360, .070, .10, f, .90, .78);
        plaque(ACIER, e[0], e[1], .026F, .034F, .034F, 0);
        Vector3f[] et = new Vector3f[7];
        for (int i = 0; i < 7; i++) et[i] = v(.020 * (i % 2 * 2 - 1), .34 + .20 * i, 0);
        for (int i = 0; i < 7; i++) rivet(JOYAU, et[i].x, et[i].y, .026F, .019F);
        filet(OS, .004F, .028F, et);
        Vector3f[] dehors = ligne(60, k -> { double w = Math.toRadians(-205 + 230 * k); return v(.33 * Math.cos(w), .22 + .33 * Math.sin(w), 0); });
        Vector3f[] dedans = ligne(60, k -> { double w = Math.toRadians(-205 + 230 * k); return v(.33 * Math.cos(w), .22 + (.33 - .105 * Math.sin(Math.PI * k)) * Math.sin(w) + .02 * Math.sin(Math.PI * k), 0); });
        plaque(OS, dedans, dehors, .034F, .016F, .016F, 0);
        lotus(OS, .02F, .115F, 1);
        bouleM(JOYAU, 0, .06F, 0, .040F, 1);
        fusee(TOILE, OS, OS, -.54F, -.13F, .029F, 8);
        bouleM(JOYAU, 0, -.575F, 0, .036F, 1);
        soie(TOILE, .030F, 1.2F, v(.0, -.60, .0), v(.10, -.72, 0), v(.06, -.90, 0), v(.16, -1.10, 0));
    }

    private void epeePrimordiale() {
        float f = 2.02F;
        longueur = f;
        largeur = .19F;
        // lame noire fendue d'un seul éclair de feu, œil ouvert à la garde, deux cornes
        for (int s = -1; s <= 1; s += 2) {
            Vector3f[] dedans = trait(300, s * .020, .12, s * .012, .34, s * .034 + .020, .52, s * .012 - .024, .74, s * .030 + .022, .98, s * .012 - .018, 1.22, s * .020 + .012, 1.44, s * .004, 1.66);
            Vector3f[] dehors = trait(300, s * .120, .12, s * .135, .46, s * .180, .96, s * .185, 1.30, s * .120, 1.60, s * .006, s > 0 ? f : 1.80);
            plaque(NUIT_FER, s < 0 ? dehors : dedans, s < 0 ? dedans : dehors, .044F, s < 0 ? .050F : .008F, s < 0 ? .008F : .050F, 0);
        }
        barre(JOYAU, new Vector3f[] {v(0, .12, 0), v(0, .34, 0), v(.020, .52, 0), v(-.024, .74, 0), v(.022, .98, 0), v(-.018, 1.22, 0), v(.012, 1.44, 0), v(0, 1.68, 0)}, plein(8, .015F), 6);
        plaque(NUIT_FER, souple(40, -.24, .09, -.15, -.05, 0, -.15, .15, -.05, .24, .09), souple(40, -.24, .11, -.14, .12, 0, .22, .14, .12, .24, .11), .066F, .022F, .022F, 0);
        oeil(DORE, 0, .02F, .058F, .066F);
        for (int s = -1; s <= 1; s += 2) corne(NUIT_FER, .062F, 9, v(s * .14, .03, 0), v(s * .36, -.02, 0), v(s * .52, .16, 0), v(s * .46, .46, 0));
        fusee(SANGLE, DORE, DORE, -.60F, -.16F, .038F, 6);
        for (int i = 0; i < 4; i++) { float c = Mth.cos(i * Mth.HALF_PI), t = Mth.sin(i * Mth.HALF_PI); corne(NUIT_FER, .024F, 6, v(0, -.60, 0), v(.07 * c, -.66, .07 * t), v(.055 * c, -.75, .055 * t), v(.012 * c, -.81, .012 * t)); }
        bouleM(JOYAU, 0, -.70F, 0, .038F, 1);
    }
}
