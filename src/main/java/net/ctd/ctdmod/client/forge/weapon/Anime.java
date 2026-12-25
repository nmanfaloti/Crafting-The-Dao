package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.Modele.*;

import java.lang.Math;
import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Les pouvoirs des armes mortelles en mouvement : la forme finale vient de Pouvoirs, tout y arrive par élan, coup, propagation, fin. */
final class Anime extends Pouvoirs {
    private final List<Vector3f> pas = new ArrayList<>();
    private WeaponKind chemin;
    private float t, coup, fin;
    private boolean brut, essai;
    private Vector3f but = new Vector3f();
    /** Penché, bras droit, bras gauche, jambes, poignet ; en degrés. */
    private final float[] pose = {0, 18, 12, 0, 40};

    static float duree(int r) { return 2.9F + .3F * r; }
    static float coup(int r) { return .85F + .10F * r; }

    static float lisse(float k) { k = Mth.clamp(k, 0, 1); return k * k * (3 - 2 * k); }
    static float vif(float k) { k = 1 - Mth.clamp(k, 0, 1); return 1 - k * k * k; }

    // ------------------------------------------------------------------ temps

    /** Moment où le coup atteint ce point. */
    private float quand(float x, float y, float z) {
        if (pas.size() <= 2) return coup + Math.min(.75F, .045F * Mth.sqrt(Mth.square(x - but.x) + Mth.square(z - but.z)) + .02F * y);
        float mieux = 1e9F, d = 0;                                                                   // enchaînement : l'effet naît au passage du porteur
        for (int i = 0; i < pas.size(); i++) {
            float e = Mth.square(pas.get(i).x - x) + Mth.square(pas.get(i).z - z);
            if (e < mieux) { mieux = e; d = i / (pas.size() - 1F) * course(); }
        }
        return coup + d;
    }

    private float course() { return pas.size() < 2 ? 0 : .12F + .13F * (pas.size() - 1); }

    /** Mouvement d'un objet dont le centre est c ; null : pas encore né ou fini. */
    private Matrix4f elan(Vector3f c, boolean terre) {
        float q0 = (t - quand(c.x, c.y, c.z)) / .24F, f = (t - fin - .25F * alea(Math.round(c.x * 9) + 300)) / .55F;
        if (q0 <= 0 || f >= 1) return null;
        float q = vif(q0), s = Math.max(.02F, (q + .18F * Mth.sin(Mth.PI * Math.min(1, q0))) * (1 - lisse(f))), dy = 0;
        if (terre && c.y > .3F) dy = c.y * (q - 1) + .06F * Mth.sin(t * 3 + c.x * 5);
        else if (!terre) s *= 1 + .05F * Math.max(0, t - quand(c.x, c.y, c.z)) + .03F * Mth.sin(t * 9 + c.x * 3 + c.z);
        if (f > 0 && terre) dy -= c.y * f * f;
        return new Matrix4f().translate(c.x, c.y + dy, c.z).scale(Math.max(.02F, s)).translate(-c.x, -c.y, -c.z);
    }

    /** Matière vivante : chaque morceau du croquis passe par elan. */
    private final class Vif extends Relique {
        Vif() { super(0); }

        private void passe(Vector3f c, int m, Runnable r) {
            if (brut) { r.run(); return; }
            if (repere != null) repere.transformPosition(c);
            Matrix4f e = elan(c, m == GRIS), garde = repere;
            if (e == null) return;
            repere = garde == null ? e : e.mul(garde);
            r.run();
            repere = garde;
        }

        @Override void bloc(int m, float x, float y, float z, float hx, float hy, float hz, float ev, int vo) { passe(v(x, y, z), m, () -> super.bloc(m, x, y, z, hx, hy, hz, ev, vo)); }
        @Override void pic(int g, Vector3f p, Vector3f d, float lg, float r, int n, float to) { int m = matiere; passe(new Vector3f(p), m, () -> { matiere = m; super.pic(g, p, d, lg, r, n, to); }); }

        @Override void tube(int g, Vector3f[] c, float[] l, float[] e, int n) {
            int m = matiere, k = c.length - 1;
            if (brut) { super.tube(g, c, l, e, n); return; }
            if (c[0].distance(c[k]) < .05F || m == GRIS) {
                Vector3f mi = new Vector3f();
                for (Vector3f p : c) mi.add(p);
                passe(mi.div(k + 1), m, () -> { matiere = m; super.tube(g, c, l, e, n); });
                return;
            }
            // trait ouvert : il se dessine de son départ vers son bout, puis s'efface dans le même sens
            Vector3f o = new Vector3f(c[0]);
            if (repere != null) repere.transformPosition(o);
            float q = lisse((t - quand(o.x, 0, o.z)) / .28F), f = lisse((t - fin) / .5F);
            if (q <= .02F || f >= .98F || q <= f) return;
            int nb = Math.max(2, Math.round(k * (q - f)));
            Vector3f[] p = new Vector3f[nb + 1];
            float[] pl = new float[nb + 1], pe = new float[nb + 1];
            for (int i = 0; i <= nb; i++) {
                float x = Mth.lerp(i / (float) nb, f, q) * k;
                int a = Math.min(k - 1, (int) x);
                p[i] = new Vector3f(c[a]).lerp(c[a + 1], x - a);
                pl[i] = Mth.lerp(x - a, l[a], l[a + 1]);
                pe[i] = Mth.lerp(x - a, e[a], e[a + 1]);
            }
            super.tube(g, p, pl, pe, n);
        }
    }

    // ------------------------------------------------------------------ personnages

    @Override void homme(int m, float x, float y, float z, float lacet, float pen, float droit, float gauche, float jambe, float poignet) {
        if (essai) {
            if (m == PASSE) pas.add(new Vector3f(x, y, z));
            else but = new Vector3f(x, y, z);
            return;
        }
        if (m == GRIS) { porteur(pen, droit, gauche, jambe, poignet); return; }
        float q = t - quand(x, 0, z);                                                                // image rémanente
        if (q <= .04F || q >= .55F) return;
        boolean g = brut;
        brut = true;
        super.homme(m, x, y, z, lacet, pen, droit, gauche, jambe, poignet);
        brut = g;
    }

    private void porteur(float pen, float droit, float gauche, float jambe, float poignet) {
        float arme1 = lisse(t / (coup - .28F)), va = vif((t - coup + .14F) / .20F), re = lisse((t - fin) / .7F), sens = droit > 110 ? -1 : 1;
        float pp = Mth.lerp(va, Mth.lerp(arme1, 0, -.45F * pen - 6), pen), dr = Mth.lerp(va, Mth.lerp(arme1, 18, droit + sens * 85), droit), ga = Mth.lerp(va, Mth.lerp(arme1, 12, gauche + 25), gauche);
        float ja = Mth.lerp(va, Mth.lerp(arme1, 0, -.5F * jambe), jambe), po = Mth.lerp(Math.max(arme1, va), 40, poignet);
        float souffle = 2.5F * Mth.sin(t * 5), k = pas.size() > 1 ? (t - coup) / course() : 0;
        if (k > 0 && k < 1) {
            ja = 48 * Mth.sin(t * 26);
            if (pas.size() > 2) {
                float q = k * (pas.size() - 1), a = Mth.sin(Mth.PI * (q - Math.min(pas.size() - 2, (int) q)));
                dr = Mth.lerp(a, dr, dr - 80);
                ga = Mth.lerp(a, ga, ga + 50);
            }
        }
        pose[0] = Mth.lerp(re, pp, 0);
        pose[1] = Mth.lerp(re, dr, 18) + souffle;
        pose[2] = Mth.lerp(re, ga, 12) - souffle;
        pose[3] = Mth.lerp(re, ja, 0);
        pose[4] = Mth.lerp(re, po, 40);
    }

    /** Une image prête à tracer. */
    record Image(Maille effet, float[] pose) { }

    /** Bâtit l'image du pouvoir à l'instant temps, en secondes. Hors du fil de rendu. */
    Image image(WeaponKind arme, float temps) {
        this.arme = arme;
        t = temps;
        coup = coup(0);
        fin = duree(0) - .85F;
        if (chemin != arme) {                                                                        // un croquis à blanc donne le trajet du porteur
            chemin = arme;
            pas.clear();
            but = new Vector3f();
            f = new Vif();
            essai = brut = true;
            croquis();
            essai = brut = false;
            Vector3f b = but;
            if (pas.isEmpty() && b.length() > .4F) pas.add(new Vector3f(0, 0, 0));
            pas.sort((p, q) -> Float.compare(q.distance(b), p.distance(b)));
            if (!pas.isEmpty() && pas.get(0).distance(b) > .3F) pas.add(b); else pas.clear();
        }
        f = new Vif();
        croquis();
        return new Image(f.maille(), pose.clone());
    }

    /** Où se tient le porteur au départ, dans le repère du croquis. */
    Vector3f depart() { return pas.isEmpty() ? new Vector3f() : pas.get(0); }
}
