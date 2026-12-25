package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.Modele.*;

import java.lang.Math;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Formes des 18 pouvoirs des deux rangs au-dessus de divin : la technique (immortel), la démesure (primordial). */
class PouvoirsHauts extends Pouvoirs {
    private static final float D = Mth.DEG_TO_RAD, TAU = Mth.TWO_PI;

    private Matrix4f en(double x, double y, double z) { return Merveille.en(x, y, z); }

    /** Lune pleine face à la caméra, avec son halo. */
    private void lune(float x, float y, float z, float r) {
        f.repere = en(x, y, z).rotateY(lac * D);
        f.matiere = EFFET;
        f.tube(PIECE, cercle(r, 0, 60), plein(61, r * .035F), plein(61, r * .035F), 6);
        f.tube(PIECE, cercle(r * 1.18F, 0, 60), plein(61, r * .012F), plein(61, r * .012F), 5);
        f.plaque(EFFET, ligne(40, k -> v(-r * .94F * Mth.sin(Mth.PI * k), r * .94F * Mth.cos(Mth.PI * k), 0)), ligne(40, k -> v(r * .94F * Mth.sin(Mth.PI * k), r * .94F * Mth.cos(Mth.PI * k), 0)), .01F, 0, 0, 0);
        f.repere = null;
    }

    private void lotus(float x, float y, float z, float t, int rangs) { f.repere = en(x, y, z); f.lotus(EFFET, 0, t, rangs); f.repere = null; }

    /** Croissant de lame posé en l'air : centre, rayon, orientation. */
    private void lame(float x, float y, float z, float r, float lacet, float roulis, float large) {
        f.repere = en(x, y, z).rotateY(lacet * D).rotateZ(roulis * D);
        f.plaque(EFFET, ligne(30, k -> { float a = Mth.lerp(k, -75, 75) * D, q = r - large * Mth.sin(Mth.PI * k); return v(q * Mth.sin(a), q * Mth.cos(a), 0); }), ligne(30, k -> { float a = Mth.lerp(k, -75, 75) * D; return v(r * Mth.sin(a), r * Mth.cos(a), 0); }), .02F, 0, .06F, 0);
        f.repere = null;
    }

    private void debris(float x, float y, float z, float r, float h, int n) { cubes(x, y, z, r, h, .24F, n, 11); }

    /** Main géante, paume vers le bas, doigts vers -z ; t : taille. */
    private void main(int m, Matrix4f b, float t, boolean griffes, float pli) {
        f.repere = new Matrix4f(b).scale(t);
        f.bloc(m, 0, 0, 0, .52F, .16F, .50F, .85F, 0);
        for (int i = 0; i < 5; i++) {
            boolean pouce = i == 4;
            float x = pouce ? .62F : -.39F + .26F * i, l = pouce ? .36F : new float[] {.40F, .48F, .46F, .36F}[i];
            Matrix4f d = new Matrix4f(b).scale(t).translate(x, 0, pouce ? .15F : -.50F).rotateY(pouce ? -.9F : (1.5F - i) * .10F);
            for (int j = 0; j < 3; j++) {
                d.rotateX(-pli);
                f.repere = d;
                f.bloc(m, 0, 0, -l / 2, .115F - .012F * j, .105F - .010F * j, l / 2, .92F, 0);
                d = new Matrix4f(d).translate(0, 0, -l);
                l *= .82F;
            }
            f.repere = d;
            if (griffes) f.corne(m, .10F, 6, v(0, 0, .04), v(0, -.03, -.20), v(0, -.18, -.42));
        }
        f.repere = null;
    }

    @Override void croquis() {
        if (rang < 4) { super.croquis(); return; }
        vue(2, 5, 128, 20, 17);
        switch (arme * 2 + rang - 4) {
            case 0 -> {                                                                              // Pas des Sept Étoiles
                vue(1.4F, 5.2F, 128, 30, 16);
                float[][] p = {{0, 0}, {-2.0F, 1.9F}, {.7F, 3.5F}, {-1.7F, 5.3F}, {1.6F, 6.6F}, {-.4F, 8.6F}, {2.2F, 10.2F}};
                Vector3f[] l = new Vector3f[7];
                for (int i = 0; i < 7; i++) { l[i] = v(p[i][0], .10, p[i][1]); etoile(p[i][0], .35F, p[i][1], .42F); onde(p[i][0], .04F, p[i][1], .55F, .035F); if (i > 0 && i < 6) { if (i % 2 == 1) homme(PASSE, p[i][0], 0, p[i][1], i % 2 == 0 ? 40 : -40, 24, 100, -30, 36, 0); else tenir(0, 4, en(p[i][0], 1.7, p[i][1]).rotateY(lac * D).rotateX(Mth.PI).scale(.85F)); } }
                trait(EFFET, .05F, l);
                homme(GRIS, 2.2F, 0, 10.2F, 30, 26, 95, -40, 40, 85);
                ennemi(-.7F, .2F, 2.8F, 160, -20); ennemi(.3F, .3F, 5.3F, 200, -24); ennemi(1.0F, .2F, 8.2F, 180, -20);
            }
            case 1 -> {                                                                              // Dix Mille Épées au Premier Souffle
                vue(4.6F, 5, 128, 8, 24);
                heros(-10, 178, 60, 12, 85);
                for (int j = 0; j < 4; j++) { int n = 10 + 6 * j; for (int i = 0; i < n; i++) { float w = TAU * i / n + j * .3F, r = 1.8F + 1.55F * j; f.repere = en(r * Mth.cos(w), 9.4 - .35 * j, 7 + r * Mth.sin(w)).rotateY(w).rotateX(Mth.PI); epee(1.15F + .1F * j); } }
                for (int i = 0; i < 26; i++) { float x = alea(i, -4.6F, 4.6F), z = 7 + alea(i + 30, -4.6F, 4.6F), y = i % 3 == 0 ? 1.0F : alea(i + 60, 2, 6.5F); f.repere = en(x, y, z).rotateX(Mth.PI + .08F * alea(i, -1, 1)); epee(1.2F); f.repere = null; if (i % 3 != 0) trait(EFFET, .018F, v(x, y + .9, z), v(x, y + 2.4, z)); else rochers(x, z, .28F, 5, .28F, .6F); }
                f.repere = null; onde(0, .05F, 7, 6.2F, .07F);
                ennemi(-2, 6); ennemi(1.6F, 8.6F); ennemi(2.6F, 5.4F); ennemi(-1, 10);
            }
            case 2 -> {                                                                              // Marée Rendue : la lance tourne, avale les coups, les rend
                vue(1.6F, 3.4F, 118, 14, 14);
                heros(6, 95, 95, 22, 0);
                f.repere = en(0, 1.2, 1.15);
                for (int j = 0; j < 4; j++) { f.matiere = EFFET; float q = .65F + .42F * j; f.tube(PIECE, cercle(q, 0, 60), plein(61, .035F), plein(61, .035F), 5); }
                for (int i = 0; i < 10; i++) { float w = i * 36 * D; int ii = i; f.barre(EFFET, ligne(20, k -> v((.5 + 1.5 * k) * Mth.cos(w + k * 1.1F), (.5 + 1.5 * k) * Mth.sin(w + k * 1.1F), .02 * (ii % 2))), larges(20, k -> .05F * (1 - .8F * k)), 5); }
                f.repere = null;
                for (int i = 0; i < 5; i++) trait2(-1.6F + .8F * i, .6F + .45F * (i * 2 % 5), 2.2F + .35F * (i % 2), 180, 0, 1.0F);
                for (int j = 0; j < 3; j++) { f.repere = en(0, 1.2, 4.0 + 1.5 * j); f.matiere = EFFET; f.tube(PIECE, cercle(1.2F + .45F * j, 0, 50), plein(51, .06F - .012F * j), plein(51, .06F - .012F * j), 5); }
                f.repere = null; fleche(v(0, 1.2, 2.6), v(0, 1.2, 8.6), .10F);
                ennemi(-1.2F, .8F, 8.4F, 180, -50); ennemi(1.2F, 1.1F, 8.9F, 190, -60);
            }
            case 3 -> {                                                                              // Le Dragon Perce le Ciel
                vue(5.2F, 5, 122, 4, 25);
                heros(-14, 170, -20, 30, 70);
                Vector3f[] c = ligne(200, k -> v(1.6 * Mth.sin(k * 9) * (1 - .4 * k), .8 + 10.4 * Mth.sin(k * 2.55F), 1.0 + 9.4 * k * k + 1.2 * k));
                f.corpsDragon(EFFET, c, .34F, .15F, true);
                faille(0, 10.6F, 5.6F, 4.6F, .8F, 74);
                rochers(0, 11.2F, 2.6F, 18, 1.0F, .7F); onde(0, .06F, 11.2F, 3.8F, .06F); debris(0, .8F, 11.2F, 3.0F, 3.2F, 22);
                ennemi(-2.2F, 1.4F, 10.6F, 170, -60); ennemi(2.2F, 1.9F, 11.4F, 200, -70);
            }
            case 4 -> {                                                                              // Pas de la Lune Ivre
                vue(1.3F, 3.2F, 128, 20, 13);
                homme(PASSE, -1.4F, 0, .6F, 50, -18, 120, 30, 40, 0); homme(PASSE, 1.5F, 0, 2.0F, -40, 30, 60, 100, -36, 0);
                homme(GRIS, -.9F, 0, 4.4F, 20, -22, 130, 60, 44, 60);
                for (int i = 0; i < 7; i++) { float w = (i * 51 + 20) * D; lame(1.9F * Mth.cos(w) + .1F, 1.2F + .35F * Mth.sin(i * 2), 3.4F + 1.9F * Mth.sin(w), .85F, -w / D + 90, -60 + 25 * i, .30F); }
                trait(EFFET, .025F, souple3(v(-1.4, .05, .6), v(.2, .05, .9), v(1.5, .05, 2), v(.6, .05, 3.4), v(-.9, .05, 4.4)));
                ennemi(.2F, 0, 2.9F, 180, 14); ennemi(1.5F, .2F, 4.7F, 210, -16);
            }
            case 5 -> {                                                                              // Gueule du Premier Feu
                vue(2.8F, 5, 116, 10, 20);
                heros(24, 95, -30, 40, 80);
                f.repere = en(0, 2.7, 4.6).rotateY(-.25F).rotateX(Mth.HALF_PI).rotateY(Mth.HALF_PI).scale(1);
                f.dragon(PORTEUR, EFFET, 2.5F); f.repere = null; for (int c = -1; c <= 1; c += 2) onde(0, 2.7F + c * .02F, 3.2F, 2.6F, .03F);
                feu(v(-1.6, .1, 8.5), v(1.6, .1, 8.5), 2.2F, .34F, 16); feu(v(-2.2, .1, 10), v(2.2, .1, 10), 2.8F, .36F, 20);
                crevasse(7, 12, .8F); ennemi(-.8F, .8F, 7.8F, 180, -30); ennemi(.9F, 1.5F, 9.0F, 200, -50); ennemi(-1.6F, 1.0F, 10.6F, 170, -40);
            }
            case 6 -> {                                                                              // Montagne sur l'Épaule : le coup reçu devient le poids du coup rendu
                vue(1.9F, 3.4F, 122, 14, 15);
                homme(PASSE, 0, 0, 0, 0, 14, 100, 100, 10, 0);
                homme(GRIS, 0, 1.6F, 2.6F, 0, 30, 172, 160, 34, 30);
                for (int j = 0; j < 2; j++) for (int i = 0; i < 9; i++) { float w = i * 40 * D + j, r = 1.5F + .6F * j; f.repere = en(r * Mth.cos(w), 3.2 + .5 * j + .5 * Mth.sin(w), 2.8 + r * Mth.sin(w)).rotateXYZ(i, i * 1.6F, 0); f.bloc(GRIS, 0, 0, 0, .28F, .22F, .30F, .8F, 0); }
                f.repere = null;
                for (int j = 0; j < 3; j++) onde(0, 3.0F + .5F * j, 2.8F, 1.8F + .2F * j, .03F);
                for (int j = 0; j < 4; j++) onde(0, .05F, 5.6F, .9F + .9F * j, .07F - .012F * j);
                rochers(0, 5.6F, 2.2F, 14, .8F, .8F); fleche(v(0, 3.6, 3.8), v(0, .7, 5.3), .09F);
                homme(ENNEMI, -.9F, -.1F, 5.6F, 180, 55, 20, 20, 14, 0); homme(ENNEMI, 1.1F, -.1F, 6.2F, 190, 60, 20, 20, 14, 0);
            }
            case 7 -> {                                                                              // Bras du Chaos
                vue(3.6F, 5, 116, 9, 23);
                heros(30, 60, 60, 36, 60);
                Vector3f[] b = {v(3.8, -.2, 11), v(3.4, 2.6, 11.4), v(2.4, 5.2, 10.6), v(1.0, 6.6, 8.8)};
                for (int i = 0; i < 9; i++) { float k = i / 8F; Vector3f q = courbe(b, k); f.repere = en(q.x, q.y, q.z).rotateXYZ(.3F * i, .5F * i, .2F * i); f.bloc(PORTEUR, 0, 0, 0, .95F - .035F * i, .80F, .95F - .035F * i, .85F, 0); f.repere = null; onde(q.x, q.y, q.z, 1.25F - .05F * i, .035F); }
                main(PORTEUR, en(.7, 6.8, 8.2).rotateY(.2F).rotateX(-.5F), 1.5F, false, .55F);
                tenir(3, 5, en(.2, 5.6, 6.9).rotateY(1.2F).rotateX(2.5F).rotateY(Mth.HALF_PI).scale(3.6F));
                rochers(3.8F, 11, 2.0F, 14, 1.3F, .6F); crevasse(2.0F, 9.5F, .9F); debris(0, .6F, 6.5F, 3.4F, 3.0F, 26); ennemi(-2, 1.0F, 6.4F, 170, -50); ennemi(1.6F, .8F, 5.4F, 200, -40);
            }
            case 8 -> {                                                                              // Neuf Lunes
                vue(4.2F, 6, 128, 6, 23); archer(48);
                for (int i = 0; i < 9; i++) { float w = Mth.lerp(i / 8F, -70, 70) * D, x = 7.0F * Mth.sin(w), y = 4.0F + 5.4F * Mth.cos(w); lune(x, y, 9, .72F); if (i % 2 == 0) { for (int j = 0; j < 4; j++) trait(EFFET, .035F, v(x + .22 * (j - 1.5), y - .8, 9), v(x * .75 + .22 * (j - 1.5), .1, 8.4)); onde(x * .75F, .05F, 8.4F, .9F, .05F); } }
                fleche(v(0, 1.8, 1.0), v(0, 8.4, 8.6), .05F);
                ennemi(0, 0, 8.4F, 180, 20); ennemi(-3.4F, .1F, 8.4F, 170, 24); ennemi(3.4F, .1F, 8.4F, 190, 24);
            }
            case 9 -> {                                                                              // Flèche Déjà Arrivée : elle sort de partout à la fois
                vue(1.8F, 5, 128, 20, 17); archer(0);
                faille(0, 1.5F, 1.9F, 1.8F, .30F, 0); trait2(0, 1.42F, .9F, 0, 0, 1.0F);
                homme(ENNEMI, 0, .5F, 7.4F, 180, -10, 70, 70, 20, 0);
                for (int i = 0; i < 8; i++) { float w = i * 45 * D, x = 2.9F * Mth.cos(w), z = 7.4F + 2.9F * Mth.sin(w), y = 1.5F + 1.2F * Mth.sin(i * 2.3F); faille(x * 1.15F, y, 7.4F + (z - 7.4F) * 1.15F, 1.5F, .24F, 20 * (i % 3 - 1)); fleche(v(x, y, z), v(x * .24, 1.5 + (y - 1.5) * .2, 7.4 + (z - 7.4) * .24), .045F); }
                etoile(0, 1.6F, 7.0F, .7F); onde(0, .05F, 7.4F, 3.4F, .05F);
            }
            case 10 -> {                                                                             // Mille Paumes du Lotus
                vue(3.0F, 5, 126, 12, 20); heros(12, 100, 70, 30, 0);
                main(EFFET, en(0, 2.6, 5.4).rotateY(Mth.PI).rotateX(Mth.HALF_PI), 2.5F, false, .06F);
                for (int i = 0; i < 8; i++) { float w = i * 45 * D; main(PORTEUR, en(4.4 * Mth.cos(w), 3.6 + 3.0 * Mth.sin(w), 3.6).rotateY(Mth.PI).rotateX(Mth.HALF_PI), .75F, false, .08F); }
                for (int j = 0; j < 3; j++) { f.repere = en(0, 2.9, 7.0 + 1.1 * j); f.matiere = EFFET; f.tube(PIECE, cercle(2.2F + .5F * j, 0, 50), plein(51, .05F), plein(51, .05F), 5); } f.repere = null; vitesse(-1.8F, 1.8F, .6F, 5, 6.2F, 10, 18);
                ennemi(-1.1F, 1.2F, 9.6F, 180, -50); ennemi(1.0F, 1.9F, 10.4F, 200, -60);
            }
            case 11 -> {                                                                             // Main du Premier Dieu
                vue(3.8F, 6, 120, 8, 23); heros(-8, 150, 60, 20, 0);
                faille(0, 8.4F, 9.4F, 6.5F, 1.5F, 80);
                Vector3f[] b = {v(0, 8.4, 9.6), v(0, 7.0, 9.4), v(0, 5.8, 8.8), v(0, 4.9, 8.2)};
                f.barre(PORTEUR, new Vector3f[] {b[0], b[1], b[2], b[3]}, new float[] {1.0F, .92F, .85F, .80F}, 9);
                for (int i = 0; i < 4; i++) { Vector3f q = courbe(b, i / 3F); f.tore(EFFET, q, v(0, 1, .4), 1.05F - .04F * i, .07F); }
                main(PORTEUR, en(0, 4.2, 7.6).rotateX(-.75F), 1.9F, true, .52F);
                homme(ENNEMI, 0, 1.4F, 6.2F, 180, 10, 130, 130, 20, 0); debris(0, .4F, 7, 3.6F, 2.6F, 26); rochers(0, 7, 3.0F, 18, .8F, .7F); ennemi(-2.8F, .3F, 8.4F, 150, 20);
                for (int i = 0; i < 6; i++) trait(EFFET, .025F, v(4 * Mth.cos(i * 1.05F), .1, 7 + 4 * Mth.sin(i * 1.05F)), v(2.2 * Mth.cos(i * 1.05F), 2.6, 7 + 2.2 * Mth.sin(i * 1.05F)));
            }
            case 12 -> {                                                                             // Reflet de Lune : l'ennemi frappe le reflet
                vue(1.2F, 2.4F, 112, 14, 10.5F);
                f.repere = en(0, .03, 1.2); f.matiere = EFFET; f.repere.rotateX(Mth.HALF_PI); f.tube(PIECE, cercle(1.5F, 0, 50), plein(51, .04F), plein(51, .04F), 5); f.tube(PIECE, cercle(.9F, 0, 50), plein(51, .025F), plein(51, .025F), 5); f.repere = null;
                homme(EFFET, 0, 0, 1.2F, 0, 0, 40, 40, 6, 0);
                for (int i = 0; i < 10; i++) { float w = i * 36 * D; f.repere = en(.75 * Mth.cos(w), 1.2 + .8 * Mth.sin(w), 1.3 + .3 * alea(i)).rotateXYZ(i, i, i); f.bloc(EFFET, 0, 0, 0, .14F, .10F, .02F, .6F, 0); } f.repere = null;
                homme(ENNEMI, 0, 0, 2.7F, 180, 28, 95, 60, 30, 0);
                homme(GRIS, 0, 0, 4.2F, 180, 24, 105, -30, 36, 75); lame(0, 1.3F, 3.35F, .8F, 90, 90, .28F);
                trait(EFFET, .03F, ligne(30, k -> v(1.6 * Mth.sin(Mth.PI * k), .3 + .5 * Mth.sin(Mth.PI * k), 1.2 + 3.0 * k))); lune(-2.2F, 3.6F, 3.0F, .7F);
            }
            case 13 -> {                                                                             // Serpent du Néant : il encercle, l'œil se ferme
                vue(2.3F, 5, 128, 24, 20); heros(20, 80, -40, 40, 80);
                Vector3f[] c = ligne(220, k -> { float w = .3F + k * 9.6F, r = 4.8F - 1.9F * k; return v(r * Mth.cos(w), .5 + 3.0 * k * k + .25 * Mth.sin(k * 30), 7 + r * Mth.sin(w)); });
                f.corpsDragon(NOIR, c, .36F, .12F, true); for (int j = 0; j < 2; j++) { float e = j == 0 ? .42F : -.42F; trait(EFFET, .030F, ligne(200, k -> new Vector3f(courbe(c, k)).add(0, e, 0))); }
                f.repere = en(0, 6.2, 7).rotateY(lac * D); f.oeil(EFFET, 0, 0, 0, 1.0F); f.repere.scale(1, 1, 1.25F); f.bouleM(NOIR, 0, 0, .42F, .56F, 1); f.repere.scale(.32F, 1, 1); f.bouleM(EFFET, 0, 0, .55F, .48F, 1); f.repere = null;
                homme(ENNEMI, 0, 0, 7, 180, 20, 20, 20, 4, 0); homme(ENNEMI, -1.3F, 0, 7.8F, 170, 24, 20, 20, 4, 0); homme(ENNEMI, 1.2F, 0, 6.2F, 200, 24, 20, 20, 4, 0); nuage(0, .3F, 7, 3.6F, .4F, .5F, 18);
            }
            case 14 -> {                                                                             // Jardin des Pétales : soigne les siens, endort les autres
                vue(1.7F, 1, 128, 28, 15); heros(-6, 140, 60, 14, 0);
                lotus(0, .05F, 0, 1.9F, 2); for (int j = 0; j < 3; j++) onde(0, .04F, 0, 2.6F + 1.3F * j, .045F);
                homme(PORTEUR, -1.4F, .5F, -1.9F, 40, 0, 40, 40, 6, 0); homme(PORTEUR, 1.4F, .7F, 1.8F, -140, 0, 40, 40, 6, 0);
                for (int i = 0; i < 70; i++) { float w = i * 2.4F, r = 1.2F + 4.2F * Mth.sqrt(i / 70F); f.repere = en(r * Mth.cos(w), .4 + 2.8 * alea(i), r * Mth.sin(w)).rotateXYZ(i, i * 1.3F, i * .7F); f.plaque(EFFET, ligne(6, k -> v(-.09 * Mth.sin(Mth.PI * k), .26 * k, 0)), ligne(6, k -> v(.09 * Mth.sin(Mth.PI * k), .26 * k, 0)), .01F, 0, 0, 0); } f.repere = null;
                homme(ENNEMI, -.8F, 0, 4.3F, 180, 45, 15, 15, 4, 0); homme(ENNEMI, 2.4F, 0, 3.7F, 200, 45, 15, 15, 4, 0); homme(ENNEMI, -3.2F, 0, 2.7F, 150, 45, 15, 15, 4, 0);
            }
            case 15 -> {                                                                             // Souffle qui Défait : le monde repart à l'envers
                vue(4.2F, 0, 128, 18, 25); heros(0, 172, 172, 8, 0); yinyang(7.0F);
                for (int j = 0; j < 2; j++) { int jj = j; f.corpsDragon(j == 0 ? EFFET : NOIR, ligne(200, k -> { float w = jj * Mth.PI + k * 8.5F, r = 6.2F - 3.8F * k; return v(r * Mth.cos(w), .8 + 7.4 * k, r * Mth.sin(w)); }), .36F, .12F, true); if (j == 1) trait(EFFET, .035F, ligne(160, k -> { float w = Mth.PI + k * 8.5F, r = 6.2F - 3.8F * k; return v(r * Mth.cos(w), .8 + 7.4 * k + .42, r * Mth.sin(w)); })); }
                for (int i = 0; i < 40; i++) { float w = i * 2.4F, r = 2 + 4.6F * alea(i); cubes(r * Mth.cos(w), 1 + 6 * alea(i + 7), r * Mth.sin(w), .2F, .3F, .30F, 1, i); }
                for (int i = 0; i < 4; i++) { float w = i * 90 * D + .6F; homme(ENNEMI, 4 * Mth.cos(w), 2.6F + .8F * i, 4 * Mth.sin(w), i * 80, 160, 60, 60, 30, 0); }
            }
            case 16 -> {                                                                             // Fil des Âmes : ce que l'un subit, tous le subissent
                vue(2.6F, 5.4F, 128, 22, 18); heros(20, 92, 50, 34, 80); lame(0, 1.1F, 2.2F, 1.3F, 0, 0, .4F);
                float[][] p = {{0, 3.0F}, {-2.4F, 4.8F}, {2.4F, 5.0F}, {-1.5F, 7.6F}, {1.6F, 7.8F}};
                for (int i = 0; i < 5; i++) { homme(ENNEMI, p[i][0], .05F, p[i][1], 180, -14, 40, 40, 10, 0); entaille(p[i][0], 1.1F, p[i][1], 40, 1.8F); f.bouleM(EFFET, p[i][0], 2.45F, p[i][1], .16F, 1.3F); for (int j = i + 1; j < 5; j++) { Vector3f a = v(p[i][0], 2.45, p[i][1]), b = v(p[j][0], 2.45, p[j][1]); trait(EFFET, .028F, ligne(20, k -> new Vector3f(a).lerp(b, k).add(0, -.30F * Mth.sin(Mth.PI * k), 0))); } }
                onde(0, .05F, 5.6F, 4.2F, .05F); lune(0, 6.0F, 9.5F, 1.3F);
            }
            default -> {                                                                             // Moisson du Dernier Jour : la Faucheuse derrière le porteur
                vue(4.2F, 1.5F, 38, 8, 25); heros(16, 95, 60, 34, 80);
                float z = -2.6F;
                f.repere = en(0, 0, z);
                for (int i = 0; i < 16; i++) { float w = i * 22.5F * D; f.corne(NOIR, .75F, 7, v(.5 * Mth.cos(w), 6.4, .5 * Mth.sin(w)), v(1.5 * Mth.cos(w), 4.6, 1.3 * Mth.sin(w)), v(2.1 * Mth.cos(w), 2.0, 1.8 * Mth.sin(w)), v((2.5 + .5 * alea(i)) * Mth.cos(w), -.1 + .8 * alea(i + 4), 2.2 * Mth.sin(w))); }
                f.bouleM(NOIR, 0, 7.4F, -.25F, 1.05F, 1.1F); f.repere = null;
                crane(0, 7.4F, z + .75F, 1.5F, 0);
                for (int s = -1; s <= 1; s += 2) f.barre(NOIR, new Vector3f[] {v(s * 1.2, 5.9, z), v(s * 2.6, 5.2, z + 1.2), v(s * 1.6, 4.6, z + 3.0)}, new float[] {.55F, .42F, .26F}, 7);
                tenir(8, 5, en(0, 4.6, z + 3.1).rotateZ(-1.15F).rotateX(-.25F).scale(3.6F));
                f.repere = en(0, 1.1, 1.5).rotateX(Mth.HALF_PI);
                f.plaque(EFFET, ligne(60, k -> { float a = Mth.lerp(k, -85, 85) * D, q = 6.4F - 1.5F * Mth.sin(Mth.PI * k); return v(q * Mth.sin(a), q * Mth.cos(a), 0); }), ligne(60, k -> { float a = Mth.lerp(k, -85, 85) * D; return v(6.4 * Mth.sin(a), 6.4 * Mth.cos(a), 0); }), .04F, 0, .15F, 0); f.repere = null;
                for (int i = 0; i < 5; i++) { float w = (-60 + 30 * i) * D; ennemi(7.0F * Mth.sin(w), .3F, 1.5F + 7.0F * Mth.cos(w), 180 + w / D, -24); f.bouleM(EFFET, 6.6F * Mth.sin(w), 2.8F, 1.5F + 6.6F * Mth.cos(w), .22F, 1.4F); }
            }
        }
    }

    @Override void vue(float y, float z, float lacet, float tangage, float d) { super.vue(y, z, lacet, tangage, rang < 4 ? d : switch (arme * 2 + rang - 4) { case 3, 8, 11, 12, 14, 15, 16, 17 -> d; default -> d * .84F; }); }

    /** Épée simplifiée : la roue en compte cent, le vrai modèle serait trop lourd. */
    private void epee(float t) {
        f.plaque(EFFET, Relique.trait(8, -.07 * t, .1 * t, -.06 * t, 1.0 * t, 0, 1.25 * t), Relique.trait(8, .07 * t, .1 * t, .06 * t, 1.0 * t, 0, 1.25 * t), .025F, .03F, .03F, 0);
        f.bloc(EFFET, 0, .08F * t, 0, .17F * t, .03F * t, .04F * t, 1, 0);
        f.bloc(GRIS, 0, -.10F * t, 0, .03F * t, .15F * t, .03F * t, 1, 0);
    }

    private static Vector3f courbe(Vector3f[] p, float k) { float q = Mth.clamp(k, 0, 1) * (p.length - 1); int i = Math.min(p.length - 2, (int) q); return new Vector3f(p[i]).lerp(p[i + 1], q - i); }

    private static Vector3f[] souple3(Vector3f... p) { return ligne(40, k -> courbe(p, k)); }
}
