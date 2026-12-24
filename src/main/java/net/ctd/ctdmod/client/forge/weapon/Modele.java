package net.ctd.ctdmod.client.forge.weapon;

import com.mojang.blaze3d.vertex.*;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import org.joml.*;
import java.lang.Math;

/** Objet sculpté par le code : armes et géants. Une arme monte en +y depuis la main, son plat regarde +z. En blocs. */
class Modele {
    static final int PLAQUE = 13, PIECE = 14;

    /** Sommet : position, normale, u, v. */
    private record Q(float[] s, int genre, float longueur, int matiere, int motifs) { }

    /** Matière des pièces de Relique (genres PLAQUE et PIECE), et nombre de volutes gravées le long. */
    int matiere, motifs;

    private final List<Q> quads = new ArrayList<>();
    final int rang;
    float longueur;
    float largeur;

    Modele(int rang) {
        this.rang = rang;
    }

    /** Déplace ce qu'on ajoute ; nul : rien. */
    Matrix4f repere;

    /** Corps souple : la section tourne sans se tordre. Rend le dos (normale) en chaque point. */
    Vector3f[] serpent(int genre, Vector3f[] c, float[] r, int cotes, float pas, Vector3f dos) {
        int n = c.length;
        Vector3f[] hauts = new Vector3f[n];
        Vector3f h = new Vector3f(dos);
        Vector3f[][] p = new Vector3f[n][cotes + 1], no = new Vector3f[n][cotes + 1];
        float[] s = new float[n];
        for (int i = 0; i < n; i++) {
            if (i > 0) s[i] = s[i - 1] + c[i].distance(c[i - 1]);
            Vector3f t = new Vector3f(c[Math.min(n - 1, i + 1)]).sub(c[Math.max(0, i - 1)]).normalize();
            h.sub(new Vector3f(t).mul(h.dot(t))).normalize();
            Vector3f x = new Vector3f(t).cross(h).normalize();
            hauts[i] = new Vector3f(h);
            for (int j = 0; j <= cotes; j++) {
                float w = Mth.TWO_PI * j / cotes;
                no[i][j] = new Vector3f(x).mul(Mth.cos(w)).add(new Vector3f(h).mul(Mth.sin(w)));
                p[i][j] = new Vector3f(c[i]).add(new Vector3f(no[i][j]).mul(r[i]));
            }
        }
        for (int i = 0; i + 1 < n; i++) for (int j = 0; j < cotes; j++) {
            float u0 = 4F * j / cotes, u1 = 4F * (j + 1) / cotes;
            quad(genre, 2, new Vector3f[] {p[i][j], p[i + 1][j], p[i + 1][j + 1], p[i][j + 1]}, new Vector3f[] {no[i][j], no[i + 1][j], no[i + 1][j + 1], no[i][j + 1]},
                new float[] {u0, s[i] * pas, u0, s[i + 1] * pas, u1, s[i + 1] * pas, u1, s[i] * pas});
        }
        return hauts;
    }

    /** Épaissit l'arme autour de son manche. */
    void grossir(float f) {
        for (Q q : quads) for (int i = 0; i < 32; i += 8) { q.s[i] *= f; q.s[i + 2] *= f; }
        largeur *= f;
    }

    int faces() { return quads.size(); }

    void vider() {
        quads.clear();
    }

    /** Direction de a vers b ; nulle si les deux se touchent, comme à la pointe d'une lame. */
    static Vector3f vers(Vector3f a, Vector3f b) {
        Vector3f d = new Vector3f(b).sub(a);
        return d.lengthSquared() < 1e-12F ? d.zero() : d.normalize();
    }

    static Vector3f v(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    /** Cristal ou pic : prisme à pans, taillé en pointe, de base p dans la direction d. */
    void pic(int genre, Vector3f p, Vector3f d, float lg, float r, int pans, float tour) {
        Vector3f t = new Vector3f(d).normalize(), b = Math.abs(t.y) > .9F ? v(1, 0, 0) : v(0, 1, 0);
        Vector3f x = new Vector3f(t).cross(b).normalize(), y = new Vector3f(x).cross(t).normalize();
        float[] h = {0, .62F, 1}, ra = {.82F, 1, .02F};
        for (int e = 0; e < 2; e++) for (int j = 0; j < pans; j++) {
            Vector3f[] q = new Vector3f[4];
            float[] uv = new float[8];
            for (int k = 0; k < 4; k++) {
                int ee = e + (k == 1 || k == 2 ? 1 : 0);
                float w = tour + Mth.TWO_PI * (j + (k >= 2 ? 1 : 0)) / pans, rr = r * ra[ee] * (1 + .25F * Mth.sin(j * 2.4F + tour * 5));
                q[k] = new Vector3f(p).add(new Vector3f(t).mul(lg * h[ee])).add(new Vector3f(x).mul(rr * Mth.cos(w))).add(new Vector3f(y).mul(rr * Mth.sin(w)));
                uv[2 * k] = k >= 2 ? 1 : -1;
                uv[2 * k + 1] = lg * h[ee];
            }
            Vector3f no = new Vector3f(q[1]).sub(q[0]).cross(new Vector3f(q[3]).sub(q[0])).normalize();
            quad(genre, lg, q, new Vector3f[] {no, no, no, no}, uv);
        }
    }

    static Vector3f[] ligne(int n, java.util.function.Function<Float, Vector3f> f) {
        Vector3f[] p = new Vector3f[n + 1];
        for (int i = 0; i <= n; i++) p[i] = f.apply((float) i / n);
        return p;
    }

    static float[] larges(int n, java.util.function.Function<Float, Float> f) {
        float[] p = new float[n + 1];
        for (int i = 0; i <= n; i++) p[i] = f.apply((float) i / n);
        return p;
    }

    void quad(int genre, float lg, Vector3f[] p, Vector3f[] n, float[] uv) {
        if (repere != null) for (int i = 0; i < 4; i++) {
            p[i] = repere.transformPosition(new Vector3f(p[i]));
            n[i] = repere.transformDirection(new Vector3f(n[i])).normalize();
        }
        float[] s = new float[32];
        for (int i = 0; i < 4; i++) {
            s[8 * i] = p[i].x; s[8 * i + 1] = p[i].y; s[8 * i + 2] = p[i].z;
            s[8 * i + 3] = n[i].x; s[8 * i + 4] = n[i].y; s[8 * i + 5] = n[i].z;
            s[8 * i + 6] = uv[2 * i]; s[8 * i + 7] = uv[2 * i + 1];
        }
        quads.add(new Q(s, genre, lg, matiere, motifs));
    }

    /** Tube de section losange ou ronde le long d'une courbe. */
    void tube(int genre, Vector3f[] c, float[] large, float[] epais, int cotes) {
        int n = c.length;
        float lg = 0;
        float[] s = new float[n];
        for (int i = 1; i < n; i++) s[i] = lg += c[i].distance(c[i - 1]);
        Vector3f[][] p = new Vector3f[n][cotes + 1], no = new Vector3f[n][cotes + 1];
        Vector3f t = v(0, 1, 0);
        for (int i = 0; i < n; i++) {
            Vector3f suite = vers(c[Math.max(0, i - 1)], c[Math.min(n - 1, i + 1)]);
            if (suite.lengthSquared() > 0) t = suite;                                                // demi-tour sur place : garde la direction
            Vector3f b = Math.abs(t.z) > .9F ? new Vector3f(1, 0, 0) : new Vector3f(0, 0, 1);
            Vector3f a = new Vector3f(t).cross(b).normalize();
            b = new Vector3f(a).cross(t).normalize();
            for (int j = 0; j <= cotes; j++) {
                float w = Mth.TWO_PI * j / cotes;
                p[i][j] = new Vector3f(c[i]).add(new Vector3f(a).mul(large[i] * Mth.cos(w))).add(new Vector3f(b).mul(epais[i] * Mth.sin(w)));
                no[i][j] = new Vector3f(a).mul(Mth.cos(w) / Math.max(large[i], 1e-4F)).add(new Vector3f(b).mul(Mth.sin(w) / Math.max(epais[i], 1e-4F))).normalize();
            }
        }
        for (int i = 0; i + 1 < n; i++) {
            for (int j = 0; j < cotes; j++) {
                float u0 = Mth.cos(Mth.TWO_PI * j / cotes), u1 = Mth.cos(Mth.TWO_PI * (j + 1) / cotes);
                quad(genre, Math.max(lg, .02F), new Vector3f[] {p[i][j], p[i + 1][j], p[i + 1][j + 1], p[i][j + 1]},
                    new Vector3f[] {no[i][j], no[i + 1][j], no[i + 1][j + 1], no[i][j + 1]}, new float[] {u0, s[i], u0, s[i + 1], u1, s[i + 1], u1, s[i]});
            }
        }
    }

    void boule(int genre, float x, float y, float z, float r, float etire) {
        int n = 12, m = 18;
        for (int i = 0; i < n; i++) for (int j = 0; j < m; j++) {
            Vector3f[] p = new Vector3f[4], no = new Vector3f[4];
            float[] uv = new float[8];
            for (int c = 0; c < 4; c++) {
                float a = Mth.PI * (i + (c == 1 || c == 2 ? 1 : 0)) / n, b = Mth.TWO_PI * (j + (c >= 2 ? 1 : 0)) / m;
                no[c] = new Vector3f(Mth.sin(a) * Mth.cos(b), Mth.cos(a), Mth.sin(a) * Mth.sin(b));
                p[c] = new Vector3f(x + no[c].x * r, y + no[c].y * r * etire, z + no[c].z * r);
                uv[2 * c] = Mth.cos(b); uv[2 * c + 1] = r * a;
            }
            quad(genre, r * 3, p, no, uv);
        }
    }

    static Vector3f[] cercle(float r, float y, int n) {
        Vector3f[] c = new Vector3f[n + 1];
        for (int i = 0; i <= n; i++) c[i] = new Vector3f(r * Mth.sin(Mth.TWO_PI * i / n), y + r * Mth.cos(Mth.TWO_PI * i / n), 0);
        return c;
    }

    static float[] plein(int n, float v) {
        float[] f = new float[n];
        java.util.Arrays.fill(f, v);
        return f;
    }

    static float alea(int n) { double x = Math.sin(n * 127.1 + 11.7) * 43758.547; return (float) (x - Math.floor(x)); }

    static float alea(int n, float a, float b) { return Mth.lerp(alea(n), a, b); }

    /** Dans un pouvoir, le gris est de la pierre arrachée au sol, pas du fer. */
    void enRoche() { quads.replaceAll(q -> q.matiere == 0 ? new Q(q.s, q.genre, q.longueur, 26, q.motifs) : q); }

    /** Sommets prêts à partir vers la carte graphique, avec la mémoire qui les porte. Se bâtit hors du fil de rendu. */
    record Maille(MeshData sommets, ByteBufferBuilder memoire, float bas, float haut) {
        /** À appeler sur le fil de rendu ; rend la mémoire. */
        void envoyer(VertexBuffer tampon) {
            tampon.bind();
            tampon.upload(sommets);
            VertexBuffer.unbind();
            memoire.close();
        }

        void jeter() {
            sommets.close();
            memoire.close();
        }
    }

    /** Nul s'il n'y a rien à tracer. */
    Maille maille() {
        if (quads.isEmpty()) return null;
        ByteBufferBuilder memoire = new ByteBufferBuilder(quads.size() * 4 * DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL.getVertexSize());
        BufferBuilder b = new BufferBuilder(memoire, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL);
        float bas = Float.MAX_VALUE, haut = -Float.MAX_VALUE;
        for (Q q : quads) for (int i = 0; i < 32; i += 8) {
            bas = Math.min(bas, q.s[i + 1]);
            haut = Math.max(haut, q.s[i + 1]);
            b.addVertex(q.s[i], q.s[i + 1], q.s[i + 2]).setUv(q.s[i + 6], q.s[i + 7]).setColor(q.genre * 16, Mth.clamp((int) (q.longueur * 127.5F), 1, 255), q.matiere * 8, 255 - q.motifs).setNormal(q.s[i + 3], q.s[i + 4], q.s[i + 5]);
        }
        return new Maille(b.buildOrThrow(), memoire, bas, haut);
    }
}
