package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.Modele.*;

import java.lang.Math;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Les 54 pouvoirs en mouvement : la forme finale vient de Pouvoirs, tout y arrive par élan, coup, propagation, fin. */
final class Anime extends PouvoirsHauts {
    private static final float D = Mth.DEG_TO_RAD;
    /** Objets qui tombent du ciel, arrivent en ordre dispersé, partent du porteur ; code : arme * 6 + rang. */
    private static final java.util.Set<Integer> CHUTE = java.util.Set.of(2, 5, 9, 20, 25, 26), PLUIE = java.util.Set.of(5, 8, 25, 26, 28), AVANCE = java.util.Set.of(1, 10, 24, 34, 42);
    /** Tourne autour de l'axe (0, z) : z, vitesse. */
    private static final Map<Integer, float[]> TOURNE = Map.of(43, new float[] {7, 5}, 44, new float[] {9, 3.2F}, 46, new float[] {0, .6F}, 47, new float[] {0, .9F}, 50, new float[] {0, 1.3F}, 32, new float[] {0, .5F});
    private final List<Vector3f> pas = new ArrayList<>();
    private int code, chemin = -1;
    private float t, coup, fin, duree, lacetFin;
    private boolean brut, essai, dansCorps;
    private Vector3f but = new Vector3f();

    static float duree(int r) { return 2.9F + .3F * r; }
    static float coup(int r) { return .85F + .10F * r; }

    static float lisse(float k) { k = Mth.clamp(k, 0, 1); return k * k * (3 - 2 * k); }
    static float vif(float k) { k = 1 - Mth.clamp(k, 0, 1); return 1 - k * k * k; }

    // ------------------------------------------------------------------ temps

    /** Moment où le coup atteint ce point. */
    private float quand(float x, float y, float z) {
        float d;
        if (pas.size() > 2) {                                                                        // enchaînement : l'effet naît au passage du porteur
            float mieux = 1e9F; d = 0;
            for (int i = 0; i < pas.size(); i++) { float e = Mth.square(pas.get(i).x - x) + Mth.square(pas.get(i).z - z); if (e < mieux) { mieux = e; d = i / (pas.size() - 1F) * course(); } }
        } else d = Math.min(.75F, .045F * Mth.sqrt(Mth.square(x - but.x) + Mth.square(z - but.z)) + .02F * y);
        if (PLUIE.contains(code)) d += 1.3F * alea(Math.round(x * 3) * 31 + Math.round(z * 3) * 17 + 500);
        return coup + d;
    }

    private float course() { return pas.size() < 2 ? 0 : .12F + .13F * (pas.size() - 1); }

    /** Mouvement d'un objet dont le centre est c ; null : pas encore né ou fini. */
    private Matrix4f elan(Vector3f c, boolean terre) {
        boolean avance = AVANCE.contains(code) && c.z > .8F, chute = CHUTE.contains(code) && c.y > .9F;
        float bas = c.y - (terre ? 0 : 2), q0 = (t - (code == 26 && chute ? coup + .17F * Math.round((bas - .6F) / 1.05F) : quand(c.x, c.y, c.z))) / (avance ? .55F : chute ? .45F : .24F + .05F * rang), f = (t - fin - .25F * alea(Math.round(c.x * 9) + 300)) / .55F;
        if (q0 <= 0 || f >= 1) return null;
        float q = vif(q0), s = Math.max(.02F, (q + .18F * Mth.sin(Mth.PI * Math.min(1, q0))) * (1 - lisse(f))), dx = 0, dy = 0, dz = 0;
        if (chute) { float g = Math.min(1, q0); dy = 13 * (1 - g * g) - g * g * (code == 20 ? 5 : code == 26 ? bas - .3F : 0); s = 1 - lisse(f); }
        else if (avance) dz = -(c.z - .8F) * (1 - Math.min(1, q0));
        else if (terre && c.y > .3F) dy = c.y * (q - 1) + .06F * Mth.sin(t * 3 + c.x * 5);
        else if (!terre) { s *= 1 + .05F * Math.max(0, t - quand(c.x, c.y, c.z)) + .03F * Mth.sin(t * 9 + c.x * 3 + c.z); }
        if (f > 0 && terre) dy -= c.y * f * f;
        Matrix4f m = new Matrix4f();
        float[] o = TOURNE.get(code);
        if (o != null && (code != 43 || c.y > .1F)) m.translate(0, 0, o[0]).rotateY(-o[1] * (t - coup)).translate(0, 0, -o[0]);
        return m.translate(c.x + dx, c.y + dy, c.z + dz).scale(Math.max(.02F, s)).translate(-c.x, -c.y, -c.z);
    }

    /** Matière vivante : chaque morceau du croquis passe par elan. */
    private final class Vif extends Merveille {
        Vif() { super(0); }

        private boolean passe(Vector3f c, int m, Runnable r) {
            if (brut) { r.run(); return true; }
            if (repere != null) repere.transformPosition(c);
            Matrix4f e = elan(c, m == GRIS), garde = repere;
            if (e == null) return false;
            repere = garde == null ? e : e.mul(garde);
            r.run();
            repere = garde;
            return true;
        }

        @Override void bloc(int m, float x, float y, float z, float hx, float hy, float hz, float ev, int vo) { passe(v(x, y, z), m, () -> super.bloc(m, x, y, z, hx, hy, hz, ev, vo)); }
        @Override void boule(int g, float x, float y, float z, float r, float e) { int m = matiere; passe(v(x, y, z), m, () -> { matiere = m; super.boule(g, x, y, z, r, e); }); }
        @Override void pic(int g, Vector3f p, Vector3f d, float lg, float r, int n, float to) { int m = matiere; passe(new Vector3f(p), m, () -> { matiere = m; super.pic(g, p, d, lg, r, n, to); }); }
        @Override void plaque(int m, Vector3f[] a, Vector3f[] b, float ep, float ba, float bb, int vo) { int n = a.length / 2; passe(new Vector3f(a[n]).add(b[n]).add(a[0]).add(b[0]).mul(.25F), m, () -> super.plaque(m, a, b, ep, ba, bb, vo)); }

        @Override void tube(int g, Vector3f[] c, float[] l, float[] e, int n) {
            int m = matiere, k = c.length - 1;
            if (brut) { super.tube(g, c, l, e, n); return; }
            Vector3f mi = new Vector3f();
            for (Vector3f p : c) mi.add(p);
            mi.div(k + 1);
            if (c[0].distance(c[k]) < .05F || m == GRIS || CHUTE.contains(code)) { passe(mi, m, () -> { matiere = m; super.tube(g, c, l, e, n); }); return; }
            // trait ouvert : il se dessine de son départ vers son bout, puis s'efface dans le même sens
            Vector3f o = new Vector3f(c[0]);
            if (repere != null) repere.transformPosition(o);
            float q = lisse((t - quand(o.x, 0, o.z)) / (.28F + .05F * rang)), f = lisse((t - fin) / .5F);
            if (q <= .02F || f >= .98F) return;
            int nb = Math.max(2, Math.round(k * (q - f)));
            if (q <= f) return;
            Vector3f[] p = new Vector3f[nb + 1];
            float[] pl = new float[nb + 1], pe = new float[nb + 1];
            for (int i = 0; i <= nb; i++) { float x = Mth.lerp(i / (float) nb, f, q) * k; int a = Math.min(k - 1, (int) x); p[i] = new Vector3f(c[a]).lerp(c[a + 1], x - a); pl[i] = Mth.lerp(x - a, l[a], l[a + 1]); pe[i] = Mth.lerp(x - a, e[a], e[a + 1]); }
            Matrix4f garde = repere;
            float[] w = TOURNE.get(code);
            if (w != null) { Matrix4f r = new Matrix4f().translate(0, 0, w[0]).rotateY(-w[1] * (t - coup)).translate(0, 0, -w[0]); repere = garde == null ? r : r.mul(garde); }
            matiere = m;
            super.tube(g, p, pl, pe, n);
            repere = garde;
        }

        @Override void flammes(int m, Vector3f[] c, Vector3f d, float lg, float large, int n) {
            for (int i = 0; i < n; i++) {                                                             // chaque langue danse
                Vector3f p = c[Math.round((i + .5F) / n * (c.length - 1))];
                float q = brut ? 1 : vif((t - quand(p.x, 0, p.z)) / .3F) * (1 - lisse((t - fin) / .5F));
                if (q < .03F) continue;
                boolean g = brut; brut = true; matiere = m;
                float l = lg * q * (.75F + .35F * alea(i + n * 7) + .22F * Mth.sin(t * 13 + i * 2.1F)), ph = i * 1.9F + t * 9;
                super.tube(PIECE, ligne(8, k -> new Vector3f(p).add(d.x * l * k + .22F * l * k * Mth.sin(k * 4 - ph), d.y * l * k, .12F * l * k * Mth.cos(ph))), larges(8, k -> large * (1 - k) * (.7F + 1.2F * k) + .001F), larges(8, k -> large * .30F * (1 - k) + .001F), 6);
                brut = g;
            }
        }

        /** Le dragon avance le long de sa courbe, tête devant. */
        @Override void corpsDragon(int m, Vector3f[] c, float r, float queue, boolean tete) {
            float q = lisse((t - coup) / (1.0F + .12F * rang)), f = lisse((t - fin) / .7F);
            if (q < .05F || f > .93F) return;
            int k = c.length - 1, nb = Math.max(12, Math.round(k * (q - f)));
            Vector3f[] p = ligne(nb, u -> { float x = Mth.lerp(u, f * q, q) * k; int a = Math.min(k - 1, (int) x); return new Vector3f(c[a]).lerp(c[a + 1], x - a).add(0, .10F * Mth.sin(u * 14 - t * 7), 0); });
            boolean g = brut; brut = true;
            Matrix4f garde = repere;
            float[] w = TOURNE.get(code);
            if (w != null) repere = new Matrix4f().rotateY(-w[1] * (t - coup));
            super.corpsDragon(m, p, r, queue, tete);
            repere = garde;
            brut = g;
        }
    }

    // ------------------------------------------------------------------ personnages

    @Override Matrix4f homme(int m, float x, float y, float z, float lacet, float pen, float droit, float gauche, float jambe, float poignet) {
        if (essai) {
            if (m == PASSE) pas.add(new Vector3f(x, y, z));
            else if (m == GRIS) { but = new Vector3f(x, y, z); lacetFin = lacet; }
            return new Matrix4f();
        }
        boolean g = brut;
        brut = dansCorps = true;
        try {
            if (m == GRIS) return porteur(x, y, z, lacet, pen, droit, gauche, jambe, poignet);
            if (m == PASSE) {                                                                        // image rémanente
                float q = t - quand(x, 0, z);
                return q > .04F && q < .55F ? super.homme(m, x, y, z, lacet, pen, droit, gauche, jambe, poignet) : new Matrix4f();
            }
            if (m == EFFET) return t > coup - .15F && t < coup + .75F ? super.homme(m, x, y, z, lacet, pen, droit, gauche, jambe, poignet) : new Matrix4f();
            return new Matrix4f();
        } finally { brut = g; dansCorps = false; }
    }

    private Matrix4f porteur(float x, float y, float z, float lacet, float pen, float droit, float gauche, float jambe, float poignet) {
        float arme1 = lisse(t / (coup - .28F)), va = vif((t - coup + .14F) / .20F), re = lisse((t - fin) / .7F), sens = droit > 110 ? -1 : 1;
        float pp = Mth.lerp(va, Mth.lerp(arme1, 0, -.45F * pen - 6), pen), dr = Mth.lerp(va, Mth.lerp(arme1, 18, droit + sens * 85), droit), ga = Mth.lerp(va, Mth.lerp(arme1, 12, gauche + 25), gauche), ja = Mth.lerp(va, Mth.lerp(arme1, 0, -.5F * jambe), jambe), po = Mth.lerp(Math.max(arme1, va), 40, poignet);
        float souffle = 2.5F * Mth.sin(t * 5);
        Vector3f p = new Vector3f(x, y, z);
        float la = lacet;
        if (pas.size() > 1) {
            float k = (t - coup) / course();
            boolean saute = lacetFin > 150;
            if (saute) { p.set(k < 0 ? pas.get(0) : but); if (k < 0) la = 0; }
            else {
                float q = Mth.clamp(k, 0, 1) * (pas.size() - 1);
                int i = Math.min(pas.size() - 2, (int) q);
                p.set(pas.get(i)).lerp(pas.get(i + 1), vif(q - i));
                if (k > 0 && k < 1) { ja = 48 * Mth.sin(t * 26); if (pas.size() > 2) { float a = Mth.sin(Mth.PI * (q - i)); dr = Mth.lerp(a, dr, dr - 80); ga = Mth.lerp(a, ga, ga + 50); } Vector3f d = new Vector3f(pas.get(i + 1)).sub(pas.get(i)); la = (float) Math.atan2(d.x, d.z) / D; }
                if (but.y > .3F) p.y = but.y * lisse(k) + 2.2F * Mth.sin(Mth.PI * Mth.clamp(k, 0, 1));
            }
        }
        p.y *= 1 - lisse((t - fin) / .3F);
        ou.set(p);
        pose[0] = Mth.lerp(re, pp, 0); pose[1] = Mth.lerp(re, dr, 18) + souffle; pose[2] = Mth.lerp(re, ga, 12) - souffle; pose[3] = Mth.lerp(re, ja, 0); pose[4] = Mth.lerp(re, po, 40);
        return new Matrix4f();
    }

    private final Vector3f ou = new Vector3f();
    /** Penché, bras droit, bras gauche, jambes, poignet ; en degrés. */
    private final float[] pose = {0, 18, 12, 0, 40};

    @Override void tenir(int a, int r, Matrix4f m) {
        if (essai) return;
        if (!dansCorps) { Matrix4f e = elan(m.getTranslation(new Vector3f()), false); if (e == null) return; m = e.mul(m); }
        super.tenir(a, r, m);
    }

    @Override void eclair(Vector3f a, Vector3f b, float ample, float r, int g) {
        int i = (int) (t * 11);
        if (alea(g * 3 + i * 7) > .72F || t < quand(b.x, 0, b.z) || t > fin + .1F) return;
        boolean k = brut; brut = true;
        super.eclair(a, b, ample, r * alea(i + g, .7F, 1.5F), g + i * 37);
        brut = k;
    }

    /** L'énergie se rassemble sur le porteur avant le coup. */
    private void charge() {
        float u = t / (coup - .1F);
        if (u >= 1 || rang == 0) return;
        for (int i = 0; i < 6 + 5 * rang; i++) {
            float k = (u * 1.7F + alea(i)) % 1, w = i * 2.4F + k * 3, r = (1.0F + .45F * rang) * (1 - k * k), y = ou.y + 1.2F + (alea(i + 40, -1, 1)) * r * .7F;
            Vector3f p = v(ou.x + r * Mth.cos(w), Math.max(.05F, y), ou.z + r * Mth.sin(w)), q = v(ou.x + r * 1.18F * Mth.cos(w - .22F), Math.max(.05F, y), ou.z + r * 1.18F * Mth.sin(w - .22F));
            f.barre(EFFET, new Vector3f[] {p, q}, new float[] {.03F * u, .004F}, 4);
        }
        float r = (.9F + .3F * rang) * (1.4F - u);
        f.repere = Merveille.en(ou.x, .04, ou.z);
        f.barre(EFFET, ligne(40, k -> v(r * Mth.cos(k * Mth.TWO_PI), 0, r * Mth.sin(k * Mth.TWO_PI))), plein(41, .02F + .02F * u), 4);
        f.repere = null;
    }

    /** Lunes, failles et épées géantes regardent le porteur. */
    @Override void vue(float y, float z, float lacet, float tangage, float d) { lac = 180; }

    /** Une image prête à tracer : la matière de l'effet, et les armes géantes qui l'accompagnent. */
    record Image(Maille effet, List<Object[]> armes, float[] pose) { }

    /** Bâtit l'image du pouvoir à l'instant temps, en secondes. Hors du fil de rendu. */
    Image image(int code, float temps) {
        arme = code / 6;
        rang = code % 6;
        this.code = code;
        t = temps;
        duree = duree(rang);
        coup = coup(rang);
        fin = duree - .85F;
        f = new Vif();
        tenues.clear();
        if (chemin != code) {                                                                        // un croquis à blanc donne le trajet du porteur
            chemin = code; pas.clear(); but = new Vector3f(); lacetFin = 0;
            essai = brut = true; croquis(); essai = brut = false;
            Vector3f b = but;
            if (pas.isEmpty() && b.length() > .4F) pas.add(new Vector3f(0, 0, 0));
            pas.sort((p, q) -> Float.compare(q.distance(b), p.distance(b)));
            if (!pas.isEmpty() && pas.get(0).distance(b) > .3F) pas.add(b); else pas.clear();
            f = new Vif(); tenues.clear();
        }
        ou.set(pas.isEmpty() ? new Vector3f() : pas.get(0));
        croquis();
        brut = true;
        charge();
        brut = false;
        f.enRoche();
        return new Image(f.maille(), List.copyOf(tenues), pose.clone());
    }

    /** Où se tient le porteur au départ, dans le repère du croquis. */
    Vector3f depart() { return pas.isEmpty() ? new Vector3f() : pas.get(0); }
}
