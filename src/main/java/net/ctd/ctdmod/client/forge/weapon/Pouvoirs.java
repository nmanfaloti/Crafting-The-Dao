package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.Modele.*;

import java.lang.Math;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Formes des pouvoirs des armes mortelles, repère du porteur : +z devant lui, en blocs. */
class Pouvoirs {
    static final int EFFET = 25, GRIS = 26, PASSE = 28;
    private static final float D = Mth.DEG_TO_RAD;
    Relique f;
    WeaponKind arme;

    // ------------------------------------------------------------------ personnages

    void homme(int m, float x, float y, float z, float lacet, float pen, float droit, float gauche, float jambe, float poignet) {
        Matrix4f b = new Matrix4f().translate(x, y, z).rotateY(lacet * D), h = new Matrix4f(b).translate(0, .75F, 0).rotateX(pen * D);
        for (int c = -1; c <= 1; c += 2) {
            f.repere = new Matrix4f(b).translate(c * .125F, .75F, 0).rotateX(c * jambe * D);
            f.bloc(m, 0, -.375F, 0, .12F, .375F, .12F, 1, 0);
        }
        f.repere = h;
        f.bloc(m, 0, .375F, 0, .25F, .375F, .125F, 1, 0);
        f.bloc(m, 0, 1.0F, 0, .25F, .25F, .25F, 1, 0);
        for (int c = 0; c < 2; c++) {
            Matrix4f a = new Matrix4f(h).translate(c == 0 ? -.375F : .375F, .65F, 0).rotateX(-(c == 0 ? droit : gauche) * D);
            f.repere = a;
            f.bloc(m, 0, -.27F, 0, .12F, .375F, .12F, 1, 0);
        }
        f.repere = null;
    }

    void heros(float pen, float droit, float gauche, float jambe, float poignet) { homme(GRIS, 0, 0, 0, 0, pen, droit, gauche, jambe, poignet); }

    // ------------------------------------------------------------------ traits

    void trait(int m, float r, Vector3f... p) { f.barre(m, p, plein(p.length, r), 6); }

    void vitesse(float x0, float x1, float y0, float y1, float z0, float z1, int n) {
        for (int i = 0; i < n; i++) {
            float x = alea(i + 3, x0, x1), y = alea(i + 7, y0, y1), z = alea(i + 11, z0, z1);
            trait(EFFET, .016F, v(x, y, z), v(x, y, Math.min(z1, z + alea(i, .6F, 1.6F))));
        }
    }

    // ------------------------------------------------------------------ les croquis

    void croquis() {
        switch (arme) {
            case SWORD -> {
                heros(28, 92, -40, 42, 88);
                homme(PASSE, 0, 0, -1.6F, 0, 24, 70, -30, -38, 0);
                homme(PASSE, 0, 0, -3.2F, 0, 18, 40, -20, 38, 0);
                vitesse(-.5F, .5F, .4F, 1.9F, -4.8F, .2F, 26);
            }
            case SPEAR -> {
                heros(26, 88, 60, 42, 86);
                for (int i = 0; i < 9; i++) { float w = i * 40 * D, r = .55F; f.repere = new Matrix4f().translate(r * Mth.cos(w) * 1.2F, 1.1F + r * Mth.sin(w), 2.8F + .5F * alea(i)).rotateXYZ(alea(i), w, w); f.bloc(GRIS, 0, 0, 0, .20F, .26F, .05F, .7F, 0); f.repere = null; }
                onde2(0, 1.1F, 2.6F, .8F);
                vitesse(-.5F, .5F, .5F, 1.9F, -3.2F, .5F, 20);
            }
            case GAUNTLETS -> {
                homme(GRIS, 0, .25F, 0, 0, 22, 92, 30, 44, 0);
                homme(PASSE, 0, .12F, -1.3F, 0, 16, 30, 92, -40, 0);
                homme(PASSE, 0, 0, -2.6F, 0, 14, 92, 30, 36, 0);
                for (int i = 0; i < 3; i++) etoile(alea(i, -.1F, .2F), .95F + .38F * i, 1.25F, .30F);
                vitesse(-.5F, .5F, .5F, 1.8F, -3.6F, .3F, 16);
            }
        }
    }

    // ------------------------------------------------------------------ petites formes

    void onde2(float x, float y, float z, float r) { trait(EFFET, .03F, ligne(32, k -> v(x + r * Mth.cos(k * 6.283F), y + r * Mth.sin(k * 6.283F), z))); }

    void etoile(float x, float y, float z, float r) {
        for (int i = 0; i < 8; i++) { float w = i * 45 * D; f.repere = new Matrix4f().translate(x, y, z).rotateY(Mth.PI); f.picM(EFFET, v(0, 0, 0), v(Mth.cos(w), Mth.sin(w), 0), r * (i % 2 == 0 ? 1.2F : .7F), r * .20F, 4); }
        f.repere = null;
    }
}
