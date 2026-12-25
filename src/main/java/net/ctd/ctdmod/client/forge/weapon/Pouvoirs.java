package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.Modele.*;

import java.lang.Math;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Formes des 36 pouvoirs des quatre premiers rangs, repère du porteur : +z devant lui, en blocs. */
class Pouvoirs {
    static final int EFFET = 25, ENNEMI = 26, NOIR = 27, PASSE = 28, FUMEE = 29, FLAMME = 30, PORTEUR = 31, GRIS = Relique.FER;
    private static final float D = Mth.DEG_TO_RAD;
    Merveille f;
    final java.util.List<Object[]> tenues = new java.util.ArrayList<>();
    int arme, rang;
    /** Caméra : point visé, lacet, tangage, distance. */
    float cy, cz, lac, tan, dist;

    // ------------------------------------------------------------------ personnages

    Matrix4f homme(int m, float x, float y, float z, float lacet, float pen, float droit, float gauche, float jambe, float poignet) {
        boolean porteur = m == GRIS;
        if (porteur) m = PORTEUR;
        Matrix4f b = new Matrix4f().translate(x, y, z).rotateY(lacet * D), h = new Matrix4f(b).translate(0, .75F, 0).rotateX(pen * D);
        for (int c = -1; c <= 1; c += 2) {
            f.repere = new Matrix4f(b).translate(c * .125F, .75F, 0).rotateX(c * jambe * D);
            f.bloc(m, 0, -.375F, 0, .12F, .375F, .12F, 1, 0);
        }
        f.repere = h;
        f.bloc(m, 0, .375F, 0, .25F, .375F, .125F, 1, 0);
        f.bloc(m, 0, 1.0F, 0, .25F, .25F, .25F, 1, 0);
        Matrix4f[] mains = new Matrix4f[2];
        for (int c = 0; c < 2; c++) {
            Matrix4f a = new Matrix4f(h).translate(c == 0 ? -.375F : .375F, .65F, 0).rotateX(-(c == 0 ? droit : gauche) * D);
            f.repere = a;
            f.bloc(m, 0, -.27F, 0, .12F, .375F, .12F, 1, 0);
            mains[c] = a.translate(0, -.58F, 0, new Matrix4f());
        }
        f.repere = null;
        if (porteur && arme == 5) for (Matrix4f k : mains) tenir(5, rang, new Matrix4f(k).rotateX(Mth.PI).translate(0, -.02F, 0).scale(1.15F));
        else if (porteur) tenir(arme, rang, new Matrix4f(mains[arme == 4 ? 1 : 0]).rotateX((90 + (arme == 4 ? 0 : poignet)) * D).rotateY(arme == 4 ? 0 : arme == 7 ? -.9F : -Mth.HALF_PI).scale(arme == 6 ? 1.9F : arme == 7 ? 1.5F : 1.35F));
        return mains[0];
    }

    void tenir(int a, int r, Matrix4f m) { tenues.add(new Object[] {a, r, m}); }

    void heros(float pen, float droit, float gauche, float jambe, float poignet) { homme(GRIS, 0, 0, 0, 0, pen, droit, gauche, jambe, poignet); }

    void ennemi(float x, float z) { ennemi(x, 0, z, 180, 0); }

    void ennemi(float x, float y, float z, float lacet, float pen) { homme(ENNEMI, x, y, z, lacet, pen, 80, 80, y > .1F ? 35 : 12, 0); }

    // ------------------------------------------------------------------ traits

    void trait(int m, float r, Vector3f... p) { f.barre(m, p, plein(p.length, r), 6); }

    void onde(float x, float y, float z, float r, float ep) {
        trait(EFFET, ep, ligne(64, k -> v(x + r * Mth.cos(k * Mth.TWO_PI), y, z + r * Mth.sin(k * Mth.TWO_PI))));
    }

    void fleche(Vector3f a, Vector3f b, float r) {
        Vector3f d = new Vector3f(b).sub(a).normalize();
        trait(EFFET, r, a, b);
        f.picM(EFFET, new Vector3f(b).sub(new Vector3f(d).mul(r * 2)), d, r * 9, r * 4, 6);
    }

    void vitesse(float x0, float x1, float y0, float y1, float z0, float z1, int n) {
        for (int i = 0; i < n; i++) {
            float x = alea(i + 3, x0, x1), y = alea(i + 7, y0, y1), z = alea(i + 11, z0, z1);
            trait(EFFET, .016F, v(x, y, z), v(x, y, Math.min(z1, z + alea(i, .6F, 1.6F))));
        }
    }

    void eclair(Vector3f a, Vector3f b, float ample, float r, int g) {
        int n = 9;
        Vector3f[] p = ligne(n, k -> { float e = ample * Mth.sin(Mth.PI * k); int i = Math.round(k * n); return new Vector3f(a).lerp(b, k).add(e * alea(g + i, -1, 1), 0, e * alea(g + i + 30, -1, 1)); });
        f.barre(EFFET, p, larges(n, k -> r * (1 - .5F * k)), 5);
        for (int i = 3; i < 8; i += 3) f.barre(EFFET, new Vector3f[] {p[i], new Vector3f(p[i]).add(alea(g + i + 60, -1, 1) * ample * 1.6F, (b.y - a.y) * .12F, alea(g + i + 70, -1, 1) * ample), new Vector3f(p[i]).add(alea(g + i + 60, -1, 1) * ample * 2.2F, (b.y - a.y) * .25F, 0)}, new float[] {r * .6F, r * .4F, .003F}, 4);
    }

    /** Croissant : arc de rayon r autour de (x, y, z), couché ; penche en degrés. */
    void croissant(float x, float y, float z, float r, float a0, float a1, float large, float penche) {
        f.repere = new Matrix4f().translate(x, y, z).rotateZ(penche * D).rotateX(Mth.HALF_PI);
        f.plaque(EFFET, ligne(40, k -> { float a = Mth.lerp(k, a0, a1) * D, q = r - large * Mth.sin(Mth.PI * k); return v(q * Mth.sin(a), q * Mth.cos(a), 0); }), ligne(40, k -> { float a = Mth.lerp(k, a0, a1) * D; return v(r * Mth.sin(a), r * Mth.cos(a), 0); }), .02F, 0, .06F, 0);
        f.repere = null;
    }

    void rochers(float x, float z, float r, int n, float h, float ouvre) {
        for (int i = 0; i < n; i++) {
            float w = Mth.TWO_PI * i / n + alea(i) * .3F, t = h * alea(i + 5, .6F, 1.2F);
            f.repere = new Matrix4f().translate(x + r * Mth.cos(w), 0, z + r * Mth.sin(w)).rotateY(-w).rotateZ(-ouvre * alea(i + 9, .6F, 1.2F));
            f.bloc(GRIS, 0, t * .35F, 0, h * .28F, t * .55F, h * .42F, .8F, 0);
        }
        f.repere = null;
    }

    void cubes(float x, float y, float z, float r, float h, float taille, int n, int g) {
        for (int i = 0; i < n; i++) {
            float t = taille * alea(g + i, .5F, 1);
            f.repere = new Matrix4f().translate(x + alea(g + i + 20, -r, r), y + alea(g + i + 40, 0, h), z + alea(g + i + 60, -r, r)).rotateXYZ(alea(g + i + 1) * 6, alea(g + i + 2) * 6, 0);
            f.bloc(GRIS, 0, 0, 0, t, t, t, 1, 0);
        }
        f.repere = null;
    }

    void feu(Vector3f a, Vector3f b, float h, float large, int n) {
        for (int z = 0; z < 2; z++) f.flammes(FLAMME, ligne(20, k -> new Vector3f(a).lerp(b, k).add(.12F * (n % 2), 0, .1F)), v(.1 - .2 * z, 1, 0), h * (1 - .25F * z), large, n + z);
    }

    void nuage(float x, float y, float z, float r, float h, float taille, int n) {
        for (int i = 0; i < n; i++) f.bouleM(FUMEE, x + r * Mth.cos(i * 2.4F) * Mth.sqrt((i + .5F) / n), y + h * alea(i + 5, -.5F, .5F), z + r * Mth.sin(i * 2.4F) * Mth.sqrt((i + .5F) / n), taille * alea(i, .6F, 1.1F), .75F);
    }

    void tourbillon(float x, float z, float bas, float haut, float h, int tours, float ep) {
        for (int j = 0; j < 3; j++) {
            int jj = j;
            trait(EFFET, ep, ligne(40 * tours, k -> { float r = Mth.lerp(k * k, bas, haut) * (1 - .10F * jj), a = k * tours * Mth.TWO_PI + jj * 2.1F; return v(x + r * Mth.cos(a), .1F + h * k, z + r * Mth.sin(a)); }));
        }
    }

    void crevasse(float z0, float z1, float large) {
        f.repere = new Matrix4f().translate(0, .015F, 0).rotateX(Mth.HALF_PI);
        f.plaque(NOIR, ligne(24, k -> v(-large * (.7F + .5F * alea((int) (k * 24))) * Math.min(1, 6 * Math.min(k + .05F, 1.02F - k)), Mth.lerp(k, z0, z1), 0)), ligne(24, k -> v(large * (.7F + .5F * alea((int) (k * 24) + 40)) * Math.min(1, 6 * Math.min(k + .05F, 1.02F - k)), Mth.lerp(k, z0, z1), 0)), .012F, 0, 0, 0);
        f.repere = null;
    }

    /** Fente noire bordée de clair, dressée face au porteur. */
    void faille(float x, float y, float z, float h, float large, float penche) {
        for (int b = 0; b < 2; b++) {
            float e = b == 0 ? .10F : 0;
            f.repere = new Matrix4f().translate(x, y, z).rotateY(lac * D - .45F).rotateZ(penche * D);
            f.plaque(b == 0 ? EFFET : NOIR, ligne(24, k -> v(-(large * Mth.sin(Mth.PI * k) * (.5F + .8F * alea((int) (k * 24) + 3)) + e * Math.min(1, 8 * Math.min(k, 1 - k))), h * (k - .5F), 0)),
                ligne(24, k -> v(large * Mth.sin(Mth.PI * k) * (.5F + .8F * alea((int) (k * 24) + 50)) + e * Math.min(1, 8 * Math.min(k, 1 - k)), h * (k - .5F), 0)), b == 0 ? .02F : .05F, 0, 0, 0);
        }
        f.repere = null;
    }

    void chaine(Vector3f a, Vector3f b, float creux) {
        int n = Math.max(4, (int) (a.distance(b) / .22F));
        for (int i = 0; i < n; i++) {
            float k = (i + .5F) / n;
            Vector3f p = new Vector3f(a).lerp(b, k).add(0, creux * Mth.sin(Mth.PI * k), 0);
            f.repere = new Matrix4f().translate(p).rotate(new org.joml.Quaternionf().rotationTo(v(0, 1, 0), new Vector3f(b).sub(a).normalize())).rotateY(i % 2 * Mth.HALF_PI).scale(1, 1.5F, 1);
            f.matiere = EFFET;
            f.tube(PIECE, cercle(.09F, 0, 10), plein(11, .03F), plein(11, .03F), 5);
        }
        f.repere = null;
    }

    void crane(float x, float y, float z, float t, float lacet) {
        f.repere = new Matrix4f().translate(x, y, z).rotateY(lacet).scale(t);
        f.bouleM(EFFET, 0, .1F, 0, .5F, .95F);
        f.bloc(EFFET, 0, -.35F, .12F, .26F, .22F, .28F, .9F, 0);
        for (int c = -1; c <= 1; c += 2) f.bouleM(NOIR, c * .19F, .06F, .40F, .14F, 1.1F);
        f.bouleM(NOIR, 0, -.14F, .44F, .06F, 1.3F);
        f.corne(EFFET, .34F, 8, v(0, .1, -.3), v(.1, .25, -1.0), v(-.1, .2, -1.8));
        f.repere = null;
    }

    void trait2(float x, float y, float z, float lacet, float tangage, float lg) {                    // flèche en vol
        Matrix4f m = new Matrix4f().translate(x, y, z).rotateY(lacet * D).rotateX((90 + tangage) * D);
        f.repere = m;
        f.barre(GRIS, new Vector3f[] {v(0, 0, 0), v(0, lg, 0)}, plein(2, .025F), 5);
        f.picM(GRIS, v(0, lg, 0), v(0, 1, 0), .16F, .06F, 4);
        for (int i = 0; i < 2; i++) f.bloc(GRIS, 0, .1F, 0, i == 0 ? .08F : .012F, .1F, i == 0 ? .012F : .08F, 1, 0);
        f.repere = null;
    }

    void vue(float y, float z, float lacet, float tangage, float d) { cy = y; cz = z; lac = lacet; tan = tangage; dist = d; }

    // ------------------------------------------------------------------ les 36

    void croquis() {
        vue(1.1F, 2, 118, 14, 9);
        switch (arme * 4 + rang) {
            case 0 -> { vue(1, -.6F, 96, 10, 8.5F); heros(28, 92, -40, 42, 88); homme(PASSE, 0, 0, -1.6F, 0, 24, 70, -30, -38, 0); homme(PASSE, 0, 0, -3.2F, 0, 18, 40, -20, 38, 0); ennemi(0, 0, 1.7F, 180, -14); vitesse(-.5F, .5F, .4F, 1.9F, -4.8F, .2F, 26); }
            case 1 -> { vue(1, 4.4F, 128, 24, 14); heros(16, 95, -30, 30, 70); croissant(0, 1.0F, 4.6F, 3.0F, -70, 70, .85F, 0); croissant(0, 1.0F, 3.4F, 2.7F, -52, 52, .30F, 0); ennemi(-1.4F, .9F, 8.4F, 170, -50); ennemi(1.2F, 1.3F, 8.9F, 200, -60); for (int i = 0; i < 40; i++) f.picM(GRIS, v(alea(i, -3, 3), 0, alea(i + 9, 1.5F, 10)), v(alea(i + 3, -.3F, .3F), 1, 0), i % 2 == 0 ? .16F : .34F, .04F, 3); vitesse(-2.4F, 2.4F, .9F, 1.1F, 1, 6, 16); }
            case 2 -> { vue(3, 5.6F, 128, 18, 20); heros(-6, 172, 20, 10, 80); ennemi(0, 8); for (int i = 0; i < 5; i++) { float w = i * 72 * D + .5F, h = i == 4 ? 7.5F : i == 3 ? 4.6F : 2.9F; tenir(0, 2, new Matrix4f().translate(3.0F * Mth.cos(w), h, 8 + 3.0F * Mth.sin(w)).rotateY(lac * D).rotateX(Mth.PI).scale(2.7F)); if (i > 2) for (int j = 0; j < 4; j++) trait(EFFET, .03F, v(3.0 * Mth.cos(w) + .3 * (j - 1.5), h + 1.6, 8 + 3.0 * Mth.sin(w)), v(3.0 * Mth.cos(w) + .3 * (j - 1.5), h + 3.2 + .4 * j, 8 + 3.0 * Mth.sin(w))); else rochers(3.0F * Mth.cos(w), 8 + 3.0F * Mth.sin(w), .5F, 6, .5F, .5F); } onde(0, .04F, 8, 4.4F, .05F); onde(0, .04F, 8, 3.0F, .03F); for (int i = 0; i < 40; i++) f.picM(EFFET, v(alea(i, -3.4F, 3.4F), 0, 8 + alea(i + 9, -3.4F, 3.4F)), v(alea(i + 4, -.4F, .4F), 1, 0), .35F, .06F, 5); }
            case 3 -> { vue(1.7F, 2.4F, 128, 12, 10.5F); heros(12, 60, -30, 30, 85); faille(0, 1.9F, 3.0F, 4.4F, .34F, 24); ennemi(-1.7F, .3F, 4.8F, 160, 24); ennemi(1.6F, .5F, 5.0F, 200, 30); for (int i = 0; i < 12; i++) { float w = i * 30 * D; fleche(v(2.4 * Mth.cos(w), 1.9 + 2.0 * Mth.sin(w), 3.6), v(1.5 * Mth.cos(w), 1.9 + 1.3 * Mth.sin(w), 3.2), .02F); } }
            case 4 -> { vue(1, 1.4F, 100, 10, 8); heros(26, 88, 60, 42, 86); ennemi(0, 0, 3.6F, 180, -16); for (int i = 0; i < 9; i++) { float w = i * 40 * D, r = .55F; f.repere = new Matrix4f().translate(r * Mth.cos(w) * 1.2F, 1.1F + r * Mth.sin(w), 2.8F + .5F * alea(i)).rotateXYZ(alea(i), w, w); f.bloc(GRIS, 0, 0, 0, .20F, .26F, .05F, .7F, 0); f.repere = null; } onde2(0, 1.1F, 2.6F, .8F); vitesse(-.5F, .5F, .5F, 1.9F, -3.2F, .5F, 20); }
            case 5 -> { vue(1.2F, 4.6F, 122, 20, 14.5F); heros(30, 55, 50, 30, 35); for (int i = 0; i < 26; i++) { float z = 1.6F + i * .34F, h = .8F + 1.7F * Mth.sin(Mth.PI * Math.min(1, i / 24F * .75F + .15F)); f.picM(i % 3 == 0 ? EFFET : GRIS, v(alea(i, -.6F, .6F), -.1, z), v(alea(i + 4, -.35F, .35F), 1, .35), h * alea(i + 8, .7F, 1.1F), .24F, 5); } ennemi(.3F, 2.2F, 7.4F, 190, -50); ennemi(-.6F, 2.8F, 9.6F, 170, -70); rochers(0, 5.5F, 0, 1, .01F, 0); }
            case 6 -> { vue(3.4F, 6, 128, 14, 21); heros(18, 130, -20, 34, 80); nuage(0, 9.0F, 9, 5.5F, .8F, 1.7F, 26); tenir(1, 2, new Matrix4f().translate(0, 2.4F, 9).rotateX(2.7F).scale(2.0F)); for (int i = 0; i < 9; i++) { float w = i * 40 * D, r = i == 0 ? 0 : 2.4F + 2.2F * alea(i); eclair(v(r * .7 * Mth.cos(w), 8.6, 9 + r * .7 * Mth.sin(w)), v(r * Mth.cos(w), i == 0 ? 4.4 : 0, 9 + r * Mth.sin(w)), .9F, .07F, i * 20); } onde(0, .04F, 9, 5.2F, .06F); ennemi(2, 7.8F); ennemi(-2.4F, 9.6F); ennemi(1.4F, 11.4F); }
            case 7 -> { vue(3.4F, 6, 122, 16, 20); homme(GRIS, 0, 2.1F, 7, 0, 50, 20, 40, 30, 5); rochers(0, 7, 4.6F, 26, 1.5F, .7F); rochers(0, 7, 3.0F, 18, .7F, .6F); onde(0, .06F, 7, 5.8F, .06F); f.corne(EFFET, .38F, 10, v(0, 4.9, 7), v(-.2, 8, 6), v(-.6, 12, 4.4)); for (int i = 0; i < 6; i++) eclair(v(0, 1.6, 7), v(4.6 * Mth.cos(i * 1.05F), .1, 7 + 4.6 * Mth.sin(i * 1.05F)), .7F, .06F, i * 17); cubes(0, 1.2F, 7, 4.8F, 3.5F, .28F, 26, 4); trait2(0, 4.6F, 1.5F, 0, -5, 1.2F); for (int i = 0; i < 9; i++) f.bloc(EFFET, alea(i, -.2F, .2F), 4.7F + alea(i + 4, -.2F, .2F), 3.0F + i * .12F, .04F, .04F, .04F, 1, 0); }
            case 8 -> { vue(1.1F, 1.4F, 112, 10, 8); heros(22, 60, -30, 36, 70); ennemi(.1F, .25F, 2.9F, 180, -26); feu(v(-.3, .2, 2.9), v(.4, .5, 3.1), 2.0F, .22F, 9); croissantV(1.1F, .6F, 1.55F, -30, 120, .35F); for (int i = 0; i < 4; i++) fleche(v(-.5 + .3 * i, .5 + .3 * i, 3.6), v(-.5 + .3 * i, .5 + .3 * i, 4.7), .03F); }
            case 9 -> { vue(1, 4.4F, 124, 24, 14); heros(34, 40, 20, 34, 75); fosse(1.4F, 10); feu(v(0, 0, 1.8), v(0, 0, 9.6), 1.7F, .24F, 26); ennemi(.2F, .4F, 6.4F, 190, -30); }
            case 10 -> { vue(1.4F, 5, 130, 24, 17); heros(20, 95, -30, 36, 75); for (int i = 0; i < 7; i++) { float z = 2.0F + i * 1.35F, l = .8F + i * .62F; feu(v(-l, 0, z), v(l, 0, z), .9F + i * .42F, .20F + .03F * i, 7 + i * 3); } trait(EFFET, .04F, v(-.7, .03, 1.6), v(-5, .03, 11)); trait(EFFET, .04F, v(.7, .03, 1.6), v(5, .03, 11)); ennemi(-1.5F, 1.1F, 11.4F, 180, -40); ennemi(1.6F, 1.0F, 11.6F, 190, -40); }
            case 11 -> { vue(3.2F, 4, 142, 14, 20); heros(6, 150, -30, 26, 85); feu(v(-8, 0, 6), v(8, 0, 6), 2.8F, .36F, 34); feu(v(-8, 0, 6.5), v(8, 0, 6.5), 2.2F, .32F, 26); croissantV2(6, 0, 7.6F, -68, 68, .7F); for (int i = 0; i < 4; i++) { trait2(-4 + 2.6F * i, 2.2F + .3F * i, 9.6F, 180, 0, 1.1F); for (int j = 0; j < 7; j++) f.bloc(EFFET, -4 + 2.6F * i + alea(j + i, -.2F, .2F), 2.2F + .3F * i + alea(j + i + 8, -.2F, .2F), 7.9F - j * .16F, .05F, .05F, .05F, 1, 0); } ennemi(-2, 11); ennemi(1.6F, 11.6F); }
            case 12 -> { vue(1.1F, 1.2F, 108, 10, 7.6F); heros(30, 62, 60, 30, 60); homme(ENNEMI, 0, 0, 2.4F, 180, 16, 10, 10, 6, 0); for (int i = 0; i < 5; i++) { float w = i * 72 * D; etoile(.55F * Mth.cos(w), 2.35F + .1F * Mth.sin(w * 2), 2.1F + .55F * Mth.sin(w), .15F); } trait(EFFET, .018F, ligne(40, k -> v(.55 * Mth.cos(k * 6.283F), 2.35 + .1 * Mth.sin(k * 12.57F), 2.1 + .55 * Mth.sin(k * 6.283F)))); croissantV(1.3F, .3F, 1.7F, -50, 70, .35F); rochers(0, 1.7F, .6F, 8, .4F, .6F); }
            case 13 -> { vue(1.2F, 5, 128, 26, 15.5F); heros(36, 45, 40, 34, 55); fosse(1.6F, 11); for (int i = 0; i < 4; i++) ennemi(alea(i, -1, 1), 2.0F + .5F * (i % 2), 4 + i * 2.1F, 160 + 20 * i, -40 - 20 * i); for (int i = 0; i < 8; i++) fleche(v(alea(i + 3, -.6F, .6F), .3, 2.6 + i), v(alea(i + 3, -.6F, .6F), 1.5, 2.6 + i), .025F); cubes(0, .6F, 6, 2, 2, .14F, 22, 3); }
            case 14 -> { vue(3.8F, 5, 124, 12, 19); homme(GRIS, 0, 3.4F, 4.0F, 0, 34, 150, 150, 40, 40); f.repere = new Matrix4f().translate(0, 6.6F, 7.6F).rotateXYZ(.4F, .5F, .3F); for (int i = 0; i < 30; i++) { float a = alea(i) * 6.28F, b = alea(i + 9, -1, 1); f.picM(i % 6 == 0 ? EFFET : GRIS, v(0, 0, 0), v(Mth.cos(a) * Mth.sqrt(1 - b * b), b, Mth.sin(a) * Mth.sqrt(1 - b * b)), 2.6F * alea(i + 4, .85F, 1.15F), 1.0F, 5); } f.repere = null; for (int i = 0; i < 12; i++) { float w = i * 30 * D; trait(EFFET, .05F, v(2.2 * Mth.cos(w), 8.6, 7.6 + 2.2 * Mth.sin(w)), v(2.0 * Mth.cos(w), 10.4 + alea(i), 7.6 + 2.0 * Mth.sin(w))); } for (float r : new float[] {2.6F, 4.2F, 6F}) onde(0, .05F, 7.6F, r, .07F); rochers(0, 7.6F, 5.0F, 22, .7F, .6F); ennemi(2, 8.4F); ennemi(-1.6F, 6.6F); ennemi(-1, 9.6F); }
            case 15 -> { vue(1.6F, 0, 128, 26, 15); heros(0, 100, 100, 20, 0); for (float r : new float[] {2.2F, 3.8F, 5.6F}) onde(0, .05F, 0, r, .05F); for (int i = 0; i < 6; i++) { float w = i * 60 * D + .4F, r = 3.4F + (i % 2); f.repere = null; homme(ENNEMI, r * Mth.cos(w), -.35F, r * Mth.sin(w), alea(i) * 360, 78, 30, 30, 50, 0); } for (int i = 0; i < 30; i++) { float w = i * 2.4F, r = 1.2F + 4.2F * alea(i); fleche(v(r * Mth.cos(w), 4.2, r * Mth.sin(w)), v(r * Mth.cos(w), 2.6 + alea(i + 3), r * Mth.sin(w)), .03F); } rochers(0, 0, 5.6F, 24, .55F, -.3F); }
            case 16 -> { vue(1.2F, 3.0F, 104, 10, 11); archer(0); ennemi(0, 0, 3.9F, 180, -8); ennemi(0, 0, 5.8F, 180, -8); trait2(0, 1.42F, 6.4F, 0, 0, 1.1F); trait(EFFET, .035F, v(0, 1.42, .9), v(0, 1.42, 6.4)); onde2(0, 1.42F, 3.9F, .35F); onde2(0, 1.42F, 5.8F, .35F); }
            case 17 -> { vue(2.8F, 4.6F, 124, 14, 17); archer(62); trait(EFFET, .04F, ligne(24, k -> v(0, 1.6 + 6.0 * Mth.sin(k * 1.57F), .6 + 6.4 * k))); etoile(0, 7.7F, 7.2F, .5F); for (int i = 0; i < 10; i++) { float w = i * 36 * D, r = i % 2 == 0 ? 2.6F : 1.4F, x = r * Mth.cos(w), z = 7.6F + r * Mth.sin(w); trait(EFFET, .025F, v(0, 7.6, 7.2), v(x * .7, 4.6, z)); trait2(x * .9F, 3.2F - alea(i), z, 0, 90, 1.2F); ronce(x, z, i); } onde(0, .04F, 7.6F, 3.4F, .04F); ennemi(.6F, 7.2F); ennemi(-1.5F, 8.8F); }
            case 18 -> { vue(3.6F, 6, 126, 12, 21); archer(20); onde(0, .05F, 9, 1.0F, .05F); onde(0, .05F, 9, 4.6F, .06F); f.picM(EFFET, v(0, 0, 9), v(0, 1, 0), 1.0F, .14F, 5); for (int i = 0; i < 9; i++) { float x = alea(i, -4, 4), z = 9 + alea(i + 5, -4, 4), y = .6F + 1.05F * i; f.bouleM(GRIS, x, y, z, .55F, 1); f.corne(EFFET, .50F, 8, v(x, y + .2, z), v(x - .7, y + 1.9, z - .5), v(x - 1.6, y + 4.0, z - 1.1)); if (i < 2) rochers(x, z, .9F, 9, .6F, .7F); } ennemi(1.4F, 8); ennemi(-1.8F, 10); }
            case 19 -> { vue(1.8F, 7.2F, 118, 16, 20); archer(0); for (int i = 0; i < 3; i++) mur(4 + i * 2.8F); trait(EFFET, .10F, v(0, 1.42, .9), v(0, 1.42, 13.6)); trait(NOIR, .035F, v(0, 1.56, 1.2), v(0, 1.56, 12.8)); f.repere = new Matrix4f().translate(0, 1.42F, 12.4F).rotateX(Mth.HALF_PI); f.aile(EFFET, 1, .05F, 0, 0, 7, 150, 80, 1.9F, .15F); f.aile(EFFET, -1, .05F, 0, 0, 7, 150, 80, 1.9F, .15F); f.picM(EFFET, v(0, .6, 0), v(0, 1, 0), 1.2F, .26F, 6); f.repere = null; for (int i = 0; i < 22; i++) { float a = i * 2.4F, b = alea(i, -.9F, 1); f.picM(EFFET, v(0, 1.5, 14.6), v(Mth.cos(a), b, Mth.sin(a)), 1.9F * alea(i + 6, .6F, 1.2F), .16F, 4); } }
            case 20 -> { vue(1.1F, .2F, 98, 8, 7.6F); homme(GRIS, 0, .25F, 0, 0, 22, 92, 30, 44, 0); homme(PASSE, 0, .12F, -1.3F, 0, 16, 30, 92, -40, 0); homme(PASSE, 0, 0, -2.6F, 0, 14, 92, 30, 36, 0); ennemi(0, .1F, 1.75F, 180, -24); for (int i = 0; i < 3; i++) etoile(alea(i, -.1F, .2F), .95F + .38F * i, 1.25F, .30F); vitesse(-.5F, .5F, .5F, 1.8F, -3.6F, .3F, 16); }
            case 21 -> { vue(1.2F, 0, 128, 22, 13.5F); heros(52, 45, -40, 40, 0); rochers(0, .6F, 1.0F, 9, .4F, .6F); rochers(0, .4F, 3.6F, 30, 1.5F, .35F); onde(0, .05F, .4F, 2.3F, .05F); onde(0, .05F, .4F, 4.6F, .05F); for (int i = 0; i < 5; i++) { float w = i * 72 * D + .3F; ennemi(4.2F * Mth.cos(w), 1.9F + .4F * (i % 2), .4F + 4.2F * Mth.sin(w), -w / D + 90, -50); } cubes(0, .8F, .4F, 4, 1.8F, .13F, 26, 7); }
            case 22 -> { vue(2.4F, 0, 128, 14, 16.5F); homme(GRIS, 0, .5F, 0, 0, -8, 140, 140, 14, 0); voute(3.6F, 1.4F); for (int i = 0; i < 5; i++) { float w = i * 72 * D + .5F, x = 5.0F * Mth.cos(w), z = 5.0F * Mth.sin(w); ennemi(x, .3F, z, -w / D + 90, -30); if (i % 2 == 0) eclair(v(x * .9, 7.4, z * .9), v(x, 1.9, z), .8F, .07F, i * 11); } for (int i = 0; i < 6; i++) eclair(v(0, 1.6, 0), v(3.4 * Mth.cos(i * 1.05F + .2F), 1.2 + 1.6 * alea(i), 3.4 * Mth.sin(i * 1.05F + .2F)), .45F, .04F, i * 9 + 70); }
            case 23 -> { vue(1.4F, 3.6F, 124, 12, 13.5F); heros(24, 92, -40, 42, 0); for (int i = 0; i < 16; i++) { float w = i * 22.5F * D; trait(EFFET, .022F, v(0, 1.35, 1.6), v(1.0 * Mth.cos(w), 1.35 + 1.0 * Mth.sin(w), 1.8), v(1.9 * Mth.cos(w + .16F), 1.35 + 1.9 * Mth.sin(w + .16F), 1.7)); } for (float r : new float[] {.6F, 1.25F}) polygone(1.7F, r); for (int i = 0; i < 34; i++) { float z = 2.4F + 6.4F * alea(i), r = z * .30F, w = i * 2.4F; f.repere = new Matrix4f().translate(r * Mth.cos(w), 1.35F + r * .8F * Mth.sin(w), z).rotateXYZ(alea(i) * 6, w, alea(i + 5) * 6); f.plaque(i % 3 == 0 ? NOIR : EFFET, trait3(-.24F, -.16F, 0, .30F), trait3(.22F, -.10F, 0, .30F), .012F, 0, 0, 0); f.repere = null; } for (int i = 0; i < 3; i++) arcCone(3.4F + 1.8F * i); ennemi(-1.4F, .8F, 7.6F, 170, -50); ennemi(1.2F, 1.0F, 8.4F, 200, -60); }
            case 24 -> { vue(1.1F, .2F, 98, 14, 7.6F); homme(GRIS, 0, 0, 1.7F, 180, 16, 95, 20, 24, 80); homme(PASSE, 0, 0, -2.2F, 0, 14, 60, 20, 30, 0); homme(ENNEMI, 0, 0, .55F, 180, 10, 40, 40, 8, 0); trait(EFFET, .03F, ligne(30, k -> v(-1.5 * Mth.sin(Mth.PI * k), .9 + 1.4 * Mth.sin(Mth.PI * k), -1.9 + 3.4 * k))); gouttes(0, 1.1F, .7F, 12); }
            case 25 -> { vue(1.1F, 0, 128, 20, 12); homme(PASSE, 0, 0, 0, 0, 14, 60, 20, 26, 0); nuage(0, .55F, 0, 3.6F, .5F, .75F, 34); onde(0, .04F, 0, 4.4F, .04F); for (int i = 0; i < 4; i++) { float w = i * 90 * D + .6F; homme(ENNEMI, 2.7F * Mth.cos(w), .1F, 2.7F * Mth.sin(w), alea(i) * 360, 10, 150, 150, 14, 0); } for (int i = 0; i < 10; i++) { float a = i * 36 * D; trait(EFFET, .03F, ligne(16, k -> v(3.4 * Mth.cos(a + k), .9 + 1.4 * k + .2 * Mth.sin(k * 9), 3.4 * Mth.sin(a + k)))); } }
            case 26 -> { vue(1.4F, 3.6F, 124, 26, 14.5F); float[][] q = {{0, 0}, {-2.4F, 2.2F}, {1.6F, 3.4F}, {-1.9F, 5.6F}, {2.2F, 6.8F}, {-.4F, 9}}; for (int i = 0; i < 6; i++) { if (i > 0) { ennemi(q[i][0], .1F, q[i][1], 180, -20); fleche(v(q[i - 1][0], .9, q[i - 1][1]), v(Mth.lerp(.85F, q[i - 1][0], q[i][0]), .9, Mth.lerp(.85F, q[i - 1][1], q[i][1])), .045F); etoile(q[i][0], 1.3F, q[i][1] - .5F, .5F); } homme(i == 5 ? GRIS : PASSE, q[i][0] + .75F, 0, q[i][1] - .5F, i % 2 == 0 ? -40 : 40, 20, 95, 20, 34, 80); } }
            case 27 -> { vue(2.6F, 4, 128, 18, 18); heros(10, 95, 20, 24, 80); f.repere = new Matrix4f().translate(0, .02F, 6).rotateX(Mth.HALF_PI); f.plaque(NOIR, ligne(40, k -> v(-5.6 * Mth.sin(Mth.PI * k), 5.6 * Mth.cos(Mth.PI * k), 0)), ligne(40, k -> v(5.6 * Mth.sin(Mth.PI * k), 5.6 * Mth.cos(Mth.PI * k), 0)), .012F, 0, 0, 0); f.repere = null; onde(0, .06F, 6, 5.6F, .07F); for (int i = 0; i < 6; i++) { float w = i * 60 * D; trait(NOIR, .05F, ligne(20, k -> v(5.6 * Mth.cos(w) * Mth.cos(k * 1.57F), 6.6 * Mth.sin(k * 1.57F), 6 + 5.6 * Mth.sin(w) * Mth.cos(k * 1.57F)))); } f.bouleM(NOIR, 0, 7.4F, 6, 1.1F, 1); for (int i = 0; i < 16; i++) { float w = i * 22.5F * D; f.repere = new Matrix4f().translate(0, 7.4F, 6).rotateY(lac * D); f.picM(EFFET, v(1.15 * Mth.cos(w), 1.15 * Mth.sin(w), 0), v(Mth.cos(w), Mth.sin(w), 0), .6F, .12F, 4); f.repere = null; } for (int i = 0; i < 4; i++) { float w = i * 90 * D + .4F, x = 2.6F * Mth.cos(w), z = 6 + 2.6F * Mth.sin(w); homme(ENNEMI, x, .05F, z, alea(i) * 360, 14, 140, 140, 10, 0); for (int j = 0; j < 3; j++) entaille(x, 1.1F, z, 50 * j - 40 + 20 * i, 1.5F); } }
            case 28 -> { vue(1.1F, 1.8F, 108, 12, 8.6F); heros(12, 88, -20, 28, 45); for (int j = 0; j < 5; j++) { int jj = j; trait(EFFET, .035F, ligne(40, k -> v((.25 + .9 * k) * Mth.cos(k * 9 + jj * 1.26F), 1.2 + (.25 + .7 * k) * Mth.sin(k * 9 + jj * 1.26F), 1.2 + 2.6 * k))); } ennemi(0, .5F, 4.6F, 180, -40); trait2(-.9F, 1.7F, 2.6F, 0, -8, 1.0F); trait(EFFET, .02F, v(-.9, 1.7, 2.4), v(-.9, 1.55, 1.1), v(-.75, 1.6, .95), v(-.6, 1.9, 2.2)); }
            case 29 -> { vue(1.6F, 4, 124, 18, 14); heros(16, 95, -20, 30, 45); tourbillon(0, 7, .35F, 1.7F, 4.0F, 6, .05F); for (int i = 0; i < 6; i++) f.bloc(EFFET, 0, .02F, 1.6F + i * .8F, .05F, .015F, .22F, 1, 0); ennemi(1.5F, 1.4F, 6.6F, 90, -50); ennemi(-1.2F, 2.5F, 7.4F, 250, -70); for (int i = 0; i < 40; i++) { float w = i * 2.4F, r = 1.2F + 1.3F * alea(i); f.repere = new Matrix4f().translate(r * Mth.cos(w), .3F + 4 * alea(i + 5), 7 + r * Mth.sin(w)).rotateXYZ(i, i * 2, i * 3); f.bloc(GRIS, 0, 0, 0, .10F, .02F, .10F, 1, 0); f.repere = null; } onde(0, .05F, 7, 2.5F, .03F); }
            case 30 -> { vue(4.4F, 6, 126, 10, 23); heros(-6, 165, 40, 14, 45); tourbillon(0, 9, 1.4F, 5.0F, 10, 9, .10F); for (int i = 0; i < 7; i++) { float w = i * 51 * D, y = 3 + i * .9F, r = 1.8F + y * .28F; ennemi(r * Mth.cos(w), y, 9 + r * Mth.sin(w), i * 60, -60 - i * 15); } for (int i = 0; i < 70; i++) { float w = i * 2.4F, y = 10 * alea(i), r = 1.8F + y * .36F; f.bouleM(EFFET, r * Mth.cos(w), y, 9 + r * Mth.sin(w), .10F, 1.4F); } nuage(0, 10.6F, 9, 5.4F, .7F, 1.5F, 24); onde(0, .05F, 9, 5.2F, .06F); rochers(0, 9, 2.0F, 12, .7F, .6F); }
            case 31 -> { vue(1.8F, 0, 130, 34, 19); heros(0, 100, 100, 10, 0); yinyang(6.0F); for (int i = 0; i < 5; i++) { float w = i * 72 * D + 1, x = 3.8F * Mth.cos(w), z = 3.8F * Mth.sin(w); f.repere = null; homme(ENNEMI, x, 3.6F + .6F * (i % 2), z, i * 70, 170, 60, 60, 30, 0); fleche(v(x, .5, z), v(x, 1.7, z), .05F); } for (int i = 0; i < 4; i++) { float w = i * 90 * D + .3F, x = 7.2F * Mth.cos(w), z = 7.2F * Mth.sin(w); trait2(x * .88F, 1.6F, z * .88F, -w / D + 90, 0, 1.1F); trait(EFFET, .03F, v(x * 1.2, 2.2, z * 1.2), v(x * .84, 1.75, z * .84), v(x * .88, 1.6, z * .88)); } for (int i = 0; i < 24; i++) cubes(4.6F * Mth.cos(i), .6F + 2.4F * alea(i), 4.6F * Mth.sin(i), .2F, .2F, .13F, 1, i); }
            case 32 -> { vue(1.1F, .8F, 128, 24, 8.6F); heros(18, 92, 60, 30, 80); croissant(0, .95F, .2F, 2.4F, -100, 80, .55F, 6); for (int i = 0; i < 3; i++) { float w = (-60 + 55 * i) * D, x = 2.4F * Mth.sin(w), z = .2F + 2.4F * Mth.cos(w); ennemi(x, .1F, z, 180 + w / D, -20); for (int j = 0; j < 6; j++) { float k = (j + 1) / 7F; f.bouleM(EFFET, x * (1 - k), 1.2F + .8F * Mth.sin(Mth.PI * k), z * (1 - k), .10F - .008F * j, 1); } } }
            case 33 -> { vue(1.3F, 4, 124, 18, 13.5F); heros(-10, 70, 60, 26, 60); float[][] q = {{-1.3F, 5}, {1.2F, 6.2F}, {-.3F, 8}}; for (float[] e : q) { homme(ENNEMI, e[0], .1F, e[1], 180, 18, 30, 30, 10, 0); for (int j = 0; j < 4; j++) { float w = j * 90 * D + .5F; chaine(v(e[0] + 1.3 * Mth.cos(w), 0, e[1] + 1.3 * Mth.sin(w)), v(e[0] + .2 * Mth.cos(w), .7 + .35 * (j % 3), e[1] + .2 * Mth.sin(w)), .25F); rochers(e[0] + 1.3F * Mth.cos(w), e[1] + 1.3F * Mth.sin(w), .22F, 5, .22F, .6F); } } for (int i = 0; i < 3; i++) fleche(v(-1 + i, .06, 4.2 - .4 * (i % 2)), v(-.6 + .6 * i, .06, 2.0), .04F); }
            case 34 -> { vue(2.2F, 2, 128, 20, 18); heros(0, 172, 30, 8, 40); onde(0, .05F, 0, 6, .06F); for (int i = 0; i < 14; i++) { float w = i * 25.7F * D, r = i % 2 == 0 ? 5.2F : 3.4F, y = 1.4F + 2.6F * alea(i); crane(r * Mth.cos(w), y, r * Mth.sin(w), .75F + .5F * alea(i + 4), -w); } for (int i = 0; i < 5; i++) { float w = i * 72 * D + .6F, x = 4.4F * Mth.cos(w), z = 4.4F * Mth.sin(w); homme(ENNEMI, x, 0, z, i * 80, 28, 20, 20, 8, 0); trait(EFFET, .025F, ligne(20, k -> v(x * (1 - .1 * k) + .2 * Mth.sin(k * 12), 1.4 + 2.2 * k, z * (1 - .1 * k)))); } for (int j = 0; j < 3; j++) { int jj = j; trait(EFFET, .025F, ligne(50, k -> v((5.6 - .8 * jj) * Mth.cos(k * 4.6F + jj * 2), 1 + 1.4 * jj + .3 * Mth.sin(k * 8), (5.6 - .8 * jj) * Mth.sin(k * 4.6F + jj * 2)))); } }
            default -> { vue(1.6F, 0, 128, 26, 14); heros(14, 92, 60, 30, 80); croissant(0, 1.05F, 0, 4.4F, -170, 170, .9F, 4); f.repere = new Matrix4f().translate(0, 1.0F, 0).rotateZ(4 * D).rotateX(Mth.HALF_PI); f.plaque(NOIR, ligne(60, k -> { float a = Mth.lerp(k, -168, 168) * D, r = 4.4F - .62F * Mth.sin(Mth.PI * k) * (.8F + .4F * alea((int) (k * 60))); return v(r * Mth.sin(a), r * Mth.cos(a), 0); }), ligne(60, k -> { float a = Mth.lerp(k, -168, 168) * D; return v(4.2 * Mth.sin(a), 4.2 * Mth.cos(a), 0); }), .06F, 0, 0, 0); f.repere = null; for (int i = 0; i < 5; i++) { float w = i * 72 * D + .8F, x = 5.0F * Mth.cos(w), z = 5.0F * Mth.sin(w); if (i % 2 == 0) for (int j = 0; j < 26; j++) f.bloc(ENNEMI, x + alea(j + i, -.35F, .35F) + .5F * alea(j) * Mth.cos(w), 1.9F * alea(j + 9) + .3F, z + alea(j + i + 5, -.35F, .35F) + .5F * alea(j) * Mth.sin(w), .09F, .09F, .09F, 1, 0); else ennemi(x, .1F, z, -w / D + 90, -20); } onde(0, .05F, 0, 5.8F, .04F); }
        }
    }

    // ------------------------------------------------------------------ petites formes

    void archer(float vise) {
        homme(GRIS, 0, 0, 0, 0, vise > 40 ? -12 : 0, 84 + vise * .8F, 90 + vise, 22, 0);
    }

    static Vector3f[] trait3(float x0, float y0, float x1, float y1) { return new Vector3f[] {v(x0, y0, 0), v(x1, y1, 0)}; }

    void onde2(float x, float y, float z, float r) { trait(EFFET, .03F, ligne(32, k -> v(x + r * Mth.cos(k * 6.283F), y + r * Mth.sin(k * 6.283F), z))); }

    void polygone(float z, float r) { trait(EFFET, .02F, ligne(16, k -> { float a = k * 6.283F, q = r * (.85F + .3F * alea(Math.round(k * 16) % 16)); return v(q * Mth.cos(a), 1.35F + q * Mth.sin(a), z); })); }

    void arcCone(float z) { trait(EFFET, .04F, ligne(24, k -> { float a = Mth.lerp(k, -.2F, 3.34F), r = z * .36F; return v(r * Mth.cos(a), 1.2F + r * .8F * Mth.sin(a), z + .8F * Mth.sin(a)); })); }

    /** Arc vertical, dans le plan du coup (yz). */
    void croissantV(float y, float z, float r, float a0, float a1, float large) {
        f.repere = new Matrix4f().translate(-.38F, y, z).rotateY(-Mth.HALF_PI);
        f.plaque(EFFET, ligne(40, k -> { float a = Mth.lerp(k, a0, a1) * D, q = r - large * Mth.sin(Mth.PI * k); return v(q * Mth.cos(a), q * Mth.sin(a), 0); }), ligne(40, k -> { float a = Mth.lerp(k, a0, a1) * D; return v(r * Mth.cos(a), r * Mth.sin(a), 0); }), .02F, 0, .05F, 0);
        f.repere = null;
    }

    /** Grand arc dressé dans le ciel, face au porteur. */
    void croissantV2(float z, float y, float r, float a0, float a1, float large) {
        f.repere = new Matrix4f().translate(0, y, z);
        f.plaque(EFFET, ligne(50, k -> { float a = Mth.lerp(k, a0, a1) * D, q = r - large * Mth.sin(Mth.PI * k); return v(1.1 * q * Mth.sin(a), q * Mth.cos(a), 0); }), ligne(50, k -> { float a = Mth.lerp(k, a0, a1) * D; return v(1.1 * r * Mth.sin(a), r * Mth.cos(a), 0); }), .03F, 0, .1F, 0);
        f.repere = null;
    }

    void entaille(float x, float y, float z, float angle, float lg) {
        f.repere = new Matrix4f().translate(x, y, z).rotateY(lac * D).translate(0, 0, .5F).rotateZ(angle * D);
        f.plaque(EFFET, trait3b(lg, -1), trait3b(lg, 1), .01F, 0, 0, 0);
        f.repere = null;
    }

    private static Vector3f[] trait3b(float lg, int s) { return ligne(12, k -> v(s * .05F * Mth.sin(Mth.PI * k), lg * (k - .5F), 0)); }

    void etoile(float x, float y, float z, float r) {
        for (int i = 0; i < 8; i++) { float w = i * 45 * D; f.repere = new Matrix4f().translate(x, y, z).rotateY(lac * D); f.picM(EFFET, v(0, 0, 0), v(Mth.cos(w), Mth.sin(w), 0), r * (i % 2 == 0 ? 1.2F : .7F), r * .20F, 4); }
        f.repere = null;
    }

    void gouttes(float x, float y, float z, int n) { for (int i = 0; i < n; i++) f.bouleM(EFFET, x + alea(i, -.5F, .5F), y - .8F * alea(i + 4), z + alea(i + 8, -.4F, .1F), .05F, 1.5F); }

    void ronce(float x, float z, int g) {
        for (int j = 0; j < 2; j++) { int jj = j; f.barre(GRIS, ligne(18, k -> v(x + (.5 - .3 * k) * Mth.cos(k * 8 + jj * 3.1F + g), 1.3 * k, z + (.5 - .3 * k) * Mth.sin(k * 8 + jj * 3.1F + g))), larges(18, k -> .055F * (1 - .8F * k)), 5); }
        for (int j = 0; j < 7; j++) { float k = j / 7F, w = k * 8 + g; f.picM(GRIS, v(x + (.5 - .3 * k) * Mth.cos(w), 1.3 * k, z + (.5 - .3 * k) * Mth.sin(w)), v(Mth.cos(w), .4, Mth.sin(w)), .16F, .03F, 4); }
    }

    void fosse(float z0, float z1) {
        crevasse(z0, z1, .75F);
        int n = (int) ((z1 - z0) / .75F);
        for (int i = 0; i < n; i++) for (int c = -1; c <= 1; c += 2) {
            f.repere = new Matrix4f().translate(c * 1.15F, .05F, z0 + .5F + i * .75F).rotateY(.2F * alea(i + c + 3, -1, 1)).rotateZ(-c * alea(i + c + 9, .45F, .85F));
            f.bloc(GRIS, 0, .2F, 0, .36F, .40F * alea(i * 2 + c + 1, .8F, 1.4F), .36F, 1, 0);
        }
        f.repere = null;
    }

    void mur(float z) {
        for (int i = -3; i <= 3; i++) for (int j = 0; j < 3; j++) if (Math.abs(i) > 0 || j != 1) f.bloc(GRIS, i * .8F, .4F + j * .8F, z, .385F, .385F, .30F, 1, 0);
        cubes(0, 1.0F, z + .8F, .5F, .8F, .13F, 9, (int) z);
    }

    void voute(float r, float y) {
        for (int i = 0; i < 8; i++) { float w = i * 22.5F * D; trait(EFFET, .025F, ligne(60, k -> v(r * Mth.cos(k * 6.283F) * Mth.cos(w), y + r * Mth.sin(k * 6.283F), r * Mth.cos(k * 6.283F) * Mth.sin(w)))); }
        for (int i = -2; i <= 2; i++) { float h = r * Mth.sin(i * .55F), q = r * Mth.cos(i * .55F); onde(0, y + h, 0, q, .02F); }
    }

    void yinyang(float r) {
        for (int c = 0; c < 2; c++) {
            int cc = c;
            f.repere = new Matrix4f().translate(0, .02F, 0).rotateX(Mth.HALF_PI);
            // moitié du disque, bordée par la ligne en S
            Vector3f[] ligneS = ligne(60, k -> { float a = k * 2; return a < 1 ? v(r / 2 * Mth.sin(a * Mth.PI), r - r / 2 * (1 - Mth.cos(a * Mth.PI)), 0) : v(-r / 2 * Mth.sin((a - 1) * Mth.PI), -r / 2 * (1 - Mth.cos((a - 1) * Mth.PI)), 0); });
            Vector3f[] bord = ligne(60, k -> v((cc == 0 ? 1 : -1) * r * Mth.sin(k * Mth.PI), r * Mth.cos(k * Mth.PI), 0));
            f.plaque(c == 0 ? EFFET : NOIR, ligneS, bord, .010F + .002F * c, 0, 0, 0);
            f.repere = null;
            f.repere = new Matrix4f().translate(0, .05F, 0);
            f.bouleM(c == 0 ? NOIR : EFFET, 0, 0, c == 0 ? r / 2 : -r / 2, r * .11F, .05F);
            f.repere = null;
        }
        onde(0, .05F, 0, r, .08F);
    }

}
