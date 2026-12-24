package net.ctd.ctdmod.client.vfx;

import static net.ctd.ctdmod.client.vfx.Courbe.borne;
import static net.ctd.ctdmod.client.vfx.Courbe.cos;
import static net.ctd.ctdmod.client.vfx.Courbe.fract;
import static net.ctd.ctdmod.client.vfx.Courbe.lisse;
import static net.ctd.ctdmod.client.vfx.Courbe.puis;
import static net.ctd.ctdmod.client.vfx.Courbe.sin;
import static net.ctd.ctdmod.client.vfx.Dessin.argb;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Vector3f;

/**
 * Aura d'un joueur en méditation : des courants de Qi rejoignent son dantian, une onde marque chaque gain, et un signe
 * rappelle la transition de son royaume. Elle dure tant qu'il médite : tout est lent, discret, et boucle sans à-coup.
 */
final class AuraMeditation {

    private static final int BLANC = 0xF4FAFF;
    private static final int ORANGE = 0xFF8A3C;
    private static final int ROUGE = 0xE0452C;
    private static final int CYAN = 0x35D6F0;
    private static final int CYAN_PALE = 0xA8F0FF;
    private static final int OR = 0xF2B632;
    private static final int OR_CLAIR = 0xFFE08A;
    private static final int VIOLET = 0x9A4DFF;
    private static final int VIOLET_PALE = 0xCDB0FF;
    private static final int NOIR = 0x0B0712;

    /** Couleurs des courants et nombre, par royaume (1 à 14). */
    private static final int[][] COURANTS = {
        {BLANC, BLANC, 3}, {ORANGE, ROUGE, 4}, {CYAN, CYAN_PALE, 6}, {CYAN, OR, 6}, {OR, OR_CLAIR, 7}, {VIOLET, OR, 7}, {VIOLET, VIOLET_PALE, 7},
        {BLANC, VIOLET_PALE, 7}, {VIOLET, CYAN, 8}, {VIOLET, OR, 8}, {OR, OR_CLAIR, 8}, {BLANC, CYAN_PALE, 8}, {VIOLET, OR, 8}, {OR, BLANC, 9}};

    /** Hauteur de lévitation par royaume, en blocs : le sol ne retient plus les plus élevés. */
    private static final float[] LEVITATION = {0, 0, 0, 0, 0, 0, 0, .28F, .3F, .32F, .36F, .4F, .44F, .55F};

    /** Durée de l'onde à chaque gain de Qi, en secondes. */
    private static final float ONDE = 1.6F;
    private static final int POINTS_COURANT = 16;
    private static final int POINTS_CERCLE = 64;

    private final int royaume;
    /** Près d'une Veine Spirituelle : courants deux fois plus nombreux, venus de plus loin, et onde plus large. */
    boolean veine;
    private final Corps corps;
    private Dessin d;
    private float t;
    private float force;
    /** Vrai pendant la première des deux passes, qui assombrit le fond pour que la lumière se voie en plein jour. */
    private boolean dessous;
    private final Vector3f dantian = new Vector3f();
    private final Vector3f tete = new Vector3f();
    private final NoyauDor noyau = new NoyauDor();

    AuraMeditation(int royaume, Corps corps) {
        this.royaume = Mth.clamp(royaume, 1, COURANTS.length);
        this.corps = corps;
    }

    /** Hauteur du joueur au-dessus du sol, une fois assis. */
    float levitation(float t) {
        float h = LEVITATION[royaume - 1];
        return h == 0 ? 0 : h + .035F * sin(1.1F * t);
    }

    /**
     * À appeler dans l'état de {@link Dessin#ouvrir()}, qui est rétabli en sortie.
     *
     * @param t      temps en secondes
     * @param force  0 debout, 1 assis
     * @param depuis secondes depuis le dernier gain de Qi, négatif avant le premier
     */
    void dessiner(Dessin d, float t, float force, float depuis) {
        this.d = d;
        this.t = t;
        this.force = force;
        corps.point(d, Corps.Membre.TORSE, 0, 9, -5, dantian);
        corps.point(d, Corps.Membre.TETE, 0, -8, 0, tete);
        switch (royaume) {
            case 2 -> chaleur();
            case 3 -> deuxPasses(this::tourbillon);
            case 4 -> deuxPasses(this::fondation);
            case 5 -> noyauDor();
            case 6 -> ameNaissante();
            case 7 -> doubleSpectral();
            case 8 -> lotus(2, BLANC, 0xB9A6E8);
            case 9 -> ascension();
            case 10 -> deuxPasses(this::foudre);
            case 11 -> anneaux();
            case 12 -> dissolution();
            case 13 -> vide();
            case 14 -> daoCeleste();
            default -> { }
        }
        deuxPasses(this::courants);
        if (depuis >= 0 && depuis < ONDE) {
            deuxPasses(() -> onde(depuis / ONDE));
        }
    }

    // ---- Outils --------------------------------------------------------------------------------------------------

    private void deuxPasses(Runnable trace) {
        dessous = true;
        Dessin.absorbant();
        trace.run();
        dessous = false;
        Dessin.additif();
        trace.run();
    }

    private int teinte(int rgb, float alpha) {
        return dessous ? Dessin.ombre(rgb, .55F * alpha * force) : argb(rgb, alpha * force);
    }

    /** Valeur fixe entre 0 et 1 propre au couple (a, b). */
    private static float hasard(int a, int b) {
        return fract(43758.547F * sin(12.9898F * a + 78.233F * b));
    }

    /** Teinte des textures déjà dorées, comme les runes. */
    private int runes(int rgb, float alpha) {
        return dessous ? Dessin.ombre(0xD9730A, alpha * force) : argb(rgb, alpha * force);
    }

    private void lueur(Vector3f p, float rayon, int rgb, float alpha) {
        d.debut("lueur");
        d.lueur(p.x, p.y, p.z, rayon, teinte(rgb, alpha));
        d.fin();
    }

    /** Cercle porté par deux axes ; l'opacité peut varier le long du cercle. */
    private void cercle(Vector3f c, Vector3f u, Vector3f v, float r, float largeur, Dessin.Couleur couleur) {
        Vector3f[] p = new Vector3f[POINTS_CERCLE + 1];
        for (int i = 0; i <= POINTS_CERCLE; i++) {
            float a = Mth.TWO_PI * i / POINTS_CERCLE;
            p[i] = new Vector3f(c).fma(r * cos(a), u).fma(r * sin(a), v);
        }
        d.ruban(p, x -> largeur, couleur);
    }

    private void disqueAuSol(String texture, float rayon, float rotation, int c) {
        d.debut(texture);
        d.plaque(new Vector3f(0, 0, .02F), new Vector3f(cos(rotation), sin(rotation), 0).mul(rayon),
            new Vector3f(-sin(rotation), cos(rotation), 0).mul(rayon), 0, 0, 1, 1, c);
        d.fin();
    }

    /** Petit cube tournant, dans un tracé de couleur unie. */
    private void cube(Vector3f c, float demi, float tour, int rgb, float alpha) {
        Matrix3f m = new Matrix3f().rotateZ(tour).rotateX(.7F * tour + .6F).scale(demi);
        for (int axe = 0; axe < 3; axe++) {
            Vector3f u = m.getColumn((axe + 1) % 3, new Vector3f());
            Vector3f v = m.getColumn((axe + 2) % 3, new Vector3f());
            for (int sens = -1; sens <= 1; sens += 2) {
                Vector3f n = m.getColumn(axe, new Vector3f()).mul(sens);
                float jour = .62F + .3F * n.z / demi + .08F * n.x / demi;
                int col = argb(FastColor.ARGB32.lerp(1 - jour, rgb, 0), alpha * force);
                d.point(new Vector3f(c).add(n).sub(u).sub(v), col);
                d.point(new Vector3f(c).add(n).add(u).sub(v), col);
                d.point(new Vector3f(c).add(n).add(u).add(v), col);
                d.point(new Vector3f(c).add(n).sub(u).add(v), col);
            }
        }
    }

    // ---- Commun à tous les royaumes ------------------------------------------------------------------------------

    /** Filets de Qi qui arrivent de tout autour en tournant et se perdent dans le dantian. */
    private void courants() {
        int[] style = COURANTS[royaume - 1];
        int nb = veine ? 2 * style[2] : style[2];
        float portee = (veine ? 2.3F : 1.5F) + .06F * royaume;
        float ampleur = veine ? 1.4F : 1;
        d.debut("halo");
        for (int i = 0; i < nb; i++) {
            float temps = t / (3.4F + .8F * hasard(i, 1)) + hasard(i, 2);
            int tour = (int) Math.floor(temps);
            float tete = 1.4F * fract(temps);
            float angle = Mth.TWO_PI * (i + hasard(i, tour)) / nb;
            float hauteur = .1F + 1.3F * hasard(i + 40, tour);
            Vector3f[] p = new Vector3f[POINTS_COURANT];
            for (int k = 0; k < POINTS_COURANT; k++) {
                float w = borne(tete - .4F * (1 - (float) k / (POINTS_COURANT - 1)));
                float r = portee * puis(1 - w, 1.3F);
                float a = angle + 1.9F * w;
                p[k] = new Vector3f(dantian.x * w + r * cos(a), dantian.y * w + r * sin(a),
                    Mth.lerp(lisse(w), hauteur, dantian.z) + .08F * sin(5 * w + i));
            }
            float vie = lisse(tete / .35F) * lisse((1.4F - tete) / .4F) * (royaume == 1 ? .42F : .5F) * ampleur;
            int rgb = style[i % 2];
            d.ruban(p, u -> ampleur * (.008F + .022F * u), u -> teinte(rgb, vie * u * u));
        }
        d.fin();
        if (royaume > 1) {
            lueur(dantian, .28F * ampleur, style[0], ampleur * (.22F + .06F * sin(1.26F * t)));
        }
    }

    /** Un gain de Qi : le dantian s'éclaire, puis un cercle s'élargit au sol. */
    private void onde(float u) {
        int rgb = COURANTS[royaume - 1][0];
        float eclat = lisse(u / .12F) * puis(1 - u, 2);
        lueur(dantian, .3F + .35F * u, rgb, .55F * eclat);
        d.debut("halo");
        float r = .45F + (veine ? 2.8F : 1.5F) * (1 - puis(1 - u, 2.2F));
        cercle(new Vector3f(0, 0, .03F), new Vector3f(1, 0, 0), new Vector3f(0, 1, 0), r, .02F + .06F * u, x -> teinte(rgb, .6F * eclat));
        d.fin();
    }

    // ---- Un signe par royaume ------------------------------------------------------------------------------------

    /** 2 : le corps chauffe au rythme du souffle, des braises montent. */
    private void chaleur() {
        float souffle = .5F + .5F * sin(1.26F * t);
        corps.silhouette(d, versCamera(.02F), 1, false, argb(ROUGE, (.16F + .22F * souffle) * force));
        deuxPasses(() -> {
            d.debutCouleur();
            for (int i = 0; i < 14; i++) {
                float u = fract(t / (2.4F + hasard(i, 3)) + hasard(i, 4));
                float a = Mth.TWO_PI * hasard(i, 5) + .8F * u;
                float r = .35F + .3F * hasard(i, 6) + .08F * sin(3 * t + i);
                d.pixel(r * cos(a), r * sin(a), .1F + 1.5F * u, .035F * (1 - .6F * u), 1, teinte(i % 3 == 0 ? OR_CLAIR : ORANGE, .9F * lisse(u / .15F) * (1 - u)));
            }
            d.fin();
        });
    }

    /** 3 : le Qi s'enroule au sol. */
    private void tourbillon() {
        d.debut("halo");
        for (int bras = 0; bras < 4; bras++) {
            float depart = Mth.HALF_PI * bras - .9F * t;
            Vector3f[] p = new Vector3f[20];
            for (int k = 0; k < p.length; k++) {
                float u = (float) k / (p.length - 1);
                float r = 1.5F - 1.05F * u;
                float a = depart + 2.6F * u;
                p[k] = new Vector3f(r * cos(a), r * sin(a), .04F + .05F * u);
            }
            int rgb = bras % 2 == 0 ? CYAN : CYAN_PALE;
            d.ruban(p, u -> .015F + .05F * u, u -> teinte(rgb, .6F * sin(Math.PI * u)));
        }
        d.fin();
    }

    /** 4 : une assise gravée dans le sol, quatre piliers de lumière à ses angles. */
    private void fondation() {
        disqueAuSol("runes_etoile", 1.15F, .12F * t, runes(0xFFFFFF, .75F));
        disqueAuSol("runes_etoile", .8F, -.18F * t, teinte(CYAN, .5F));
        d.debut("halo");
        for (int i = 0; i < 4; i++) {
            float a = .12F * t + Mth.HALF_PI * i;
            float h = .55F + .12F * sin(.9F * t + 1.7F * i);
            Vector3f pied = new Vector3f(1.13F * cos(a), 1.13F * sin(a), .02F);
            d.ruban(new Vector3f[] {pied, new Vector3f(pied).add(0, 0, h / 2), new Vector3f(pied).add(0, 0, h)}, u -> .045F, u -> teinte(CYAN, .7F * (1 - u)));
        }
        d.fin();
    }

    /** 5 : le noyau d'or tourne devant la poitrine, cerclé de deux orbites. */
    private void noyauDor() {
        Vector3f c = corps.point(d, Corps.Membre.TORSE, 0, 3, -9.5F, new Vector3f()).add(0, 0, .02F * sin(1.3F * t));
        Dessin.absorbant();
        noyau.lueur(d, c, .1F, .8F * force, true);
        Dessin.additif();
        noyau.lueur(d, c, .1F, .8F * force, false);
        Dessin.translucide();
        noyau.dessiner(d, c, .085F, t, force, 1, .8F * force, .1F);
        Dessin.additif();
        deuxPasses(() -> {
            d.debut("halo");
            for (int i = 0; i < 2; i++) {
                NoyauDor.Anneau o = NoyauDor.Anneau.autour(new Vector3f(i == 0 ? .5F : -.5F, .25F, 1).normalize(), 0);
                float phase = (i == 0 ? .35F : -.27F) * t;
                cercle(c, o.u(), o.v(), .17F + .035F * i, .007F, u -> teinte(OR_CLAIR, .35F + .55F * puis(.5F + .5F * cos(Mth.TWO_PI * (u - phase)), 6)));
            }
            d.fin();
        });
    }

    /** 6 : l'âme naissante, assise au-dessus de la tête, tenue par un fil d'or. */
    private void ameNaissante() {
        float taille = .34F;
        Vector3f pieds = new Vector3f(tete.x, tete.y, tete.z + .16F + .03F * sin(1.4F * t));
        Vector3f coeur = new Vector3f(pieds).add(0, 0, .22F);
        deuxPasses(() -> {
            lueur(coeur, .5F, VIOLET, .5F);
            d.debut("halo");
            Vector3f[] fil = new Vector3f[8];
            for (int k = 0; k < fil.length; k++) {
                float u = (float) k / (fil.length - 1);
                fil[k] = new Vector3f(tete).lerp(pieds, u).add(.02F * sin(6 * u + 2 * t) * sin(Math.PI * u), 0, 0);
            }
            d.ruban(fil, u -> .01F, u -> teinte(OR_CLAIR, .8F));
            d.fin();
        });
        // À l'image du joueur : en mélange additif seul, elle serait blanche en plein jour.
        Dessin.translucide();
        silhouette(pieds, taille, true, 0xE9CCFF, 1);
        silhouette(pieds, taille, true, 0xE9CCFF, .8F);
        Dessin.additif();
        silhouette(pieds, taille * 1.05F, false, OR, .16F);
    }

    /** 7 : un double de l'âme, bien plus grand, médite derrière le corps parmi des étoiles lentes. */
    private void doubleSpectral() {
        float taille = 1.6F + .03F * sin(1.26F * t);
        Vector3f pieds = new Vector3f(0, .6F, 0);
        Dessin.absorbant();
        corps.silhouette(d, pieds, taille, false, 0xFF000000 | Dessin.ombre(VIOLET, .28F * force));
        Dessin.additif();
        silhouette(pieds, taille, false, VIOLET, .38F);
        deuxPasses(() -> {
            d.debutCouleur();
            for (int i = 0; i < 26; i++) {
                float a = Mth.TWO_PI * hasard(i, 7) + (.08F + .1F * hasard(i, 8)) * t;
                float r = .8F + .8F * hasard(i, 9);
                float scintille = .55F + .45F * sin(1.7F * t + 5 * i);
                d.pixel(r * cos(a), r * sin(a), .2F + 1.9F * hasard(i, 10), .03F, 1, teinte(i % 4 == 0 ? BLANC : VIOLET_PALE, .9F * scintille));
            }
            d.fin();
        });
    }

    /** 9 : l'espace cède, des pierres flottent et deux souffles tournent autour du corps. */
    private void ascension() {
        solides(() -> {
            for (int i = 0; i < 9; i++) {
                float a = Mth.TWO_PI * i / 9 + .22F * t;
                float r = .95F + .4F * hasard(i, 11);
                Vector3f c = new Vector3f(r * cos(a), r * sin(a), .25F + 1.1F * hasard(i, 12) + .06F * sin(t + 2 * i));
                cube(c, .035F + .04F * hasard(i, 13), .5F * t + i, i % 3 == 0 ? 0x6E5AA8 : 0x4A4658, 1);
            }
        });
        deuxPasses(() -> {
            d.debut("halo");
            for (int i = 0; i < 2; i++) {
                float inclinaison = (i == 0 ? .28F : -.34F) + .06F * sin(.7F * t + i);
                float phase = (i == 0 ? .16F : -.13F) * t;
                int rgb = i == 0 ? CYAN : VIOLET;
                cercle(new Vector3f(0, 0, dantian.z), new Vector3f(cos(inclinaison), 0, sin(inclinaison)), new Vector3f(0, 1, 0), 1.05F + .16F * i, .022F,
                    u -> teinte(rgb, .85F * puis(fract(u - phase), 2.5F) * lisse((1 - fract(u - phase)) / .06F)));
            }
            d.fin();
        });
    }

    /** 10 : la foudre vaincue court encore autour du corps, par arcs fins et doux. */
    private void foudre() {
        d.debut("halo");
        cercle(new Vector3f(0, 0, .03F), new Vector3f(1, 0, 0), new Vector3f(0, 1, 0), 1.1F, .03F, u -> teinte(VIOLET, .45F + .2F * sin(12.566F * u + t)));
        for (int i = 0; i < 4; i++) {
            float temps = t / 1.5F + .25F * i;
            int numero = (int) Math.floor(temps);
            float u = fract(temps);
            float vie = lisse(u / .12F) * lisse((.62F - u) / .5F);
            if (vie <= 0) {
                continue;
            }
            float a = Mth.TWO_PI * hasard(i, numero);
            float b = a + 1 + 1.2F * hasard(i + 9, numero);
            float bas = .12F + .5F * hasard(i + 17, numero);
            float haut = .7F + .8F * hasard(i + 23, numero);
            Vector3f[] p = new Vector3f[13];
            for (int k = 0; k < p.length; k++) {
                float w = (float) k / (p.length - 1);
                float ecart = .16F * sin(Math.PI * w);
                float angle = Mth.lerp(w, a, b);
                float r = .72F + ecart * (hasard(k + 31 * i, numero) - .5F) * 2;
                p[k] = new Vector3f(r * cos(angle), r * sin(angle), Mth.lerp(w, bas, haut) + ecart * (hasard(k + 57 * i, numero + 5) - .5F) * 2);
            }
            d.ruban(p, w -> .035F * sin(Math.PI * w), w -> teinte(OR, .55F * vie));
            d.ruban(p, w -> .012F * sin(Math.PI * w), w -> teinte(0xFFF3C4, vie));
        }
        d.fin();
    }

    /** 11 : trois anneaux noirs filetés d'or tournent l'un dans l'autre. */
    private void anneaux() {
        Vector3f c = new Vector3f(0, 0, dantian.z + .12F);
        for (int passe = 0; passe < 2; passe++) {
            boolean ombre = passe == 0;
            if (ombre) {
                Dessin.translucide();
                d.debutCouleur();
            } else {
                Dessin.additif();
                d.debut("halo");
            }
            for (int i = 0; i < 3; i++) {
                Matrix3f m = new Matrix3f().rotateZ(.2F * t + 2.1F * i).rotateX(.45F + .5F * i + .16F * t * (i % 2 == 0 ? 1 : -1));
                Vector3f u = m.getColumn(0, new Vector3f());
                Vector3f v = m.getColumn(1, new Vector3f());
                float r = .98F + .11F * i;
                if (ombre) {
                    jante(c, u, v, m.getColumn(2, new Vector3f()), r, .028F, argb(NOIR, .92F * force));
                } else {
                    float phase = .1F * t + .33F * i;
                    cercle(c, u, v, r, .016F, x -> argb(OR, (.5F + .5F * puis(.5F + .5F * cos(Mth.TWO_PI * (x - phase)), 8)) * force));
                }
            }
            d.fin();
        }
    }

    /** Bandeau plat, vu par la tranche d'un anneau. */
    private void jante(Vector3f c, Vector3f u, Vector3f v, Vector3f n, float r, float demi, int col) {
        for (int i = 0; i < POINTS_CERCLE; i++) {
            float a = Mth.TWO_PI * i / POINTS_CERCLE;
            float b = Mth.TWO_PI * (i + 1) / POINTS_CERCLE;
            Vector3f p = new Vector3f(c).fma(r * cos(a), u).fma(r * sin(a), v);
            Vector3f q = new Vector3f(c).fma(r * cos(b), u).fma(r * sin(b), v);
            d.point(new Vector3f(p).fma(-demi, n), col);
            d.point(new Vector3f(q).fma(-demi, n), col);
            d.point(new Vector3f(q).fma(demi, n), col);
            d.point(new Vector3f(p).fma(demi, n), col);
        }
    }

    /** 12 : le corps se défait en lumière et se reforme, un nimbe derrière la tête. */
    private void dissolution() {
        float souffle = .5F + .5F * sin(1.26F * t);
        corps.silhouette(d, versCamera(.02F), 1, false, argb(CYAN_PALE, (.25F + .25F * souffle) * force));
        deuxPasses(() -> {
            nimbe(.42F, CYAN_PALE, .6F);
            d.debutCouleur();
            for (int i = 0; i < 40; i++) {
                float u = fract(t / (3 + 1.5F * hasard(i, 14)) + hasard(i, 15));
                float a = Mth.TWO_PI * hasard(i, 16) + .9F * u;
                float r = .22F + .2F * hasard(i, 17) + .55F * u * u;
                float z = dantian.z - .3F + .9F * hasard(i, 18) + .5F * u;
                d.pixel(r * cos(a), r * sin(a), z, .04F * (1 - .5F * u), 1, teinte(i % 3 == 0 ? CYAN_PALE : BLANC, .85F * lisse(u / .2F) * (1 - u)));
            }
            d.fin();
        });
    }

    /** 13 : un vide noir devant la poitrine défait la matière qui l'approche. */
    private void vide() {
        Vector3f c = corps.point(d, Corps.Membre.TORSE, 0, 3, -10, new Vector3f()).add(0, 0, .02F * sin(1.3F * t));
        float r = .1F + .006F * sin(2 * t);
        deuxPasses(() -> lueur(c, .42F, VIOLET, .75F));
        solides(() -> {
            d.fin();
            d.debutCouleur();
            disqueNoir(c, r);
            for (int i = 0; i < 18; i++) {
                float u = fract(t / (3.2F + hasard(i, 19)) + hasard(i, 20));
                float a = Mth.TWO_PI * hasard(i, 21) + 5 * u * u;
                float rayon = r + 1.05F * puis(1 - u, 1.4F);
                Vector3f p = new Vector3f(c.x + rayon * cos(a), c.y + .5F * rayon * sin(a), c.z + rayon * (hasard(i, 22) - .5F) * 1.3F);
                int rgb = i % 4 == 0 ? OR : i % 4 == 1 ? NOIR : VIOLET;
                cube(p, .042F * (1 - .75F * u) * lisse(u / .15F), 2 * t + i, rgb, 1);
            }
        });
        deuxPasses(() -> {
            d.debut("halo");
            cercle(c, d.ecranX, d.ecranY, r + .008F, .014F, u -> teinte(VIOLET_PALE, .9F));
            d.fin();
        });
    }

    private void disqueNoir(Vector3f c, float r) {
        int noir = argb(NOIR, force);
        for (int i = 0; i < 32; i += 2) {
            d.point(c, noir);
            for (int k = 0; k < 3; k++) {
                float a = Mth.TWO_PI * (i + k) / 32;
                d.point(new Vector3f(c).fma(r * cos(a), d.ecranX).fma(r * sin(a), d.ecranY), noir);
            }
        }
    }

    /** 14 : lotus d'or, cercles du Dao derrière la tête et colonne de lumière. */
    private void daoCeleste() {
        deuxPasses(() -> {
            nimbe(.5F, OR, .8F);
            plaqueDerriere("runes_trigrammes", .78F, .1F * t, .8F);
            plaqueDerriere("dao_rayons", 1.02F, -.06F * t, .8F);
            d.debut("halo");
            Vector3f bas = new Vector3f(0, .15F, .02F);
            d.ruban(new Vector3f[] {bas, new Vector3f(bas).add(0, 0, 1.6F), new Vector3f(bas).add(0, 0, 3.4F)}, u -> .75F, u -> teinte(OR_CLAIR, .2F * (1 - u)));
            d.fin();
        });
        lotus(3, OR_CLAIR, 0xD98A1E);
    }

    // ---- Éléments partagés ---------------------------------------------------------------------------------------

    /** Petit écart vers la caméra : posée exactement sur le corps, une silhouette scintillerait. */
    private Vector3f versCamera(float ecart) {
        return new Vector3f(d.camera).sub(0, 0, dantian.z).normalize(ecart);
    }

    /** Silhouette assise, posée à la hauteur {@code pieds.z} quelle que soit la lévitation du joueur. */
    private void silhouette(Vector3f pieds, float taille, boolean avecPeau, int rgb, float alpha) {
        corps.silhouette(d, new Vector3f(pieds).sub(0, 0, taille * levitation(t) * force), taille, avecPeau, argb(rgb, alpha * force));
    }

    /** Tracé opaque de couleur unie, qui écrit la profondeur. */
    private void solides(Runnable trace) {
        Dessin.translucide();
        RenderSystem.depthMask(true);
        d.debutCouleur();
        trace.run();
        d.fin();
        RenderSystem.depthMask(false);
        Dessin.additif();
    }

    /** Disque de lumière derrière la tête. */
    private void nimbe(float rayon, int rgb, float alpha) {
        Vector3f c = new Vector3f(tete.x, tete.y + .32F, tete.z - .2F);
        lueur(c, rayon * 1.5F, rgb, .5F * alpha);
        d.debut("halo");
        cercle(c, new Vector3f(1, 0, 0), new Vector3f(0, 0, 1), rayon, .02F, u -> teinte(rgb, alpha));
        d.fin();
    }

    private void plaqueDerriere(String texture, float rayon, float rotation, float alpha) {
        d.debut(texture);
        // La texture, dorée, retire peu de bleu : il faut plusieurs couches pour que l'or se voie sur le ciel.
        for (int couche = 0; couche < (dessous ? 4 : 1); couche++) {
            d.plaque(new Vector3f(tete.x, tete.y + .34F, tete.z - .2F), new Vector3f(cos(rotation), 0, sin(rotation)).mul(rayon),
                new Vector3f(-sin(rotation), 0, cos(rotation)).mul(rayon), 0, 0, 1, 1, runes(0xFFFFFF, alpha));
        }
        d.fin();
    }

    /** 8 et 14 : lotus ouvert sous le joueur, qui respire avec lui. */
    private void lotus(int couronnes, int clair, int sombre) {
        float souffle = .04F * sin(1.26F * t);
        float ouverture = lisse(force);
        solides(() -> {
            for (int c = 0; c < couronnes; c++) {
                int nb = 8 + 2 * c;
                float pente = Mth.lerp(ouverture, 1.45F, .62F - .2F * c + souffle);
                for (int i = 0; i < nb; i++) {
                    petale(Mth.TWO_PI * (i + .5F * (c % 2)) / nb + .05F * t, pente, .3F + .07F * c, .5F + .12F * c, .17F + .02F * c, clair, sombre);
                }
            }
        });
        deuxPasses(() -> {
            d.debut("lueur");
            float r = 1.1F + .25F * couronnes;
            d.plaque(new Vector3f(0, 0, .025F), new Vector3f(r, 0, 0), new Vector3f(0, r, 0), 0, 0, 1, 1, teinte(clair, .35F));
            d.fin();
        });
    }

    /** Pétale en gouttière, plus clair vers la pointe et sur sa nervure. */
    private void petale(float azimut, float pente, float depart, float longueur, float demiLargeur, int clair, int sombre) {
        int n = 10;
        float base = Math.max(.03F, levitation(t) * force - .24F);
        Vector3f[][] p = new Vector3f[n + 1][3];
        int[] couleur = new int[n + 1];
        for (int i = 0; i <= n; i++) {
            float u = (float) i / n;
            float a = pente + .7F * u - .35F;
            float rho = depart + longueur * u * cos(a);
            float z = base + longueur * u * sin(a);
            float l = demiLargeur * puis(sin(Math.PI * puis(u, .72F)), .75F);
            for (int k = -1; k <= 1; k++) {
                float x = rho - .25F * l * Math.abs(k);
                p[i][k + 1] = new Vector3f(x * cos(azimut) - k * l * sin(azimut), x * sin(azimut) + k * l * cos(azimut), z + .3F * l * Math.abs(k));
            }
            couleur[i] = FastColor.ARGB32.lerp(lisse(1.15F * u), sombre, clair);
        }
        for (int i = 0; i < n; i++) {
            for (int k = 0; k < 2; k++) {
                float bordA = k == 0 ? .82F : 1;
                float bordB = k == 0 ? 1 : .82F;
                d.point(p[i][k], ton(couleur[i], bordA));
                d.point(p[i][k + 1], ton(couleur[i], bordB));
                d.point(p[i + 1][k + 1], ton(couleur[i + 1], bordB));
                d.point(p[i + 1][k], ton(couleur[i + 1], bordA));
            }
        }
    }

    private int ton(int rgb, float jour) {
        return argb(FastColor.ARGB32.lerp(1 - jour, rgb, 0), .94F * force);
    }
}
