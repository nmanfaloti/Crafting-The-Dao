package net.ctd.ctdmod.client.vfx;

import static net.ctd.ctdmod.client.vfx.Courbe.borne;
import static net.ctd.ctdmod.client.vfx.Courbe.cos;
import static net.ctd.ctdmod.client.vfx.Courbe.doux;
import static net.ctd.ctdmod.client.vfx.Courbe.fract;
import static net.ctd.ctdmod.client.vfx.Courbe.lin;
import static net.ctd.ctdmod.client.vfx.Courbe.lisse;
import static net.ctd.ctdmod.client.vfx.Courbe.puis;
import static net.ctd.ctdmod.client.vfx.Courbe.sin;
import static net.ctd.ctdmod.client.vfx.Dessin.argb;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Map;
import net.ctd.ctdmod.client.vfx.Corps.Membre;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector3f;

/**
 * Transition vers le royaume 8 : Mahayana. Dans un monde délavé, le corps rejette ses impuretés noires ; un immense lotus
 * blanc s'ouvre sous une colonne de lumière. Une silhouette majestueuse se dresse derrière le joueur, des ailes se
 * déploient dans son dos et les couleurs reviennent ; un petit lotus se défait enfin au-dessus de sa tête et entre en lui.
 * <p>
 * Le blanc additif ne se voit pas sur un ciel clair : les éléments doux sont tracés deux fois, d'abord en mélange absorbant
 * (qui efface le fond), puis en additif. Voir {@link #teinte}.
 */
final class PerceeMahayana extends Percee {

    private static final int BLANC = 0xFFFFFF;
    private static final int ARGENT = 0xDEDCF0;
    private static final int VIOLET_PALE = 0xC4B4F0;
    private static final int GRIS_VIOLET = 0x8078AA;
    private static final int OR_PALE = 0xFFF0C8;
    private static final int IMPURETE = 0x0E0914;
    private static final int GRIS_SOL = 0x85848F;
    private static final int GRIS_HORIZON = 0x807E92;
    private static final int GRIS_ZENITH = 0x545170;

    private static final float DUREE = 14.5F;
    /** Fin de la mise en scène, avant l'aura résiduelle. */
    private static final float FIN = DUREE - AURA;
    private static final float IMPURETES = .4F;
    private static final float SYMBOLES = .9F;
    private static final float LOTUS = 3;
    private static final float COLONNE = 4.1F;
    private static final float ANNEAUX = 4.6F;
    private static final float SILHOUETTE = 6.85F;
    private static final float AILES = 7.25F;
    private static final float COULEURS = 7.8F;
    private static final float BRULURE = 7.9F;
    /** Plus aucune impureté ne sort du corps ensuite. */
    private static final float DERNIERE_IMPURETE = 6.9F;
    private static final float ENVOL_PLUMES = 8.7F;
    private static final float ONDE = 9.4F;
    private static final float PETIT_LOTUS = 9.75F;
    private static final float YEUX = 10.25F;
    private static final float DISSOLUTION = 10.95F;

    private static final float SOL = .02F;
    private static final float RAYON_CIEL = 90;
    private static final float RAYON_ONDE = 17;
    private static final float DUREE_ONDE = 1.8F;
    private static final float ELEVATION = .9F;
    private static final float HAUT_COLONNE = 45;
    private static final float DUREE_ANNEAU = 1.15F;
    private static final float ECART_ANNEAUX = .32F;
    /** Taille de la silhouette, et sa distance derrière le joueur. */
    private static final float GEANT = 3;
    private static final float GEANT_Y = 2.5F;

    private static final int NB_VOLUTES_NOIRES = 28;
    private static final int NB_ECLATS_NOIRS = 26;
    private static final int NB_BRUMES = 22;
    private static final int NB_FILETS = 8;
    private static final int NB_POUSSIERES = 60;
    private static final int NB_RAYONS = 9;
    private static final int NB_ANNEAUX = 5;
    private static final int NB_ECLATS = 54;
    private static final int NB_GRAINS_LOTUS = 100;
    private static final int NB_BRAISES = 22;
    private static final int COTES_ANNEAU = 24;
    private static final int COTES_ONDE = 32;
    private static final int COTES_SOL = 24;
    private static final int SECTEURS_CIEL = 16;
    private static final int COURONNES_CIEL = 5;

    /** Sceaux sur la peau, dans l'ordre où ils s'allument : position en pixels du modèle, demi-taille. */
    private static final Membre[] MEMBRES_SCEAUX = {Membre.BRAS_DROIT, Membre.BRAS_GAUCHE, Membre.BRAS_DROIT, Membre.BRAS_GAUCHE,
        Membre.BRAS_DROIT, Membre.BRAS_GAUCHE, Membre.TORSE, Membre.TORSE, Membre.TORSE, Membre.TETE};
    private static final float[][] SCEAUX = {{-1, 8, -2.5F, 1.6F}, {1, 8, -2.5F, 1.6F}, {-1, 4.2F, -2.5F, 1.6F}, {1, 4.2F, -2.5F, 1.6F},
        {-1, .4F, -2.5F, 1.6F}, {1, .4F, -2.5F, 1.6F}, {0, 9.4F, -2.5F, 1.7F}, {-2, 4.2F, -2.5F, 1.7F}, {2, 4.2F, -2.5F, 1.7F},
        {0, -6.4F, -4.55F, 1.5F}};

    /** Rangs du grand lotus, du bord vers le cœur : pétales, longueur, demi-largeur, pentes ouvertes (base, pointe) en degrés. */
    private static final float[][] RANGS = {{9, 4.9F, 1.3F, 4, 36}, {8, 3.4F, .95F, 14, 52}, {7, 2.05F, .66F, 24, 66}};
    /** Bord, creux, plat et nervure d'un pétale : position dans la largeur, clarté. */
    private static final float[][] COLONNES = {{-1, 1.2F}, {-.86F, .74F}, {-.42F, 1.04F}, {0, .7F}, {.42F, 1.04F}, {.86F, .74F}, {1, 1.2F}};
    private static final int LIGNES = 4;

    /** Robe de la silhouette, à sa taille : hauteur, demi-largeur, demi-épaisseur, opacité, creux des plis. */
    private static final float[][] ROBE = {{-.7F, 2.1F, 1.3F, 0, .12F}, {.6F, 1.6F, 1, .8F, .1F}, {1.6F, 1.2F, .78F, 1, .07F},
        {2.3F, .92F, .58F, 1, .03F}, {3.1F, 1.1F, .6F, 1, 0}, {3.75F, 1.38F, .58F, 1, 0}, {4.08F, 1.2F, .48F, 1, 0},
        {4.3F, .5F, .38F, 1, 0}};
    /** Manche, le long du bras : distance à l'épaule (pixels du modèle), demi-largeur, demi-hauteur, retombée du tissu. */
    private static final float[][] MANCHE = {{-1.5F, .5F, .48F, 0}, {2, .66F, .6F, .05F}, {6, .76F, .95F, .3F}, {10.5F, .6F, 1.15F, .6F},
        {11.5F, .5F, 1.1F, .62F}};
    private static final int COTES_ROBE = 20;
    private static final int COTES_MANCHE = 10;

    /** Rangs de plumes d'une aile, des plus longues aux plus courtes : nombre, longueur, demi-largeur. */
    private static final float[][] PLUMES = {{14, 1.95F, .23F}, {10, 1.15F, .21F}, {8, .6F, .18F}};
    /** Os de l'aile : angle replié, angle déployé (degrés), longueur. */
    private static final float[][] OS = {{105, 76, 1.15F}, {-78, 36, 1.25F}, {-88, 2, 1.1F}};
    private static final int SEGMENTS_PLUME = 3;

    private static final Map<Integer, Son> SONS = Map.of(
        4, new Son(SoundEvents.AMETHYST_BLOCK_RESONATE, .8F, .6F),
        26, new Son(SoundEvents.SOUL_ESCAPE.value(), .8F, .55F),
        Math.round(LOTUS * 20), new Son(SoundEvents.BEACON_ACTIVATE, .6F, 1.2F),
        Math.round(ANNEAUX * 20), new Son(SoundEvents.BELL_RESONATE, .8F, .8F),
        Math.round(SILHOUETTE * 20), new Son(SoundEvents.ILLUSIONER_PREPARE_MIRROR, .6F, .7F),
        Math.round(AILES * 20) + 3, new Son(SoundEvents.ENDER_DRAGON_FLAP, .45F, .6F),
        Math.round(ONDE * 20), new Son(SoundEvents.TOTEM_USE, .6F, 1.15F),
        Math.round(DISSOLUTION * 20), new Son(SoundEvents.AMETHYST_BLOCK_CHIME, 1, .8F));

    /** Volute ou éclat noir, qui suinte d'un point du corps. */
    private record Impurete(Membre membre, Vector3f source, float debut, float duree, float angle, float portee, float taille) {
    }

    /** Point lumineux : place ou élan, retard et durée du trajet. */
    private record Grain(Vector3f place, float debut, float duree, float taille, int rgb) {
    }

    /** Coupe d'un volume de la silhouette. */
    private static final class Coupe {
        final Vector3f[] points;
        final Vector3f[] normales;
        final float[] creux;
        float opacite;

        Coupe(int cotes) {
            points = vecteurs(cotes);
            normales = vecteurs(cotes);
            creux = new float[cotes];
        }
    }

    private final Impurete[] volutesNoires = new Impurete[NB_VOLUTES_NOIRES];
    private final Impurete[] eclatsNoirs = new Impurete[NB_ECLATS_NOIRS];
    private final Grain[] poussieres = new Grain[NB_POUSSIERES];
    private final Grain[] eclats = new Grain[NB_ECLATS];
    private final Grain[] grainsLotus = new Grain[NB_GRAINS_LOTUS];
    private final float[] hasardPlumes = new float[64];
    private final Coupe[] robe = coupes(ROBE.length, COTES_ROBE);
    private final Coupe[] manche = coupes(MANCHE.length, COTES_MANCHE);
    private final Coupe[] chignon = coupes(4, COTES_MANCHE);

    private final Vector3f[] filet = vecteurs(7);
    private final Vector3f[] trait = vecteurs(3);
    private final Vector3f[] faisceau = vecteurs(4);
    private final Vector3f[] cercle = vecteurs(COTES_ANNEAU + 1);
    private final Vector3f[] os = vecteurs(4);
    private final Vector3f[][] petale = new Vector3f[LIGNES + 1][];
    private final int[][] teintes = new int[LIGNES + 1][COLONNES.length];
    /** Pieds de la silhouette et centre du petit lotus. */
    private final Vector3f geant = new Vector3f();
    private final Vector3f couronne = new Vector3f();
    private final Vector3f p = new Vector3f();
    private final Vector3f q = new Vector3f();
    private final Vector3f u = new Vector3f();
    private final Vector3f v = new Vector3f();
    private final Vector3f n = new Vector3f();
    private final Vector3f vue = new Vector3f();
    private final Vector3f lateral = new Vector3f();
    private final Vector3f radial = new Vector3f();
    private final Vector3f lumiere = new Vector3f(-.45F, -.45F, .77F).normalize();

    PerceeMahayana(Player joueur, long graine) {
        super(joueur, graine);
        for (int i = 0; i < NB_VOLUTES_NOIRES; i++) {
            volutesNoires[i] = impurete(i, entre(.06F, .12F));
        }
        for (int i = 0; i < NB_ECLATS_NOIRS; i++) {
            eclatsNoirs[i] = impurete(i, entre(.04F, .085F));
        }
        for (int i = 0; i < NB_POUSSIERES; i++) {
            float a = entre(0, Mth.TWO_PI);
            float r = 1.7F * Mth.sqrt(hasard.nextFloat());
            poussieres[i] = new Grain(new Vector3f(r * cos(a), r * sin(a), 0), entre(0, 1), entre(2.4F, 4), entre(.03F, .06F),
                i % 4 == 0 ? OR_PALE : BLANC);
        }
        for (int i = 0; i < NB_ECLATS; i++) {
            eclats[i] = new Grain(direction(-.1F).mul(entre(2, 7)), entre(0, .1F), entre(1, 1.9F), entre(.04F, .1F),
                i % 3 == 0 ? VIOLET_PALE : BLANC);
        }
        for (int i = 0; i < NB_GRAINS_LOTUS; i++) {
            float a = entre(0, Mth.TWO_PI);
            float r = entre(.08F, .46F);
            grainsLotus[i] = new Grain(new Vector3f(r * cos(a), r * sin(a), entre(-.02F, .3F)), entre(0, .27F), entre(.5F, .75F),
                entre(.025F, .05F), i % 4 == 0 ? OR_PALE : i % 4 == 1 ? VIOLET_PALE : BLANC);
        }
        for (int i = 0; i < hasardPlumes.length; i++) {
            hasardPlumes[i] = entre(-1, 1);
        }
        for (int i = 0; i <= LIGNES; i++) {
            petale[i] = vecteurs(COLONNES.length);
        }
    }

    private Impurete impurete(int i, float taille) {
        Membre membre = Membre.values()[i % 6];
        Vector3f source = membre == Membre.TETE ? new Vector3f(entre(-3, 3), entre(-7, -2), entre(-3, 3))
            : membre == Membre.TORSE ? new Vector3f(entre(-3.5F, 3.5F), entre(1, 11), entre(-2, 1))
            : new Vector3f(entre(-1.5F, 1.5F), entre(1, 10), entre(-2, 1));
        return new Impurete(membre, source, entre(0, 1.7F), entre(2, 2.7F), entre(0, Mth.TWO_PI), entre(.35F, .95F), taille);
    }

    private static Vector3f[] vecteurs(int n) {
        Vector3f[] sortie = new Vector3f[n];
        for (int i = 0; i < n; i++) {
            sortie[i] = new Vector3f();
        }
        return sortie;
    }

    private static Coupe[] coupes(int n, int cotes) {
        Coupe[] sortie = new Coupe[n];
        for (int i = 0; i < n; i++) {
            sortie[i] = new Coupe(cotes);
        }
        return sortie;
    }

    /** Direction au hasard, dont la hauteur est au moins {@code bas} (de -1 à 1). */
    private Vector3f direction(float bas) {
        float z = entre(bas, 1);
        float a = entre(0, Mth.TWO_PI);
        float r = Mth.sqrt(1 - z * z);
        return new Vector3f(r * cos(a), r * sin(a), z);
    }

    // ------------------------------------------------------------------ mise en scène

    @Override
    float duree() {
        return DUREE;
    }

    @Override
    Map<Integer, Son> sons() {
        return SONS;
    }

    /** Près de la peau, puis recul au-dessus du lotus, contre-plongée sur la silhouette, gros plan sur les yeux. */
    @Override
    Cadre cadre(float t) {
        float lacet = doux(t, 0, 0, 2.2F, 22, 4.8F, 10, 6.6F, -12, 8.6F, -8, 10.5F, 12, FIN, 0);
        float tangage = doux(t, 0, 8, 2.2F, 6, 4.4F, 22, 5.4F, 19, 7.4F, 5, 8.8F, 3, ONDE + .4F, 9, 10.4F, 1, 11, 2, FIN, 6);
        float distance = doux(t, 0, 4, 1.7F, 3.1F, 2.6F, 3.4F, 4.4F, 8.3F, 6, 5.9F, 7.7F, 6.7F, 8.9F, 7, 10.4F, 2.5F, 10.9F, 2.4F, FIN, 3.7F);
        float hauteur = doux(t, 0, 1.1F, 2.2F, 1.15F, 4.4F, .9F, 6, 1.1F, 7.6F, 2.5F, 8.9F, 2.4F, 10.4F, 1.95F, 10.9F, 1.9F, FIN, 1.2F);
        return new Cadre(lacet, tangage, distance, hauteur + elevation(t));
    }

    @Override
    float elevation(float t) {
        return ELEVATION * doux(t, LOTUS + .2F, 0, 4.6F, 1, DISSOLUTION - .2F, 1, FIN - .1F, 0)
            + .04F * sin(1.7F * t) * doux(t, 4, 0, 5, 1, DISSOLUTION, 1, FIN, 0);
    }

    /** Bras écartés pour laisser sortir les impuretés, ouverts et tête levée sous la lumière, puis mains jointes. */
    @Override
    void poser(PlayerModel<?> m, float t) {
        float ecarte = doux(t, .2F, 0, 1.2F, 1, 3.6F, 1, 4.6F, 0);
        float recoit = doux(t, 3.6F, 0, 4.6F, 1, 6.5F, 1, 7.2F, 0);
        float joint = doux(t, 6.5F, 0, 7.2F, 1, DUREE - .6F, 1, DUREE, 0);
        float force = ecarte + recoit + joint;
        m.head.xRot = Mth.lerp(force, m.head.xRot, .12F * ecarte - .38F * recoit);
        m.head.yRot *= 1 - force;
        for (int cote = -1; cote <= 1; cote += 2) {
            var bras = cote < 0 ? m.rightArm : m.leftArm;
            bras.xRot = Mth.lerp(force, bras.xRot, -.25F * ecarte - .55F * recoit - 1.12F * joint);
            bras.yRot = Mth.lerp(force, bras.yRot, cote * .62F * joint);
            bras.zRot = Mth.lerp(force, bras.zRot, -cote * (.42F * ecarte + .85F * recoit));
            var jambe = cote < 0 ? m.rightLeg : m.leftLeg;
            jambe.xRot *= 1 - force;
            jambe.zRot = Mth.lerp(force, jambe.zRot, -cote * .04F * force);
        }
    }

    /** Part de couleur perdue par le monde. */
    private static float delave(float t) {
        return doux(t, .1F, 0, 1.6F, 1, COULEURS, 1, ONDE + .3F, 0);
    }

    @Override
    int brume(float t) {
        return argb(GRIS_HORIZON, .9F * delave(t));
    }

    @Override
    int voile(float t) {
        if (t < ONDE - .05F) {
            return argb(0x8C8CA0, .14F * delave(t));
        }
        return argb(BLANC, lin(t, ONDE - .05F, 0, ONDE + .08F, .24F, ONDE + .6F, 0));
    }

    @Override
    float secousse(float t) {
        return lin(t, ONDE - .02F, 0, ONDE + .06F, .3F, ONDE + .8F, 0);
    }

    // ------------------------------------------------------------------ rendu

    @Override
    void dessiner(float t) {
        geant.set(0, GEANT_Y, .4F + .7F * lisse((t - SILHOUETTE) / 1.5F));
        corps.point(d, Membre.TETE, 0, -8, 0, couronne).add(0, 0, .26F + .03F * sin(2 * t));

        Dessin.translucide();
        d.debutCouleur();
        ciel(t);
        solGris(t);
        d.fin();

        derriere(t, true);
        derriere(t, false);

        Dessin.translucide();
        RenderSystem.depthMask(true);
        d.debutCouleur();
        lotus(t);
        silhouette(t);
        petitLotus(t);
        d.fin();
        RenderSystem.depthMask(false);
        visage(t);
        Dessin.translucide();
        d.debutCouleur();
        ailes(t);
        d.fin();

        devant(t, true);
        devant(t, false);
        impuretes(t);

        Dessin.translucide();
        d.debutCouleur();
        eclatsNoirs(t);
        poussieres(t);
        eclats(t);
        grainsLotus(t);
        braises(t);
        d.fin();
        Dessin.additif();
    }

    /** Éléments doux tracés avant les volumes. Deux passes : {@code fond} efface l'arrière-plan, l'autre ajoute la lumière. */
    private void derriere(float t, boolean fond) {
        melanger(fond);
        ombreLotus(t, fond);
        onde(t, fond);
        aureole(t, fond);
        lueurPetitLotus(t, fond);
        colonne(t, fond);
    }

    /** Éléments doux tracés après les volumes, en deux passes. */
    private void devant(float t, boolean fond) {
        melanger(fond);
        lumiereCorps(t, fond);
        brumePieds(t, fond);
        anneaux(t, fond);
        sceaux(t, fond);
        lueurOnde(t, fond);
        nimbe(t, fond);
        yeux(t, fond);
    }

    private static void melanger(boolean fond) {
        if (fond) {
            Dessin.absorbant();
        } else {
            Dessin.additif();
        }
    }

    /** Couleur d'une passe : les deux ensemble valent un mélange translucide, y compris avec « halo » et « lueur ». */
    private static int teinte(boolean fond, int rgb, float alpha) {
        return fond ? Dessin.ombre(0, alpha) : argb(rgb, alpha);
    }

    /** Vaut 0 au contact de la caméra : rien ne doit la boucher ni l'éblouir. */
    private float recul(Vector3f point, float debut, float fin) {
        return lisse((point.distance(d.camera) - debut) / (fin - debut));
    }

    private static int melange(float x, int a, int b) {
        return FastColor.ARGB32.lerp(borne(x), a, b) & 0xFFFFFF;
    }

    /** Lueur décalée de {@code avance} vers la caméra (négatif : derrière). */
    private void halo(float x, float y, float z, float avance, float rayon, int c) {
        q.set(d.camera).sub(x, y, z).normalize(avance).add(x, y, z);
        d.lueur(q.x, q.y, q.z, rayon, c);
    }

    /** Sceau clair : la texture est dorée, on y remet du bleu et on creuse un peu le fond. */
    private void sceau(Vector3f centre, Vector3f u, Vector3f v, boolean fond, float force) {
        for (int i = 0; i < 2; i++) {
            d.plaque(centre, u, v, 0, 0, 1, 1, fond ? Dessin.ombre(0x4A4470, .8F * force) : argb(0xA8C4FF, .95F * force));
        }
    }

    // ------------------------------------------------------------------ monde délavé

    /** Dôme gris qui assombrit et délave le ciel ; il se rouvre depuis le zénith quand les couleurs reviennent. */
    private void ciel(float t) {
        float force = lisse((t - .1F) / 1.5F);
        float retour = lisse((t - COULEURS) / (ONDE + .3F - COULEURS));
        if (force <= 0 || retour >= 1) {
            return;
        }
        for (int j = 0; j < COURONNES_CIEL; j++) {
            for (int i = 0; i < SECTEURS_CIEL; i++) {
                float a = Mth.TWO_PI * (i + .5F) / SECTEURS_CIEL;
                float b = Mth.HALF_PI * (j + .5F) / COURONNES_CIEL;
                if (vue.set(d.ecranY).cross(d.ecranX).dot(cos(b) * cos(a), cos(b) * sin(a), sin(b)) < .2F) {
                    continue;
                }
                pointCiel(i, j, force, retour);
                pointCiel(i + 1, j, force, retour);
                pointCiel(i + 1, j + 1, force, retour);
                pointCiel(i, j + 1, force, retour);
            }
        }
    }

    private void pointCiel(int i, int j, float force, float retour) {
        float a = Mth.TWO_PI * i / SECTEURS_CIEL;
        float k = (float) j / COURONNES_CIEL;
        float b = Mth.HALF_PI * k;
        float reste = lisse((1.5F * (1 - retour) - k) / .5F);
        d.point(RAYON_CIEL * cos(b) * cos(a), RAYON_CIEL * cos(b) * sin(a), RAYON_CIEL * sin(b),
            argb(melange(1.6F * k, GRIS_HORIZON, GRIS_ZENITH), .85F * force * reste * lisse(k / .2F + .15F)));
    }

    /** Nappe grise au sol, qui se retire en cercle à partir du joueur, derrière un liseré de lumière. */
    private void solGris(float t) {
        float force = .62F * lisse((t - .1F) / 1.5F);
        float retour = 24 * puis(borne((t - COULEURS) / (ONDE + .3F - COULEURS)), 1.4F);
        if (force <= 0 || retour >= 24) {
            return;
        }
        float lisere = .7F * borne(retour) * (1 - retour / 24);
        if (retour > 0) {
            couronneSol(Math.max(0, retour - .9F), 0, BLANC, retour, lisere, BLANC);
        }
        couronneSol(retour, retour > 0 ? lisere : force, retour > 0 ? BLANC : GRIS_SOL, retour + .5F,
            Math.max(force, lisere) * (1 - retour / 24), GRIS_SOL);
        float bord = Math.max(retour + .6F, 20);
        couronneSol(retour + .5F, force * (1 - retour / 24), GRIS_SOL, bord, force * (1 - retour / 24), GRIS_SOL);
        couronneSol(bord, force * (1 - retour / 24), GRIS_SOL, 60, 0, GRIS_SOL);
    }

    private void couronneSol(float r0, float a0, int c0, float r1, float a1, int c1) {
        for (int i = 0; i < COTES_SOL; i++) {
            float a = Mth.TWO_PI * i / COTES_SOL;
            float b = Mth.TWO_PI * (i + 1) / COTES_SOL;
            d.point(r0 * cos(a), r0 * sin(a), SOL * .7F, argb(c0, a0));
            d.point(r0 * cos(b), r0 * sin(b), SOL * .7F, argb(c0, a0));
            d.point(r1 * cos(b), r1 * sin(b), SOL * .7F, argb(c1, a1));
            d.point(r1 * cos(a), r1 * sin(a), SOL * .7F, argb(c1, a1));
        }
    }

    // ------------------------------------------------------------------ purification

    private static float lumiereCorps(float t) {
        return doux(t, .1F, 0, 1.3F, 1, 3, .9F, 4.5F, .55F, ONDE, .55F, ONDE + .4F, .8F, YEUX + .2F, .45F, FIN, .9F, DUREE - .05F, 0);
    }

    /** Lumière blanche qui enveloppe le corps : halo, pellicule sur la peau et filets qui montent en s'enroulant. */
    private void lumiereCorps(float t, boolean fond) {
        float force = lumiereCorps(t);
        if (force <= 0 || premierePersonne) {
            return;
        }
        float z = elevation(t);
        d.debut("lueur");
        halo(0, 0, z + 1.3F, -.5F, 2, teinte(fond, VIOLET_PALE, .6F * force));
        halo(0, 0, z + 1.25F, -.45F, 1.5F, teinte(fond, BLANC, force));
        d.fin();
        corps.silhouette(d, p.set(0, 0, -.04F - .04F * z), 1.04F, false, teinte(fond, 0xF2EEFF, .4F * force));
        d.debut("halo");
        for (int k = 0; k < NB_FILETS; k++) {
            float vie = fract(.3F * t + k * .618F);
            for (int i = 0; i < filet.length; i++) {
                float s = (float) i / (filet.length - 1);
                float h = 1.9F * vie + .8F * s - .3F;
                float a = 1.9F * k * k + 1.5F * h + .25F * t;
                float r = .56F + .08F * sin(2.2F * h + k);
                filet[i].set(r * cos(a), r * sin(a), Math.max(h, .04F) + z);
            }
            float vif = .75F * force * sin(Mth.PI * vie);
            int rgb = k % 3 == 0 ? VIOLET_PALE : BLANC;
            d.ruban(filet, s -> .065F * sin(Mth.PI * s), s -> teinte(fond, rgb, vif * sin(Mth.PI * s)));
        }
        d.fin();
    }

    /** Part des impuretés déjà brûlée par la lumière ; chacune a son tour. */
    private static float brulure(float t, Impurete i) {
        return lisse((t - BRULURE - .3F * i.portee) / .45F);
    }

    private static float flux(float t) {
        return doux(t, IMPURETES, 0, IMPURETES + .6F, 1, LOTUS + .6F, 1, ANNEAUX, .85F);
    }

    /** Place d'une impureté à l'âge {@code vie} : elle quitte la peau, s'écarte, puis monte en se tordant. */
    private Vector3f trajet(Impurete i, float vie, Vector3f sortie) {
        corps.point(d, i.membre, i.source.x, i.source.y, i.source.z, sortie);
        float r = i.portee * puis(vie, .7F);
        float a = i.angle + 2.6F * vie;
        float tord = .16F * vie * sin(11 * vie + i.angle);
        return sortie.add(r * cos(a) + tord, r * sin(a) * .8F, 1.9F * puis(vie, 1.5F) + .1F * sin(7 * vie + i.angle));
    }

    /** Volutes noires qui suintent des membres. La lumière les blanchit puis les efface. */
    private void impuretes(float t) {
        float force = flux(t);
        if (force <= 0 || premierePersonne || t > BRULURE + .9F) {
            return;
        }
        for (int passe = 0; passe < 2; passe++) {
            boolean noir = passe == 0;
            melanger(noir);
            d.debut("halo");
            for (Impurete i : volutesNoires) {
                float vie = age(t, i);
                float feu = brulure(t, i);
                if (vie < 0 || feu >= 1 || !noir && feu <= 0) {
                    continue;
                }
                for (int k = 0; k < filet.length; k++) {
                    trajet(i, Math.max(0, 1.25F * vie - .3F * (1 - (float) k / (filet.length - 1))), filet[k]);
                }
                float vif = force * lisse(vie / .12F) * (1 - lisse((vie - .55F) / .45F));
                int c = noir ? Dessin.ombre(IMPURETE, vif * (1 - feu)) : argb(OR_PALE, vif * 4 * feu * (1 - feu));
                int bout = noir ? 0xFF000000 : argb(OR_PALE, 0);
                d.ruban(filet, s -> i.taille * (.35F + 1.5F * s * (1 - .55F * s)) * (1 + .8F * vie),
                    s -> FastColor.ARGB32.lerp(borne(4.5F * s * (1 - s) + .1F * (1 - s)), bout, c));
            }
            d.fin();
        }
    }

    /** De 0 à 1, ou négatif si l'impureté n'est pas dans l'air. */
    private static float age(float t, Impurete i) {
        float temps = t - IMPURETES - i.debut;
        float vie = fract(temps / i.duree);
        return temps < 0 || t - vie * i.duree > DERNIERE_IMPURETE ? -1 : vie;
    }

    private void eclatsNoirs(float t) {
        float force = flux(t);
        if (force <= 0 || premierePersonne) {
            return;
        }
        for (Impurete i : eclatsNoirs) {
            float vie = age(t, i);
            float feu = brulure(t, i);
            if (vie < 0 || feu >= 1) {
                continue;
            }
            trajet(i, 1.1F * vie, p);
            float vif = force * lisse(vie / .1F) * (1 - lisse((vie - .6F) / .4F)) * (1 - feu);
            grain(i.taille * (1 - .4F * vie), melange(2 * feu, IMPURETE, OR_PALE), vif);
        }
    }

    /** Caractères sacrés posés sur la peau, allumés l'un après l'autre. */
    private void sceaux(float t, boolean fond) {
        if (premierePersonne || t < SYMBOLES || t > ONDE) {
            return;
        }
        d.debut("runes_mille");
        for (int k = 0; k < SCEAUX.length; k++) {
            float allume = t - SYMBOLES - .17F * k;
            float force = lisse(allume / .35F) * (1 - lisse((t - ONDE + .7F) / .6F)) * (.88F + .12F * sin(2.4F * t + k));
            if (force <= 0) {
                continue;
            }
            float[] s = SCEAUX[k];
            corps.point(d, MEMBRES_SCEAUX[k], s[0], s[1], s[2], p);
            float taille = s[3] * (1 + .5F * (1 - lisse(allume / .4F)));
            corps.point(d, MEMBRES_SCEAUX[k], s[0] + taille, s[1], s[2], u).sub(p);
            corps.point(d, MEMBRES_SCEAUX[k], s[0], s[1] - taille, s[2], v).sub(p);
            caractere(k * 3 % 16, fond, force);
        }
        d.fin();
        d.debut("lueur");
        for (int k = 0; k < SCEAUX.length; k++) {
            float eclair = lin(t - SYMBOLES - .17F * k, 0, 0, .15F, 1, .7F, 0);
            if (eclair <= 0) {
                continue;
            }
            float[] s = SCEAUX[k];
            corps.point(d, MEMBRES_SCEAUX[k], s[0], s[1], s[2] - .5F, p);
            d.lueur(p.x, p.y, p.z, .22F, teinte(fond, BLANC, .8F * eclair));
        }
        d.fin();
    }

    /** Un des seize caractères de la couronne, redressé, au centre {@link #p} avec les demi-axes {@link #u} et {@link #v}. */
    private void caractere(int numero, boolean fond, float force) {
        float a = Mth.TWO_PI * numero / 16;
        float cu = .5F + .4414F * sin(a);
        float cv = .5F - .4414F * cos(a);
        float r = .031F;
        for (int passe = 0; passe < 3; passe++) {
            int c = fond ? Dessin.ombre(0x2A2250, .9F * force) : argb(0xB4D0FF, force);
            for (int i = 0; i < 4; i++) {
                float x = i == 1 || i == 2 ? 1 : -1;
                float y = i >= 2 ? 1 : -1;
                float du = r * (x * cos(a) + y * sin(a));
                float dv = r * (x * sin(a) - y * cos(a));
                d.point(p.x + x * u.x + y * v.x, p.y + x * u.y + y * v.y, p.z + x * u.z + y * v.z, cu + du, cv + dv, c);
            }
        }
    }

    /** Brume blanche qui naît sous les pieds et s'étale en rampant. */
    private void brumePieds(float t, boolean fond) {
        float force = doux(t, .4F, 0, 1.6F, 1, 5.2F, .8F, 6.6F, 0, 10.8F, 0, FIN, .8F, DUREE - .1F, 0);
        if (force <= 0) {
            return;
        }
        float etendue = doux(t, .4F, .8F, 3, 3, 5, 5.5F, 9.8F, 5.5F, 10, 1.7F);
        d.debut("lueur");
        d.plaque(p.set(0, 0, SOL * 1.5F), u.set(1.3F * etendue, 0, 0), v.set(0, 1.3F * etendue, 0), 0, 0, 1, 1, teinte(fond, ARGENT, .55F * force));
        for (int k = 0; k < NB_BRUMES; k++) {
            float vie = fract(.16F * t + k * .618F);
            float a = 1.7F * k * k + .5F * vie;
            float r = .25F + etendue * puis(vie, .8F);
            float taille = .45F + .3F * vie * Math.min(etendue, 3);
            p.set(r * cos(a), r * sin(a), .5F * taille);
            float vif = .36F * force * sin(Mth.PI * vie) * recul(p, 1, 2.4F);
            d.plaque(p, u.set(d.ecranX).mul(2.1F * taille), v.set(d.ecranY).mul(.55F * taille), 0, 0, 1, 1,
                teinte(fond, k % 3 == 0 ? ARGENT : BLANC, vif));
        }
        d.fin();
    }

    // ------------------------------------------------------------------ grand lotus

    private static float ouverture(float t, int rang) {
        return lisse((t - LOTUS - .45F - .5F * rang) / 1.25F);
    }

    /** Lotus blanc posé au sol : un bouton bas autour des jambes, qui grandit et s'ouvre un rang après l'autre. */
    private void lotus(float t) {
        if (t <= LOTUS || t >= ONDE + .8F) {
            return;
        }
        coeur(.72F * lisse((t - LOTUS) / 1.5F), 1 - lisse((t - ONDE - .2F) / .6F));
        for (int rang = 0; rang < RANGS.length; rang++) {
            float o = ouverture(t, rang);
            float force = lisse((t - LOTUS) / .5F) * (1 - lisse((t - ONDE) / .6F)) * Mth.lerp(o, .72F, .97F);
            float[] g = RANGS[rang];
            float grand = Mth.lerp(o, .28F + .18F * rang, 1) * (.4F + .6F * lisse((t - LOTUS) / .6F));
            corolle(p.set(0, 0, .04F + .03F * rang), g, .55F * grand, grand, .5F * rang, o, force, rang < 2 ? LIGNES : LIGNES - 1);
        }
    }

    /** Cœur d'or pâle, au creux des pétales. */
    private void coeur(float r, float force) {
        for (int i = 0; i < 12; i++) {
            float a = Mth.TWO_PI * i / 12;
            float b = Mth.TWO_PI * (i + 1) / 12;
            d.point(0, 0, .2F, argb(BLANC, force));
            d.point(0, 0, .2F, argb(BLANC, force));
            d.point(r * cos(b), r * sin(b), .14F, argb(0xE6D3A8, force));
            d.point(r * cos(a), r * sin(a), .14F, argb(0xE6D3A8, force));
        }
    }

    /** Un rang de pétales. Fermés, ils se dressent et se rejoignent ; ouverts, ils s'étalent, pointes relevées. Tracés de l'arrière vers l'avant. */
    private void corolle(Vector3f centre, float[] g, float coeur, float echelle, float decalage, float o, float force, int lignes) {
        if (force <= 0) {
            return;
        }
        // vus par les yeux du joueur, les pétales restent bas pour ne pas boucher la vue
        float pente = premierePersonne ? .2F : 1;
        float base = pente * Mth.lerp(o, 62, g[3]) * Mth.DEG_TO_RAD;
        float pointe = pente * Mth.lerp(o, 122, g[4]) * Mth.DEG_TO_RAD;
        float x = centre.x;
        float y = centre.y;
        float z = centre.z;
        for (int k = 0; k < g[0]; k++) {
            int place = k % 2 == 0 ? k / 2 : -(k + 1) / 2;
            float a = Mth.TWO_PI * (place + decalage) / g[0] + Mth.HALF_PI;
            radial.set(cos(a), sin(a), 0);
            lateral.set(-sin(a), cos(a), 0);
            q.set(x, y, z + .012F * echelle * (k % 2)).fma(coeur, radial);
            formerPetale(g[1] * echelle, g[2] * echelle * Mth.lerp(o, .8F, 1), base, pointe, force, lignes);
            tracerPetale(lignes);
        }
    }

    private void formerPetale(float longueur, float largeur, float base, float pointe, float force, int lignes) {
        for (int i = 0; i <= lignes; i++) {
            float s = (float) i / lignes;
            float pente = Mth.lerp(puis(s, 1.4F), base, pointe);
            if (i > 0) {
                q.fma(longueur / lignes * cos(pente), radial);
                q.z += longueur / lignes * sin(pente);
            }
            n.set(radial).mul(-sin(pente)).add(0, 0, cos(pente));
            float demi = largeur * (.28F + .72F * lisse(s / .55F)) * (1 - puis(s, 3.2F));
            for (int j = 0; j < COLONNES.length; j++) {
                float w = COLONNES[j][0];
                petale[i][j].set(q).fma(w * demi, lateral).fma(.38F * w * w * demi, n);
                u.set(n).fma(-.8F * w, lateral).normalize();
                teintes[i][j] = teintePetale(petale[i][j], s, COLONNES[j][1], force);
            }
        }
    }

    /** Blanc à la lumière, gris violet dans les creux, une pointe d'or près du cœur ; {@link #u} est la normale. */
    private int teintePetale(Vector3f point, float s, float clarte, float force) {
        vue.set(d.camera).sub(point);
        boolean dessous = vue.dot(u) < 0;
        float jour = (.42F + .58F * Math.abs(u.dot(lumiere))) * (dessous ? .72F : 1) * (.62F + .38F * lisse(1.5F * s));
        int rgb = melange(1.15F * jour * clarte, GRIS_VIOLET, BLANC);
        return argb(melange(.55F * puis(1 - s, 3), rgb, OR_PALE), force);
    }

    private void tracerPetale(int lignes) {
        for (int i = 0; i < lignes; i++) {
            for (int j = 0; j + 1 < COLONNES.length; j++) {
                d.point(petale[i][j], teintes[i][j]);
                d.point(petale[i][j + 1], teintes[i][j + 1]);
                d.point(petale[i + 1][j + 1], teintes[i + 1][j + 1]);
                d.point(petale[i + 1][j], teintes[i + 1][j]);
            }
        }
    }

    /** Ombre portée du lotus, puis lumière au creux des pétales. */
    private void ombreLotus(float t, boolean fond) {
        float force = lisse((t - LOTUS) / .8F) * (1 - lisse((t - ONDE) / .7F));
        if (force <= 0) {
            return;
        }
        float r = Mth.lerp(ouverture(t, 0), 2, 7.4F);
        d.debut("lueur");
        if (fond) {
            d.plaque(p.set(.3F, .3F, SOL), u.set(r, 0, 0), v.set(0, r, 0), 0, 0, 1, 1, Dessin.ombre(0x35304E, .9F * force));
        }
        d.fin();
    }

    // ------------------------------------------------------------------ baptême céleste

    private static float colonne(float t) {
        return doux(t, COLONNE, 0, COLONNE + .9F, 1, ANNEAUX + 1.6F, 1, SILHOUETTE + .3F, 0);
    }

    /** Colonne douce : elle descend du ciel jusqu'au cœur du lotus, traversée de rayons qui dérivent lentement. */
    private void colonne(float t, boolean fond) {
        float force = colonne(t);
        if (force <= 0) {
            return;
        }
        float bas = Mth.lerp(lisse((t - COLONNE) / .8F), HAUT_COLONNE * .6F, .3F);
        d.debut("halo");
        if (!premierePersonne) {
            faisceau(0, 0, bas, 2.5F, teinte(fond, VIOLET_PALE, .42F * force));
            faisceau(0, 0, bas, 1.35F, teinte(fond, BLANC, .5F * force));
        }
        for (int k = premierePersonne ? 5 : 0; k < NB_RAYONS; k++) {
            float a = 2.4F * k + .12F * t;
            float r = .35F + .16F * k;
            float vif = force * (.45F + .3F * sin(.9F * t + 1.7F * k));
            faisceau(r * cos(a), r * sin(a), bas, .07F + .025F * (k % 3), teinte(fond, k % 3 == 0 ? OR_PALE : BLANC, vif));
        }
        d.fin();
        d.debut("lueur");
        float r = 2.2F * force;
        d.plaque(p.set(0, 0, .5F), u.set(r, 0, 0), v.set(0, r, 0), 0, 0, 1, 1, teinte(fond, OR_PALE, .5F * force * lisse((3 - bas) / 2)));
        d.fin();
    }

    /** Trait vertical du ciel jusqu'à {@code bas}, dont le pied se fond dans l'air tant qu'il n'a pas touché le lotus. */
    private void faisceau(float x, float y, float bas, float largeur, int c) {
        float fondu = Math.min(9, .4F + bas);
        faisceau[0].set(x, y, bas);
        faisceau[1].set(x, y, bas + fondu);
        faisceau[2].set(x, y, bas + fondu + 5);
        faisceau[3].set(x, y, HAUT_COLONNE);
        int eteint = c >>> 24 == 0xFF ? 0xFF000000 : c & 0xFFFFFF;
        d.ruban(faisceau, s -> largeur * (1 + .5F * s), s -> s == 0 ? eteint : c);
    }

    /** Poussières de lumière qui descendent dans la colonne. */
    private void poussieres(float t) {
        float force = colonne(t);
        if (force <= 0) {
            return;
        }
        for (Grain g : poussieres) {
            float vie = fract(t / g.duree + g.debut);
            float a = .5F * t + 6 * g.debut;
            p.set(g.place).rotateZ(.25F * sin(a)).add(0, 0, .3F + 6.5F * (1 - vie));
            grain(g.taille, g.rgb, force * lisse(5 * vie) * lisse(5 * (1 - vie)));
        }
    }

    /** Anneaux blancs qui descendent l'un après l'autre de la tête aux pieds ; le corps s'éclaire à leur passage. */
    private void anneaux(float t, boolean fond) {
        for (int k = 0; k < NB_ANNEAUX; k++) {
            float s = (t - ANNEAUX - ECART_ANNEAUX * k) / DUREE_ANNEAU;
            if (s <= 0 || s >= 1) {
                continue;
            }
            float force = lisse(s / .15F) * lisse((1 - s) / .18F) * (premierePersonne ? .3F : 1);
            float haut = 2.7F - 2.75F * s;
            float r = .95F + .3F * puis(Math.abs(2 * s - 1), 2);
            for (int i = 0; i <= COTES_ANNEAU; i++) {
                float a = Mth.TWO_PI * i / COTES_ANNEAU;
                cercle[i].set(r * cos(a), r * sin(a), haut + elevation(t));
            }
            d.debut("halo");
            d.ruban(cercle, x -> .16F, x -> teinte(fond, VIOLET_PALE, .55F * force));
            d.ruban(cercle, x -> .055F, x -> teinte(fond, BLANC, force));
            d.fin();
            float a = .7F * t + k;
            d.debut("runes_mille");
            sceau(p.set(0, 0, haut + elevation(t)), u.set(1.35F * r * cos(a), 1.35F * r * sin(a), 0),
                v.set(-1.35F * r * sin(a), 1.35F * r * cos(a), 0), fond, .8F * force);
            d.fin();
            eclatAnneau(haut + elevation(t), force * lisse((1.95F - haut) / .2F), fond);
        }
    }

    /** Bande de lumière sur le corps, à la hauteur de l'anneau qui passe. */
    private void eclatAnneau(float z, float force, boolean fond) {
        if (force <= 0 || premierePersonne) {
            return;
        }
        d.debut("lueur");
        p.set(d.camera).sub(0, 0, z).normalize(.45F).add(0, 0, z);
        d.plaque(p, u.set(d.ecranX).mul(.62F), v.set(d.ecranY).mul(.3F), 0, 0, 1, 1, teinte(fond, BLANC, .75F * force));
        d.fin();
    }

    // ------------------------------------------------------------------ silhouette du Dao

    private static float presenceGeant(float t) {
        return doux(t, SILHOUETTE, 0, SILHOUETTE + .9F, 1, ENVOL_PLUMES + .3F, .95F, ONDE + .2F, 0);
    }

    /** Passe un point du corps du joueur à la même place sur la silhouette. */
    private Vector3f surGeant(float t, Membre membre, float x, float y, float z, Vector3f sortie) {
        return corps.point(d, membre, x, y, z, sortie).sub(0, 0, elevation(t)).mul(GEANT).add(geant);
    }

    /** Robe et manches en volume, mains jointes ; l'arrière est caché par la profondeur pour ne pas voir à travers. */
    private void silhouette(float t) {
        float force = .9F * presenceGeant(t);
        if (force <= 0) {
            return;
        }
        for (int cote = -1; cote <= 1; cote += 2) {
            for (int i = 0; i < MANCHE.length; i++) {
                float[] m = MANCHE[i];
                surGeant(t, cote < 0 ? Membre.BRAS_DROIT : Membre.BRAS_GAUCHE, cote, m[0], 0, p).sub(0, 0, m[3]);
                coupe(manche[i], u.set(1, cote * .6F, 0).normalize().mul(m[1]), v.set(0, 0, m[2]), 1, 0);
            }
            volume(manche, force);
        }
        for (int i = 0; i < ROBE.length; i++) {
            float[] r = ROBE[i];
            p.set(geant).add(0, 0, r[0]);
            coupe(robe[i], u.set(r[1], 0, 0), v.set(0, r[2], 0), r[3], r[4]);
        }
        volume(robe, force);
        chignon(t, force);
    }

    private void chignon(float t, float force) {
        surGeant(t, Membre.TETE, 0, -8.3F, 1, vue);
        float[][] profil = {{0, .34F}, {.16F, .4F}, {.42F, .32F}, {.6F, .04F}};
        for (int i = 0; i < profil.length; i++) {
            p.set(vue).add(0, 0, profil[i][0]);
            coupe(chignon[i], u.set(profil[i][1], 0, 0), v.set(0, profil[i][1], 0), 1, 0);
        }
        volume(chignon, force);
    }

    /** Contour ovale centré en {@link #p}, creusé de plis réguliers. */
    private void coupe(Coupe c, Vector3f cote, Vector3f face, float opacite, float plis) {
        c.opacite = opacite;
        int nb = c.points.length;
        for (int i = 0; i < nb; i++) {
            float a = Mth.TWO_PI * i / nb;
            float pli = i % 2 == 0 ? 0 : 1;
            float r = 1 - plis * pli;
            c.points[i].set(p).fma(r * cos(a), cote).fma(r * sin(a), face);
            c.normales[i].set(cote).mul(cos(a) / cote.lengthSquared()).fma(sin(a) / face.lengthSquared(), face).normalize();
            c.creux[i] = 1 - 5 * plis * pli;
        }
    }

    /** Relie les coupes ; les faces tournées à l'opposé de la caméra ne sont pas tracées. */
    private void volume(Coupe[] coupes, float force) {
        for (int j = 0; j + 1 < coupes.length; j++) {
            Coupe a = coupes[j];
            Coupe b = coupes[j + 1];
            int nb = a.points.length;
            for (int i = 0; i < nb; i++) {
                int k = (i + 1) % nb;
                vue.set(d.camera).sub(a.points[i]);
                if (vue.dot(a.normales[i]) > 0 || vue.dot(a.normales[k]) > 0) {
                    sommet(a, i, force);
                    sommet(a, k, force);
                    sommet(b, k, force);
                    sommet(b, i, force);
                }
            }
        }
    }

    private void sommet(Coupe c, int i, float force) {
        vue.set(d.camera).sub(c.points[i]).normalize();
        float bord = puis(1 - Math.abs(vue.dot(c.normales[i])), 2);
        float jour = (.05F + puis(.5F + .5F * c.normales[i].dot(lumiere), 1.4F)) * c.creux[i];
        d.point(c.points[i], argb(melange(jour + .7F * bord, GRIS_VIOLET, BLANC), force * c.opacite));
    }

    /** Tête de la silhouette, à l'image du joueur, pâle comme le marbre, une marque de lumière au front. */
    private void visage(float t) {
        float force = presenceGeant(t);
        if (force <= 0) {
            return;
        }
        Dessin.translucide();
        RenderSystem.depthMask(true);
        p.set(geant).sub(0, 0, GEANT * elevation(t));
        cacherSousRobe(true);
        corps.silhouette(d, p, GEANT, false, argb(VIOLET_PALE, force));
        corps.silhouette(d, p, GEANT, false, argb(ARGENT, force));
        RenderSystem.depthMask(false);
        corps.silhouette(d, p, GEANT, true, argb(BLANC, force));
        corps.silhouette(d, p, GEANT, false, argb(BLANC, .85F * force));
        cacherSousRobe(false);
        Dessin.additif();
        d.debut("lueur");
        surGeant(t, Membre.TETE, 0, -6, -4.4F, p);
        d.lueur(p.x, p.y, p.z, .3F, argb(OR_PALE, force));
        d.fin();
    }

    /** Ne garde que la tête du modèle : la robe remplace le reste. */
    private void cacherSousRobe(boolean cache) {
        PlayerModel<?> m = corps.modele;
        for (ModelPart piece : new ModelPart[] {m.body, m.jacket, m.rightArm, m.rightSleeve, m.leftArm, m.leftSleeve, m.rightLeg, m.rightPants,
            m.leftLeg, m.leftPants}) {
            piece.skipDraw = cache;
        }
    }

    /** Auréole de la silhouette : disque pâle, cercles et couronne de caractères derrière sa tête. */
    private void aureole(float t, boolean fond) {
        float force = presenceGeant(t);
        if (force <= 0) {
            return;
        }
        float r = 2.05F * (.7F + .3F * lisse((t - SILHOUETTE) / 1.2F));
        surGeant(t, Membre.TETE, 0, -4, 0, vue).add(0, .75F, 0);
        d.debut("lueur");
        d.lueur(vue.x, vue.y + .4F, vue.z - 1.6F, 4.6F, teinte(fond, VIOLET_PALE, .55F * force));
        d.lueur(vue.x, vue.y + .1F, vue.z, 1.5F * r, teinte(fond, OR_PALE, .75F * force));
        d.fin();
        d.debut("halo");
        cercleVertical(vue, .72F * r, .07F, teinte(fond, BLANC, force));
        cercleVertical(vue, r, .045F, teinte(fond, BLANC, .9F * force));
        d.fin();
        float a = .15F * t;
        d.debut("runes_mille");
        sceau(vue, u.set(r * cos(a), 0, r * sin(a)), v.set(-r * sin(a), 0, r * cos(a)), fond, force);
        d.fin();
        d.debut("dao_rayons");
        sceau(vue, u.mul(1.3F), v.mul(1.3F), fond, force);
        d.fin();
    }

    private void cercleVertical(Vector3f centre, float r, float largeur, int c) {
        for (int i = 0; i <= COTES_ANNEAU; i++) {
            float a = Mth.TWO_PI * i / COTES_ANNEAU;
            cercle[i].set(centre).add(r * cos(a), 0, r * sin(a));
        }
        d.ruban(cercle, s -> largeur, s -> c);
    }

    // ------------------------------------------------------------------ ailes

    /** Deux ailes de lumière au dos du joueur : trois rangs de plumes, ouverts en éventail puis dispersés. */
    private void ailes(float t) {
        if (premierePersonne || t <= AILES || t >= ENVOL_PLUMES + 1.5F) {
            return;
        }
        float s = (t - AILES) / 1.15F;
        float ouvert = lisse(s) + .07F * sin(Mth.PI * borne(s - .75F)) - .05F * sin(2.3F * (t - AILES - 1)) * lisse(s - 1);
        float force = lisse((t - AILES) / .4F);
        for (int cote = -1; cote <= 1; cote += 2) {
            placerOs(t, cote, ouvert);
            for (int rang = 0; rang < PLUMES.length; rang++) {
                for (int k = 0; k < PLUMES[rang][0]; k++) {
                    plume(t, cote, rang, k, ouvert, force);
                }
            }
        }
    }

    private void placerOs(float t, int cote, float ouvert) {
        corps.point(d, Membre.TORSE, cote * 1.8F, 2, 2.6F, os[0]);
        for (int i = 0; i < OS.length; i++) {
            float a = Mth.lerp(ouvert, OS[i][0], OS[i][1]) * Mth.DEG_TO_RAD;
            float l = OS[i][2] * Mth.lerp(ouvert, .55F, 1);
            os[i + 1].set(os[i]).add(cote * l * cos(a), .14F * l, l * sin(a));
        }
    }

    /** Plume attachée à la place {@code b} de l'os (0 : épaule, 1 : bout de l'aile), orientée en éventail. */
    private void plume(float t, int cote, int rang, int k, float ouvert, float force) {
        float[] g = PLUMES[rang];
        float b = (k + .5F) / g[0];
        float alea = hasardPlumes[(17 * rang + 5 * k) % hasardPlumes.length];
        int i = Math.min(2, (int) (3 * b));
        p.set(os[i]).lerp(os[i + 1], 3 * b - i);
        p.y += .05F - .03F * rang;
        float angle = Mth.lerp(ouvert, -92 + 8 * b, Mth.lerp(puis(b, 1.7F), -104, 2 + 10 * rang)) + 2.5F * alea;
        float depart = borne((t - ENVOL_PLUMES - .3F * (1 - b) - .12F * (1 + alea)) / .85F);
        if (depart >= 1) {
            return;
        }
        p.add(cote * depart * (.5F + .5F * b), .3F * depart, .35F * depart - .8F * depart * depart + .25F * alea * depart);
        angle += 70 * alea * depart;
        float longueur = g[1] * (rang == 0 ? .72F + .38F * sin(Mth.PI * puis(b, 1.2F) * .8F) : 1) * Mth.lerp(ouvert, .8F, 1);
        tracerPlume(cote, angle, longueur, g[2], force * (1 - lisse(depart)) * (.68F + .1F * rang));
    }

    /** Une plume : rachis gris violet, barbes blanches, bout arrondi et légère courbure. */
    private void tracerPlume(int cote, float angle, float longueur, float largeur, float force) {
        for (int i = 0; i <= SEGMENTS_PLUME; i++) {
            float s = (float) i / SEGMENTS_PLUME;
            float a = (angle - 14 * s) * Mth.DEG_TO_RAD;
            if (i > 0) {
                p.add(cote * longueur / SEGMENTS_PLUME * cos(a), 0, longueur / SEGMENTS_PLUME * sin(a));
            }
            float demi = largeur * (.45F + .55F * lisse(2.5F * s)) * Mth.sqrt(Math.max(0, 1 - puis(s, 5)));
            petale[i][0].set(p).add(-cote * demi * sin(a), 0, demi * cos(a));
            petale[i][1].set(p);
            petale[i][2].set(p).add(cote * demi * sin(a), 0, -demi * cos(a));
            float base = lisse(1.6F * s);
            teintes[i][0] = argb(BLANC, force);
            teintes[i][1] = argb(melange(base, GRIS_VIOLET, ARGENT), force);
            teintes[i][2] = argb(melange(.6F * base, GRIS_VIOLET, VIOLET_PALE), force * .8F);
        }
        for (int i = 0; i < SEGMENTS_PLUME; i++) {
            for (int j = 0; j < 2; j++) {
                d.point(petale[i][j], teintes[i][j]);
                d.point(petale[i][j + 1], teintes[i][j + 1]);
                d.point(petale[i + 1][j + 1], teintes[i + 1][j + 1]);
                d.point(petale[i + 1][j], teintes[i + 1][j]);
            }
        }
    }

    // ------------------------------------------------------------------ ascension

    /** Onde blanche : anneau au sol et rideau bas de lumière, suivis d'un second front plus discret. */
    private void onde(float t, boolean fond) {
        d.debutCouleur();
        front((t - ONDE) / DUREE_ONDE, 1, true, fond);
        front((t - ONDE - .28F) / DUREE_ONDE, .5F, false, fond);
        d.fin();
    }

    private void front(float s, float part, boolean rideau, boolean fond) {
        if (s <= 0 || s >= 1) {
            return;
        }
        float r = RAYON_ONDE * (1 - puis(1 - s, 1.8F));
        float force = part * lisse(s / .06F) * (1 - puis(s, 1.5F));
        for (int i = 0; i < COTES_ONDE; i++) {
            float a0 = Mth.TWO_PI * i / COTES_ONDE;
            float a1 = Mth.TWO_PI * (i + 1) / COTES_ONDE;
            bande(a0, a1, .55F * r, SOL * 2, VIOLET_PALE, 0, r, SOL * 2, BLANC, .9F * force, fond);
            if (rideau) {
                bande(a0, a1, r, SOL * 2, BLANC, .8F * force, r + .1F, .55F, ARGENT, .5F * force, fond);
                bande(a0, a1, r + .1F, .55F, ARGENT, .5F * force, r + .35F, 1.9F, VIOLET_PALE, 0, fond);
            }
        }
    }

    private void bande(float a0, float a1, float r0, float z0, int c0, float f0, float r1, float z1, int c1, float f1, boolean fond) {
        pointOnde(a0, r0, z0, c0, f0, fond);
        pointOnde(a1, r0, z0, c0, f0, fond);
        pointOnde(a1, r1, z1, c1, f1, fond);
        pointOnde(a0, r1, z1, c1, f1, fond);
    }

    private void pointOnde(float a, float r, float z, int rgb, float force, boolean fond) {
        p.set(r * cos(a), r * sin(a), z);
        d.point(p, teinte(fond, rgb, force * recul(p, 1, 2.8F)));
    }

    private void lueurOnde(float t, boolean fond) {
        float force = lin(t, ONDE - .05F, 0, ONDE + .08F, 1, ONDE + .35F, .6F, ONDE + .9F, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        float souffle = puis(borne((t - ONDE) / .8F), .5F);
        d.debut("lueur");
        halo(0, 0, elevation(t) + 1.1F, -.4F, 2 + 4.5F * souffle, teinte(fond, VIOLET_PALE, .65F * force));
        halo(0, 0, elevation(t) + 1.1F, -.3F, 1 + 2 * souffle, teinte(fond, BLANC, .85F * force));
        d.fin();
    }

    private void eclats(float t) {
        for (Grain g : eclats) {
            float s = (t - ONDE - g.debut) / g.duree;
            if (s <= 0 || s >= 1) {
                continue;
            }
            p.set(g.place).mul(.1F + 1 - puis(1 - s, 2.5F)).add(0, 0, ELEVATION + 1.1F - .8F * s * s);
            p.z = Math.max(.05F, p.z);
            grain(g.taille, g.rgb, 1 - lisse((s - .4F) / .6F));
        }
    }

    /** Petit lotus finement dessiné au-dessus de la tête ; ses rangs s'effacent quand il se défait en grains. */
    private void petitLotus(float t) {
        if (premierePersonne || t <= PETIT_LOTUS || t >= DISSOLUTION + .6F) {
            return;
        }
        float taille = .125F * lisse((t - PETIT_LOTUS) / .5F);
        for (int rang = 0; rang < RANGS.length; rang++) {
            float o = .95F * lisse((t - PETIT_LOTUS - .08F - .1F * rang) / .6F);
            float force = lisse((t - PETIT_LOTUS) / .3F) * (1 - lisse((t - DISSOLUTION - .08F * rang) / .4F));
            corolle(p.set(couronne), RANGS[rang], .03F, taille, .5F * rang + .25F * t, o, force, LIGNES - 1);
        }
    }

    private void lueurPetitLotus(float t, boolean fond) {
        float force = doux(t, PETIT_LOTUS, 0, PETIT_LOTUS + .6F, 1, DISSOLUTION + .2F, 1, DISSOLUTION + .7F, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        d.debut("lueur");
        halo(couronne.x, couronne.y, couronne.z + .15F, -.4F, 1.25F, teinte(fond, VIOLET_PALE, .7F * force));
        halo(couronne.x, couronne.y, couronne.z + .15F, -.35F, .7F, teinte(fond, BLANC, .8F * force));
        d.fin();
    }

    /** Les grains du lotus s'élèvent un peu, tournent autour de la tête, puis plongent dans la poitrine. */
    private void grainsLotus(float t) {
        if (premierePersonne || t <= DISSOLUTION || t >= FIN) {
            return;
        }
        corps.point(d, Membre.TORSE, 0, 4, -1, q);
        for (Grain g : grainsLotus) {
            float s = (t - DISSOLUTION - g.debut) / g.duree;
            if (s <= 0 || s >= 1) {
                continue;
            }
            float chute = s * s * (1.6F - .6F * s);
            float large = 1 + 2.6F * sin(Mth.PI * puis(s, .8F));
            p.set(g.place).mul(large, large, 1).rotateZ(3.2F * s);
            p.x *= 1 - chute;
            p.y = p.y * (1 - chute) + chute * q.y - .5F * sin(Mth.PI * s);
            p.z = Mth.lerp(chute, couronne.z + g.place.z + .18F * sin(Mth.PI * s), q.z);
            grain(g.taille, g.rgb, lisse(s / .12F) * lisse((1 - s) / .1F));
        }
    }

    /** Yeux blancs et brillants, qui s'éteignent doucement pendant l'aura. */
    private void yeux(float t, boolean fond) {
        float force = doux(t, YEUX, 0, YEUX + .35F, 1, FIN + .3F, .9F, DUREE - .3F, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        d.debutCouleur();
        for (int cote = -1; cote <= 1; cote += 2) {
            for (int i = 0; i < 4; i++) {
                corps.point(d, Membre.TETE, 2 * cote + (i == 0 || i == 3 ? -1 : 1), i < 2 ? -3 : -4, -4.65F, p);
                d.point(p, teinte(fond, BLANC, force));
            }
        }
        d.fin();
        float vif = force * (.85F + .15F * sin(3 * t));
        d.debut("lueur");
        for (int cote = -1; cote <= 1; cote += 2) {
            corps.point(d, Membre.TETE, 2 * cote, -3.5F, -4.9F, p);
            d.lueur(p.x, p.y, p.z, .16F, teinte(fond, VIOLET_PALE, .75F * vif));
            d.plaque(p, u.set(d.ecranX).mul(.24F), v.set(d.ecranY).mul(.028F), 0, 0, 1, 1, teinte(fond, BLANC, vif));
        }
        d.fin();
    }

    // ------------------------------------------------------------------ aura de Mahayana

    /** Fin nimbe derrière la tête, signe du nouveau royaume, et éclat du cœur quand le lotus y entre. */
    private void nimbe(float t, boolean fond) {
        if (premierePersonne) {
            return;
        }
        float force = doux(t, FIN - .8F, 0, FIN, 1, DUREE - 1, .8F, DUREE - .05F, 0);
        if (force > 0) {
            corps.point(d, Membre.TETE, 0, -4, 6, vue);
            d.debut("lueur");
            d.lueur(vue.x, vue.y, vue.z, .95F, teinte(fond, OR_PALE, .4F * force));
            d.fin();
            d.debut("halo");
            cercleVertical(vue, .52F, .022F, teinte(fond, BLANC, .95F * force));
            d.fin();
            float r = .72F;
            float a = .2F * t;
            d.debut("dao_rayons");
            sceau(vue, u.set(r * cos(a), 0, r * sin(a)), v.set(-r * sin(a), 0, r * cos(a)), fond, .9F * force);
            d.fin();
        }
        float recu = lin(t, DISSOLUTION + .5F, 0, FIN - .3F, .8F, FIN + .6F, 0);
        corps.point(d, Membre.TORSE, 0, 4, -4, p);
        d.debut("lueur");
        d.lueur(p.x, p.y, p.z, .55F, teinte(fond, BLANC, recu));
        d.fin();
    }

    /** Petits éclats d'argent qui montent autour du joueur dans l'aura finale. */
    private void braises(float t) {
        float force = doux(t, FIN - .8F, 0, FIN, .9F, DUREE - .05F, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        for (int k = 0; k < NB_BRAISES; k++) {
            float vie = fract(.2F * t + k * .618F);
            float a = 2.4F * k + .5F * t;
            float r = .65F + .3F * sin(1.7F * k);
            p.set(r * cos(a), r * sin(a), 2.2F * vie);
            grain(.04F, k % 4 == 0 ? OR_PALE : k % 4 == 1 ? VIOLET_PALE : BLANC, force * sin(Mth.PI * vie));
        }
    }

    private void grain(float taille, int rgb, float force) {
        d.pixel(p.x, p.y, p.z, taille * Math.min(1, p.distance(d.camera) / 3), 1, argb(rgb, force * recul(p, .7F, 1.4F)));
    }
}
