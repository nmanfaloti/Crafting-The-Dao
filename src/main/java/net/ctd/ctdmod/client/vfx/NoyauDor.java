package net.ctd.ctdmod.client.vfx;

import static net.ctd.ctdmod.client.vfx.Courbe.borne;
import static net.ctd.ctdmod.client.vfx.Courbe.cos;
import static net.ctd.ctdmod.client.vfx.Courbe.lisse;
import static net.ctd.ctdmod.client.vfx.Courbe.puis;
import static net.ctd.ctdmod.client.vfx.Courbe.sin;
import static net.ctd.ctdmod.client.vfx.Dessin.argb;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Le Golden Core : sphère d'or veinée, gravée de trigrammes et d'une étoile, cerclée d'anneaux. Partagé par la transition
 * qui le forme ({@link PerceeNoyau}) et par celle qui le brise ({@link PerceeAme}).
 */
final class NoyauDor {

    static final int OMBRE = 0x2A1804;
    static final int OR_SOMBRE = 0x8A5A12;
    static final int OR = 0xE0A526;
    static final int OR_CLAIR = 0xFFD766;
    static final int BLANC = 0xFFF6D8;
    /** Dégradé du métal, de l'ombre au reflet. */
    private static final int[] METAL = {OMBRE, OR_SOMBRE, OR, OR_CLAIR, BLANC};
    static final float RAYON = .165F;

    /** Révolution du noyau : cercle porté par deux axes perpendiculaires. */
    record Anneau(Vector3f u, Vector3f v, float phase) {

        /** Cercle perpendiculaire à {@code n}. */
        static Anneau autour(Vector3f n, float phase) {
            Vector3f u = new Vector3f(n).cross(1, 0, .01F).normalize();
            return new Anneau(u, new Vector3f(n).cross(u), phase);
        }
    }

    /** Repère de la sphère tournée vers la caméra ; {@code vue} pointe vers elle. */
    private final Vector3f vue = new Vector3f();
    private final Vector3f cote = new Vector3f();
    private final Vector3f haut = new Vector3f();
    private final Vector3f lumiere = new Vector3f();
    private final Vector3f normale = new Vector3f();
    private final Vector3f axe = new Vector3f();
    private final Vector3f axeU = new Vector3f();
    private final Vector3f axeV = new Vector3f();
    private final Vector3f p = new Vector3f();
    private final Vector3f q = new Vector3f();

    static int metal(float eclat) {
        float x = borne(eclat) * (METAL.length - 1);
        int i = Math.min((int) x, METAL.length - 2);
        return FastColor.ARGB32.lerp(x - i, METAL[i], METAL[i + 1]);
    }

    /** Éclat du métal sous la lumière du noyau, à passer à {@link #metal(float)}. */
    float eclairage(Vector3f normale) {
        return .2F + .58F * Math.max(0, normale.dot(lumiere));
    }

    /** À appeler avant de tracer une sphère centrée en {@code centre}. */
    void orienter(Dessin d, Vector3f centre) {
        vue.set(d.camera).sub(centre).normalize();
        cote.set(d.ecranY).cross(vue).normalize();
        haut.set(vue).cross(cote);
        lumiere.set(vue).mul(.55F).fma(.75F, haut).fma(-.5F, cote).normalize();
    }

    /**
     * Le noyau entier, sans ses anneaux ni sa lueur. À appeler et quitter en translucide ; il écrit la profondeur.
     *
     * @param dense   de la bille pâle (0) au métal (1)
     * @param gravure force des motifs
     * @param eclat   éclat ajouté au métal
     */
    void dessiner(Dessin d, Vector3f centre, float r, float t, float force, float dense, float gravure, float eclat) {
        orienter(d, centre);
        RenderSystem.depthMask(true);
        metal(d, centre, r, .7F * t, force * (.55F + .45F * dense), .25F * (1 - dense) + .1F * dense + eclat, 24, 6);
        RenderSystem.depthMask(false);
        gravures(d, centre, r, t, gravure);
        Dessin.additif();
        reflet(d, centre, r, force);
        Dessin.translucide();
    }

    /** Lueur autour du noyau, dans le mélange choisi : absorbant ({@code dessous}) puis additif. */
    void lueur(Dessin d, Vector3f centre, float dense, float vif, boolean dessous) {
        float r = .3F + .3F * dense;
        vue.set(d.camera).sub(centre).normalize();
        p.set(centre).fma(.1F, vue);
        d.debut("lueur");
        d.lueur(p.x, p.y, p.z, r * 1.25F, dessous ? Dessin.ombre(OR_SOMBRE, .7F * vif) : argb(OR, .7F * vif));
        if (!dessous) {
            d.lueur(p.x, p.y, p.z, r * .45F, argb(OR_CLAIR, .5F * vif));
        }
        d.fin();
    }

    /** Sphère d'or : corps ombré, puis veines sombres qui coulent à sa surface. À appeler et quitter en translucide. */
    void metal(Dessin d, Vector3f centre, float r, float tour, float force, float eclat, int secteurs, int couronnes) {
        d.debutCouleur();
        calotte(d, centre, r, tour, force, eclat, secteurs, couronnes, false);
        d.fin();
        Dessin.absorbant();
        d.debut("energie");
        calotte(d, centre, r * 1.004F, tour, force, eclat, secteurs, couronnes, true);
        d.fin();
        Dessin.translucide();
    }

    /** Demi-sphère tournée vers la caméra : la moitié cachée n'est pas tracée et le contour reste rond. */
    private void calotte(Dessin d, Vector3f centre, float r, float tour, float force, float eclat, int secteurs, int couronnes,
                         boolean veinee) {
        for (int j = 0; j < couronnes; j++) {
            float b0 = Mth.HALF_PI * j / couronnes;
            float b1 = Mth.HALF_PI * (j + 1) / couronnes;
            for (int i = 0; i < secteurs; i++) {
                float a0 = Mth.TWO_PI * i / secteurs;
                float a1 = Mth.TWO_PI * (i + 1) / secteurs;
                pointMetal(d, centre, r, a0, b0, tour, force, eclat, veinee);
                pointMetal(d, centre, r, a1, b0, tour, force, eclat, veinee);
                pointMetal(d, centre, r, a1, b1, tour, force, eclat, veinee);
                pointMetal(d, centre, r, a0, b1, tour, force, eclat, veinee);
            }
        }
    }

    /** Place {@link #p} sur la sphère, à l'angle {@code b} de l'axe de vue. */
    private void surSphere(Vector3f centre, float r, float a, float b) {
        normale.set(vue).mul(cos(b)).fma(sin(b) * cos(a), cote).fma(sin(b) * sin(a), haut);
        p.set(centre).fma(r, normale);
    }

    private void pointMetal(Dessin d, Vector3f centre, float r, float a, float b, float tour, float force, float eclat, boolean veinee) {
        surSphere(centre, r, a, b);
        if (veinee) {
            float x = normale.x * cos(tour) - normale.y * sin(tour);
            float y = normale.x * sin(tour) + normale.y * cos(tour);
            float veine = normale.z + .18F * sin(4 * x + 2 * tour) + .3F * y;
            d.point(p.x, p.y, p.z, .12F * x + .07F * tour, .55F * veine, Dessin.ombre(OR_SOMBRE, .5F * force));
        } else {
            d.point(p, argb(metal(eclairage(normale) + .16F * puis(sin(b), 5) + eclat), force));
        }
    }

    /** Couronne de trigrammes et étoile à huit branches, creusées dans l'or et éclairées de l'intérieur. */
    void gravures(Dessin d, Vector3f centre, float r, float t, float force) {
        if (force <= 0) {
            return;
        }
        Dessin.absorbant();
        motif(d, "runes_trigrammes", centre, r, .93F, .25F * t, Dessin.ombre(OMBRE, .8F * force));
        motif(d, "runes_etoile", centre, r, .56F, -.35F * t, Dessin.ombre(OMBRE, .8F * force));
        Dessin.additif();
        motif(d, "runes_trigrammes", centre, r * 1.01F, .93F, .25F * t, argb(OR_CLAIR, .4F * force));
        motif(d, "runes_etoile", centre, r * 1.01F, .56F, -.35F * t, argb(OR_CLAIR, .4F * force));
    }

    /** Texture ronde plaquée sur la sphère, jusqu'à la fraction {@code etendue} de son rayon apparent. */
    private void motif(Dessin d, String texture, Vector3f centre, float r, float etendue, float rotation, int c) {
        int couronnes = 4;
        int secteurs = 20;
        float limite = (float) Math.asin(etendue);
        d.debut(texture);
        for (int j = 0; j < couronnes; j++) {
            for (int i = 0; i < secteurs; i++) {
                for (int k = 0; k < 4; k++) {
                    float a = Mth.TWO_PI * (i + (k == 1 || k == 2 ? 1 : 0)) / secteurs;
                    float b = limite * (j + k / 2) / couronnes;
                    surSphere(centre, r * 1.008F, a, b);
                    float rayon = .5F * sin(b) / etendue;
                    d.point(p.x, p.y, p.z, .5F + rayon * cos(a + rotation), .5F - rayon * sin(a + rotation), c);
                }
            }
        }
        d.fin();
    }

    /** Reflet net sur le métal. */
    void reflet(Dessin d, Vector3f centre, float r, float force) {
        p.set(lumiere).add(vue).normalize().mul(r).add(centre).fma(.15F * r, vue);
        d.debut("lueur");
        d.lueur(p.x, p.y, p.z, r * .55F, argb(OR_CLAIR, .45F * force));
        d.lueur(p.x, p.y, p.z, r * .22F, argb(BLANC, .8F * force));
        d.fin();
    }

    /**
     * Un anneau de rayon {@code r}, fil de métal ombré ou sa lueur (texture « halo ») ; tracé déjà commencé.
     *
     * @param tour  rotation autour de la verticale
     * @param grave vrai s'il est gravé sur le noyau : seule sa moitié visible est tracée
     */
    void anneau(Dessin d, Anneau n, Vector3f centre, float t, float r, float tour, int cotes, float largeur, float force,
                float scelle, boolean metallique, boolean grave) {
        axeU.set(n.u).rotateZ(tour);
        axeV.set(n.v).rotateZ(tour);
        for (int i = 0; i < cotes; i++) {
            if (!grave || faceCamera((i + .5F) / cotes)) {
                bordAnneau(d, n, centre, t, r, (float) i / cotes, largeur, force, scelle, metallique, false);
                bordAnneau(d, n, centre, t, r, (i + 1F) / cotes, largeur, force, scelle, metallique, true);
            }
        }
    }

    /** Vrai si ce point d'un anneau gravé ({@code tour} de 0 à 1) est du côté visible du noyau. */
    private boolean faceCamera(float tour) {
        float a = Mth.TWO_PI * tour;
        return cos(a) * axeU.dot(vue) + sin(a) * axeV.dot(vue) > -.05F;
    }

    private void bordAnneau(Dessin d, Anneau n, Vector3f centre, float t, float r, float tour, float largeur,
                            float force, float scelle, boolean metallique, boolean retour) {
        float a = Mth.TWO_PI * tour;
        normale.set(axeU).mul(cos(a)).fma(sin(a), axeV);
        p.set(centre).fma(r, normale);
        axe.set(axeU).mul(-sin(a)).fma(cos(a), axeV).cross(q.set(d.camera).sub(p));
        axe.normalize(largeur);
        float opacite = force * lisse((p.distance(d.camera) - .6F) / .4F);
        float brillance = .6F + .24F * sin(2 * a + 5 * t + n.phase) + .4F * scelle;
        int c = metallique ? argb(metal(brillance), opacite) : argb(OR, opacite * (.5F + .5F * scelle));
        float sens = retour ? 1 : -1;
        bande(d, sens, retour ? 1 : 0, c, metallique);
        bande(d, -sens, retour ? 0 : 1, c, metallique);
    }

    /** Un bord de bande, à {@code sens} fois {@link #axe} du point {@link #p}. */
    private void bande(Dessin d, float sens, float u, int c, boolean uni) {
        if (uni) {
            d.point(p.x + sens * axe.x, p.y + sens * axe.y, p.z + sens * axe.z, c);
        } else {
            d.point(p.x + sens * axe.x, p.y + sens * axe.y, p.z + sens * axe.z, u, .5F, c);
        }
    }
}
