package net.ctd.ctdmod.client.vfx;

import static net.ctd.ctdmod.client.vfx.Courbe.borne;
import static net.ctd.ctdmod.client.vfx.Courbe.cos;
import static net.ctd.ctdmod.client.vfx.Courbe.doux;
import static net.ctd.ctdmod.client.vfx.Courbe.lin;
import static net.ctd.ctdmod.client.vfx.Courbe.lisse;
import static net.ctd.ctdmod.client.vfx.Courbe.puis;
import static net.ctd.ctdmod.client.vfx.Courbe.sin;
import static net.ctd.ctdmod.client.vfx.Dessin.argb;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.ctd.ctdmod.client.vfx.Corps.Membre;
import net.ctd.ctdmod.tribulation.Transition;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector3f;

/**
 * Transition vers le royaume 12 : Dao Integration. Le corps cesse d'être une chose solide : il pâlit, ses bras partent en
 * cendre lumineuse, puis il n'est plus qu'un nuage de fragments à son image, que des anneaux traversent. Un grand cercle
 * à l'encre de lumière se trace derrière lui et les fragments reprennent leur place. Il s'efface enfin presque tout à fait,
 * et réapparaît dans un souffle blanc.
 */
final class PerceeIntegration extends Percee {

    private static final int BLANC = 0xFFFFFF;
    private static final int CYAN_PALE = 0xC8F2FF;
    private static final int CYAN = 0x9CE4FA;
    private static final int BLEU = 0x5AAAD8;
    private static final int PEAU_PALE = 0xFFE6D2;
    private static final int OR_PALE = 0xFFE9B0;
    private static final int NUIT = 0x0E2C48;
    /** Teinte qui, tracée {@link #PASSES_RUNE} fois sur les runes dorées, les rend blanc cyan. */
    private static final int CORRECTION_RUNE = 0x4870FF;
    private static final int PASSES_RUNE = 3;

    private static final float DUREE = Transition.duree(12);
    private static final float FIN = DUREE - AURA;
    /** Débuts, en secondes. */
    private static final float SOUFFLE = .35F;
    private static final float LUMIERE = 2.1F;
    private static final float FRAGMENTS = 2.6F;
    private static final float SYMBOLE = 4.7F;
    private static final float RETOUR = 5;
    private static final float ONDE = 6.35F;
    private static final float EFFACEMENT = 7.15F;
    private static final float EXPLOSION = 9.1F;

    /** Le corps n'est plus tracé quand le nuage de fragments le remplace. */
    private static final float DEBUT_NUAGE = 3;
    private static final float FIN_NUAGE = 5.5F;
    /** En dessous, Minecraft ne trace plus le joueur. */
    private static final float OPACITE_MIN = .13F;
    private static final float ELEVATION = .34F;
    /** Taille de la silhouette spirituelle, au centre du nuage. */
    private static final float ECHELLE_ESPRIT = .84F;

    private static final float SYMBOLE_Y = 2.5F;
    private static final float SYMBOLE_Z = 2.8F;
    private static final float RAYON_SYMBOLE = 4.1F;
    private static final float RAYON_ONDE = 13;
    private static final float DUREE_ONDE = 1.7F;
    private static final float DUREE_ANNEAU = 1.5F;

    private static final int NB_FRAGMENTS = 760;
    private static final int NB_CENDRES = 170;
    private static final int NB_SOUFFLE = 60;
    private static final int NB_ECLATS = 120;
    private static final int NB_FLOCONS = 80;
    private static final int NB_CARACTERES = 8;
    private static final int COTES_ANNEAU = 56;
    private static final int COTES_VOILE = 32;
    private static final int COTES_ONDE = 40;
    private static final int RANGS_ONDE = 5;
    private static final int POINTS_TRAIT = 50;
    private static final int POINTS_ROSACE = 150;
    private static final int POINTS_CERCLE = 44;

    /** Volume des membres en pixels du modèle, depuis l'articulation : x, y et z du coin, puis largeur, hauteur, épaisseur. */
    private static final int[][] VOLUMES = {{-4, -8, -4, 8, 8, 8}, {-4, 0, -2, 8, 12, 4}, {-3, -2, -2, 4, 12, 4}, {-1, -2, -2, 4, 12, 4},
        {-2, 0, -2, 4, 12, 4}, {-2, 0, -2, 4, 12, 4}};

    /** Lignes de lumière qui courent sur le corps : rang du membre, puis x, y, z. */
    private static final float[][][] LIGNES = {
        {{2, -1, 10.4F, -2.3F}, {2, -1, 5, -2.3F}, {2, -1, 0, -2.3F}, {1, 0, 3, -2.3F}, {3, 1, 0, -2.3F}, {3, 1, 5, -2.3F}, {3, 1, 10.4F, -2.3F}},
        {{0, 0, -8, -4.3F}, {0, 0, -3, -4.3F}, {1, 0, 1, -2.3F}, {1, -1, 7, -2.3F}, {4, 0, 0, -2.3F}, {4, 0, 6, -2.3F}, {4, 0, 12, -2.3F}},
        {{0, 1, -8, -4.3F}, {0, 1, -3, -4.3F}, {1, 1, 1, -2.3F}, {1, 2, 7, -2.3F}, {5, 0, 0, -2.3F}, {5, 0, 6, -2.3F}, {5, 0, 12, -2.3F}},
        {{2, -2.6F, 9, -2.3F}, {2, -2.4F, 2, -2.3F}, {1, -3, 2, -2.3F}, {1, -1, 8, -2.3F}, {5, -1, 2, -2.3F}, {5, 1, 7, -2.3F}, {5, 1, 12, -2.3F}},
        {{3, 2.6F, 9, -2.3F}, {3, 2.4F, 2, -2.3F}, {1, 3, 3, -2.3F}, {1, 0, 9, -2.3F}, {4, 1, 2, -2.3F}, {4, -1, 7, -2.3F}, {4, -1, 12, -2.3F}}};
    private static final int POINTS_LIGNE = 25;

    /** Anneaux : instant, trajet du centre (de, vers), rayon et inclinaison (autour de x, puis de y). */
    private static final float[][] ANNEAUX = {{3.1F, 0, 0, 3.4F, 0, 0, -.1F, .62F, .12F, .1F},
        {3.65F, -2.6F, 0, 1.5F, 2.6F, 0, 1.2F, .95F, .25F, 1.15F},
        {4.15F, 0, 0, -.1F, 0, 0, 3.4F, .78F, -.15F, -.12F}, {4.6F, 2.6F, 0, 1.3F, -2.6F, 0, 1.6F, .8F, -.3F, -1.1F}};

    /** Brins du pinceau : écart au rayon, largeur, longueur du trait (de 0 à 1), éclat. */
    private static final float[][] BRINS = {{0, .2F, 1, .9F}, {.09F, .11F, .93F, .7F}, {-.1F, .13F, .97F, .7F}, {.17F, .08F, .82F, .6F},
        {-.18F, .09F, .88F, .6F}, {.25F, .05F, .66F, .5F}, {-.26F, .05F, .7F, .5F}};
    /** Demi-ouverture du cercle, en bas, là où il sort du sol. */
    private static final float OUVERTURE = .62F;

    private static final Map<Integer, Son> SONS = Map.of(
        6, new Son(SoundEvents.AMETHYST_BLOCK_RESONATE, .7F, 1.3F),
        Math.round(LUMIERE * 20), new Son(SoundEvents.SOUL_ESCAPE.value(), .8F, 1.1F),
        Math.round(FRAGMENTS * 20) + 8, new Son(SoundEvents.AMETHYST_BLOCK_CHIME, .9F, .7F),
        Math.round(SYMBOLE * 20), new Son(SoundEvents.ILLUSIONER_PREPARE_MIRROR, .5F, 1.4F),
        Math.round(ONDE * 20), new Son(SoundEvents.BELL_RESONATE, .6F, 1.4F),
        Math.round(EFFACEMENT * 20), new Son(SoundEvents.BEACON_DEACTIVATE, .4F, 1.7F),
        Math.round(EXPLOSION * 20), new Son(SoundEvents.ILLUSIONER_MIRROR_MOVE, .8F, 1.3F),
        Math.round(FIN * 20) + 8, new Son(SoundEvents.AMETHYST_CLUSTER_STEP, .7F, .8F));

    /**
     * Fragment du corps : sa place exacte sur un pixel de la peau, et ses mouvements.
     *
     * @param portee distance à laquelle il s'écarte dans le nuage
     * @param elan   trajet pendant l'explosion
     */
    private record Fragment(Membre membre, Vector3f place, Vector3f normale, int rgb, float depart, float retour, float portee, float phase,
        Vector3f elan) {
    }

    /** Grain de cendre qui quitte un pixel de la peau. */
    private record Cendre(Membre membre, Vector3f place, float debut, float duree, Vector3f derive, float taille, int rgb) {
    }

    /** Point lumineux libre : direction ou place, taille, phase. */
    private record Grain(Vector3f place, float taille, float phase, int rgb) {
    }

    private final Fragment[] fragments = new Fragment[NB_FRAGMENTS];
    private final Cendre[] cendres = new Cendre[NB_CENDRES];
    private final Grain[] eclats = new Grain[NB_ECLATS];
    private final Grain[] flocons = new Grain[NB_FLOCONS];
    private final Vector3f[] ligne = vecteurs(POINTS_LIGNE);
    private final Vector3f[] cles = vecteurs(LIGNES[0].length);
    private final Vector3f[] cercle = vecteurs(COTES_ANNEAU + 1);
    private final Vector3f p = new Vector3f();
    private final Vector3f q = new Vector3f();
    private final Vector3f n = new Vector3f();
    private final Vector3f u = new Vector3f();
    private final Vector3f v = new Vector3f();
    private final Vector3f decalage = new Vector3f();
    /** Centre de l'onde, et direction de la caméra vue de là. */
    private final Vector3f centre = new Vector3f();
    private final Vector3f axe = new Vector3f();

    PerceeIntegration(Player joueur, long graine) {
        super(joueur, graine);
        List<Vector3f[]> pixels = new ArrayList<>();
        List<Membre> membres = new ArrayList<>();
        for (Membre membre : Membre.values()) {
            pixels(membre, pixels, membres);
        }
        List<Integer> ordre = new ArrayList<>();
        for (int i = 0; i < pixels.size(); i++) {
            ordre.add(i);
        }
        Collections.shuffle(ordre, hasard);
        for (int i = 0; i < NB_FRAGMENTS; i++) {
            int k = ordre.get(i);
            fragments[i] = fragment(membres.get(k), pixels.get(k)[0], pixels.get(k)[1]);
        }
        for (int i = 0; i < NB_CENDRES; i++) {
            cendres[i] = cendre(i < NB_SOUFFLE, pixels, membres);
        }
        for (int i = 0; i < NB_ECLATS; i++) {
            eclats[i] = new Grain(direction().mul(entre(2.5F, 7)), entre(.04F, .1F), entre(0, 1),
                i % 6 == 0 ? OR_PALE : i % 3 == 0 ? CYAN_PALE : BLANC);
        }
        for (int i = 0; i < NB_FLOCONS; i++) {
            flocons[i] = new Grain(new Vector3f(entre(.5F, 1.35F), entre(0, Mth.TWO_PI), entre(.05F, 2.3F)), entre(.03F, .07F),
                entre(0, Mth.TWO_PI), i % 7 == 0 ? OR_PALE : i % 2 == 0 ? CYAN_PALE : BLANC);
        }
    }

    /** Ajoute le centre et la normale de chaque pixel de la surface d'un membre. */
    private static void pixels(Membre membre, List<Vector3f[]> pixels, List<Membre> membres) {
        int[] b = VOLUMES[membre.ordinal()];
        for (int axe = 0; axe < 3; axe++) {
            int a1 = (axe + 1) % 3;
            int a2 = (axe + 2) % 3;
            for (int i = 0; i < b[3 + a1]; i++) {
                for (int j = 0; j < b[3 + a2]; j++) {
                    for (int cote = 0; cote < 2; cote++) {
                        Vector3f place = new Vector3f();
                        place.setComponent(axe, b[axe] + cote * b[3 + axe]);
                        place.setComponent(a1, b[a1] + i + .5F);
                        place.setComponent(a2, b[a2] + j + .5F);
                        pixels.add(new Vector3f[] {place, new Vector3f().setComponent(axe, 2 * cote - 1)});
                        membres.add(membre);
                    }
                }
            }
        }
    }

    private Fragment fragment(Membre membre, Vector3f place, Vector3f normale) {
        boolean tronc = membre == Membre.TORSE || membre == Membre.TETE;
        // Les extrémités partent d'abord et reviennent les dernières.
        float bout = membre == Membre.TETE ? .55F : tronc ? .1F : .2F + .8F * (place.y + 2) / 14;
        float portee = hasard.nextInt(12) == 0 ? entre(.3F, .7F) : .02F + .15F * puis(hasard.nextFloat(), 2.2F);
        Vector3f elan = direction().mul(entre(1.6F, 4.6F));
        elan.z = Math.abs(elan.z) * .8F + .1F;
        return new Fragment(membre, place, normale, teinteFace(membre, normale), FRAGMENTS + .75F * (1 - bout) + entre(0, .25F),
            RETOUR + .55F * bout + entre(0, .3F), portee, entre(0, Mth.TWO_PI), elan);
    }

    /** Clair devant et dessus, bleuté sur les côtés et le dos : le volume du corps reste lisible. */
    private int teinteFace(Membre membre, Vector3f normale) {
        boolean clair = normale.z < 0 || normale.y < 0;
        if (!clair) {
            return normale.x != 0 ? CYAN : BLEU;
        }
        boolean peau = membre == Membre.TETE || membre == Membre.BRAS_DROIT || membre == Membre.BRAS_GAUCHE;
        return peau && hasard.nextInt(4) > 0 ? PEAU_PALE : hasard.nextInt(3) == 0 ? CYAN_PALE : BLANC;
    }

    /** Un premier souffle part de tout le corps, puis les bras se défont, des mains vers les épaules. */
    private Cendre cendre(boolean souffle, List<Vector3f[]> pixels, List<Membre> membres) {
        int k;
        do {
            k = hasard.nextInt(pixels.size());
        } while (!souffle && membres.get(k) != Membre.BRAS_DROIT && membres.get(k) != Membre.BRAS_GAUCHE);
        Vector3f place = pixels.get(k)[0];
        float debut = souffle ? SOUFFLE + entre(0, .3F) : .7F + 1.1F * (10 - place.y) / 12 + entre(0, 1);
        float cote = membres.get(k) == Membre.BRAS_DROIT ? -1 : membres.get(k) == Membre.BRAS_GAUCHE ? 1 : entre(-1, 1);
        Vector3f derive = new Vector3f(cote * entre(.1F, .7F), entre(-.35F, .35F), entre(.35F, 1.3F));
        return new Cendre(membres.get(k), place, debut, entre(1.1F, 1.9F), derive, entre(.03F, .06F), hasard.nextInt(5) < 2 ? CYAN : BLANC);
    }

    private Vector3f direction() {
        float z = entre(-1, 1);
        float a = entre(0, Mth.TWO_PI);
        float r = Mth.sqrt(1 - z * z);
        return new Vector3f(r * cos(a), r * sin(a), z);
    }

    private static Vector3f[] vecteurs(int n) {
        Vector3f[] sortie = new Vector3f[n];
        for (int i = 0; i < n; i++) {
            sortie[i] = new Vector3f();
        }
        return sortie;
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

    /** Près du corps qui se défait, recul devant le cercle, puis approche pendant l'effacement. */
    @Override
    Cadre cadre(float t) {
        float lacet = doux(t, 0, 0, 2.2F, -22, 4.6F, 16, 6.6F, 6, 8.6F, -14, FIN, 0);
        float tangage = doux(t, 0, 8, 2.2F, 4, 4.4F, 6, 5.8F, 1, 7, 1, 8.6F, 5, FIN, 6);
        float distance = doux(t, 0, 4, 2, 3, 3.4F, 2.9F, 4.5F, 3.3F, 5.9F, 5.3F, 7, 5.2F, 8.7F, 3.5F, FIN, 3.1F);
        float hauteur = doux(t, 0, 1.1F, 2, 1.15F, 4.5F, 1.1F, 5.9F, 1.95F, 7, 1.9F, 8.7F, 1.1F, FIN, 1.1F);
        return new Cadre(lacet, tangage, distance, hauteur + elevation(t));
    }

    @Override
    float elevation(float t) {
        return doux(t, .9F, 0, 2.6F, ELEVATION, FIN + .8F, ELEVATION, DUREE - .1F, 0)
            + .035F * sin(1.6F * t) * doux(t, 2, 0, 3, 1, FIN, 1, FIN + 1.4F, 0);
    }

    /** Bras ouverts et visage levé ; à la fin, la main droite tendue, qu'il regarde. */
    @Override
    void poser(PlayerModel<?> m, float t) {
        float ouvert = doux(t, .3F, 0, 1.9F, 1, FIN - .7F, 1, FIN + .1F, 0);
        float main = doux(t, FIN - .7F, 0, FIN + .1F, 1, DUREE - .7F, 1, DUREE, 0);
        float force = ouvert + main;
        float souffle = .05F * sin(1.6F * t + .8F) * ouvert;
        m.head.xRot = Mth.lerp(force, m.head.xRot, -.24F * ouvert + .3F * main);
        m.head.yRot = Mth.lerp(force, m.head.yRot, .55F * main);
        m.rightArm.xRot = Mth.lerp(force, m.rightArm.xRot, -.22F * ouvert - 1.18F * main);
        m.rightArm.yRot = Mth.lerp(force, m.rightArm.yRot, .35F * ouvert + .75F * main);
        m.rightArm.zRot = Mth.lerp(force, m.rightArm.zRot, (.82F + souffle) * ouvert);
        m.leftArm.xRot = Mth.lerp(force, m.leftArm.xRot, -.22F * ouvert + .06F * main);
        m.leftArm.yRot = Mth.lerp(force, m.leftArm.yRot, -.35F * ouvert);
        m.leftArm.zRot = Mth.lerp(force, m.leftArm.zRot, -(.82F + souffle) * ouvert - .16F * main);
        m.rightLeg.xRot = Mth.lerp(force, m.rightLeg.xRot, .1F * ouvert);
        m.leftLeg.xRot = Mth.lerp(force, m.leftLeg.xRot, -.04F * ouvert);
        m.rightLeg.zRot = Mth.lerp(force, m.rightLeg.zRot, .05F * force);
        m.leftLeg.zRot = Mth.lerp(force, m.leftLeg.zRot, -.05F * force);
    }

    @Override
    float opacite(float t) {
        return doux(t, SOUFFLE + .15F, 1, 1.9F, .5F, DEBUT_NUAGE, OPACITE_MIN, FIN_NUAGE, OPACITE_MIN, 6.9F, 1, EFFACEMENT, 1,
            EFFACEMENT + .7F, OPACITE_MIN, EXPLOSION + .1F, OPACITE_MIN, EXPLOSION + .9F, .66F, FIN + .9F, .7F, DUREE - .5F, 1);
    }

    @Override
    boolean visible(float t) {
        return t < DEBUT_NUAGE || t > FIN_NUAGE;
    }

    @Override
    int brume(float t) {
        return argb(0x4C7498, .6F * voileNuit(t));
    }

    @Override
    int voile(float t) {
        return argb(BLANC, lin(t, EXPLOSION - .05F, 0, EXPLOSION + .12F, .2F, EXPLOSION + .8F, 0));
    }

    /** Force du fond bleu nuit qui donne du contraste aux blancs. */
    private static float voileNuit(float t) {
        return doux(t, .8F, 0, 2.6F, .72F, SYMBOLE + 1, 1, EXPLOSION, .9F, FIN + .5F, .5F, DUREE - .8F, .45F, DUREE, 0);
    }

    // ------------------------------------------------------------------ rendu

    @Override
    void dessiner(float t) {
        Dessin.translucide();
        d.debutCouleur();
        fondNuit(voileNuit(t));
        d.fin();
        Dessin.additif();
        d.debut("halo");
        symbole(t);
        d.fin();

        if (!premierePersonne) {
            silhouettes(t);
            lignes(t);
        }
        anneaux(t);
        caracteres(t);

        Dessin.translucide();
        d.debutCouleur();
        if (!premierePersonne) {
            cendres(t);
            fragments(t);
        }
        eclats(t);
        flocons(t);
        onde(t);
        d.fin();

        Dessin.additif();
        d.debut("lueur");
        lueurs(t);
        d.fin();
    }

    /** Vaut 0 au contact de la caméra : rien ne doit la boucher. */
    private float recul(float x, float y, float z) {
        return lisse((d.camera.distance(x, y, z) - 1.2F) / 1.4F);
    }

    private void pixel(Vector3f c, float taille, int rgb, float alpha) {
        int couleur = argb(rgb, alpha * recul(c.x, c.y, c.z));
        if (couleur >>> 24 > 2) {
            d.pixel(c.x, c.y, c.z, taille, 1, couleur);
        }
    }

    // ------------------------------------------------------------------ corps

    /** Contours dédoublés et tremblants, corps de lumière, silhouette spirituelle du nuage, puis aura. */
    private void silhouettes(float t) {
        Dessin.translucide();
        float instable = doux(t, .9F, 0, 1.8F, 1, FRAGMENTS + .2F, 1, FRAGMENTS + 1, 0)
            + doux(t, EFFACEMENT, 0, EFFACEMENT + .6F, .55F, EXPLOSION, .55F, EXPLOSION + .4F, 0);
        for (int i = 0; i < 3; i++) {
            float ecart = .03F + .055F * instable;
            float a = Mth.TWO_PI * i / 3 + .5F * t;
            decalage.set(ecart * (cos(a) + .6F * sin(6.1F * t + 2 * i)), .4F * ecart * sin(a), ecart * .5F * sin(4.7F * t + 1.7F * i));
            corps.silhouette(d, decalage, 1.01F + .015F * i, false, argb(i == 0 ? BLANC : CYAN_PALE, .17F * instable));
        }
        float lumiere = doux(t, LUMIERE, 0, FRAGMENTS + .3F, .85F, FRAGMENTS + .6F, .85F, FRAGMENTS + 1.5F, 0);
        corps.silhouette(d, decalage.set(0, 0, -.01F), 1.012F, false, argb(BLANC, lumiere));

        float esprit = doux(t, FRAGMENTS + .3F, 0, FRAGMENTS + 1.3F, .75F, RETOUR + .1F, .75F, FIN_NUAGE, .3F, FIN_NUAGE + .8F, 0);
        // Elle reprend la taille du corps juste avant qu'il ne soit de nouveau tracé dessous.
        float echelleEsprit = doux(t, RETOUR - .1F, ECHELLE_ESPRIT, FIN_NUAGE, 1.012F);
        decalage.set(0, 0, (1 - echelleEsprit) * (.95F + elevation(t)));
        corps.silhouette(d, decalage, echelleEsprit, false, argb(CYAN_PALE, esprit));

        float aura = doux(t, EXPLOSION, 0, FIN, 1, FIN + 1.1F, .8F, DUREE, 0) * (.85F + .15F * sin(2.4F * t));
        for (int i = 1; i <= 3; i++) {
            // Reculées derrière le corps, qui les cache : seul leur bord dépasse.
            float echelle = 1.05F + .045F * i;
            float z = .95F + elevation(t);
            decalage.set(d.camera).sub(0, 0, z).normalize(-.25F).add(0, 0, (1 - echelle) * z);
            corps.silhouette(d, decalage, echelle, false, argb(i == 1 ? BLANC : CYAN_PALE, .34F * aura));
        }
        Dessin.additif();
    }

    /** Traits de lumière qui parcourent les membres et passent d'un bras à l'autre. */
    private void lignes(float t) {
        if (t < .6F || t > FRAGMENTS + .9F) {
            return;
        }
        float force = doux(t, .7F, 0, 1.3F, 1, FRAGMENTS, 1, FRAGMENTS + .8F, 0);
        for (int passe = 0; passe < 2; passe++) {
            boolean fond = passe == 0;
            if (fond) {
                Dessin.absorbant();
            } else {
                Dessin.additif();
            }
            d.debut("halo");
            for (int i = 0; i < LIGNES.length; i++) {
                tracerLigne(i);
                float tete = 1.35F * Courbe.fract((t - .7F) / 1.25F + .37F * i) - .15F;
                d.ruban(ligne, k -> .075F * (.35F + .65F * sin(Mth.PI * k)), k -> {
                    float trainee = k > tete ? borne(1 - (k - tete) / .06F) : puis(borne(1 - (tete - k) / .5F), 1.5F);
                    float alpha = force * (.22F + .78F * trainee);
                    return fond ? Dessin.ombre(0x2A7FB0, .75F * alpha) : argb(CYAN_PALE, alpha);
                });
            }
            d.fin();
        }
    }

    /** Remplit {@link #ligne} : courbe lissée par les points clés, sur la peau. */
    private void tracerLigne(int i) {
        for (int k = 0; k < cles.length; k++) {
            float[] c = LIGNES[i][k];
            corps.point(d, Membre.values()[(int) c[0]], c[1], c[2], c[3], cles[k]);
        }
        for (int k = 0; k < POINTS_LIGNE; k++) {
            float s = (float) k * (cles.length - 1) / (POINTS_LIGNE - 1);
            int a = Math.min((int) s, cles.length - 2);
            cles[a].lerp(cles[a + 1], s - a, ligne[k]);
        }
    }

    private void cendres(float t) {
        for (Cendre c : cendres) {
            float x = (t - c.debut) / c.duree;
            if (x <= 0 || x >= 1) {
                continue;
            }
            corps.point(d, c.membre, c.place.x, c.place.y, c.place.z, p);
            float glisse = puis(x, 1.5F);
            p.add(c.derive.x * glisse + .07F * x * sin(5 * x + 9 * c.debut), c.derive.y * glisse, c.derive.z * glisse);
            pixel(p, c.taille * (1.1F - .6F * x), c.rgb, .95F * lisse(x / .12F) * (1 - lisse((x - .45F) / .55F)));
        }
    }

    /** Les fragments du corps : nuage à son image, retour à leur place, respiration pendant l'effacement, explosion. */
    private void fragments(float t) {
        if (t < FRAGMENTS || t > EXPLOSION + 1.7F) {
            return;
        }
        float suspens = doux(t, EFFACEMENT + .1F, 0, EFFACEMENT + .8F, 1, EXPLOSION, 1);
        float eclat = t - EXPLOSION;
        float balancement = .5F * sin(1.5F * (t - FRAGMENTS)) * doux(t, FRAGMENTS + .3F, 0, 4, 1, RETOUR, 1, RETOUR + .7F, 0);
        float cb = cos(balancement);
        float sb = sin(balancement);
        float respiration = .8F + .35F * sin(2.6F * t);
        for (int i = 0; i < NB_FRAGMENTS; i++) {
            Fragment f = fragments[i];
            float ecart = lisse((t - f.depart) / .9F) * (1 - lisse((t - f.retour) / .9F));
            float alpha = lisse((t - f.depart) / .25F) * (1 - lisse((t - f.retour - .8F) / .55F)) 
                + (i % 2 == 0 ? .42F + .25F * sin(2.6F * t + f.phase) : 0) * suspens;
            if (eclat > 0) {
                alpha = Mth.lerp(borne(eclat / .12F), alpha, 1) * (1 - lisse((eclat - .3F) / (.7F + .1F * f.phase)));
            }
            if (alpha < .01F) {
                continue;
            }
            corps.point(d, f.membre, f.place.x, f.place.y, f.place.z, p);
            corps.point(d, f.membre, f.place.x + f.normale.x, f.place.y + f.normale.y, f.place.z + f.normale.z, n).sub(p).normalize();
            // Le côté caché s'efface à demi : le volume du corps reste lisible.
            float face = lisse(.5F + 1.5F * n.dot(v.set(d.camera).sub(p).normalize()));
            if (face <= 0 && ecart < .01F && eclat <= 0 && visible(t)) {
                continue;
            }
            alpha *= Mth.lerp(eclat > 0 ? borne(eclat / .12F) : 0, .25F + .75F * face, 1);
            float portee = f.portee * respiration * ecart + (.012F + (.02F + .1F * f.portee) * (1 + sin(2.6F * t))) * suspens + passage(p, t) * ecart;
            float a = f.phase + 1.4F * t;
            p.add(n.x * portee + .55F * f.portee * ecart * cos(a), n.y * portee + .55F * f.portee * ecart * sin(a),
                n.z * portee + .55F * f.portee * ecart * sin(1.3F * a));
            // Un peu devant la peau, sinon le corps couperait les carrés en biais.
            p.fma(.035F, v);
            float x = p.x * cb - p.y * sb;
            p.y = p.x * sb + p.y * cb;
            p.x = x;
            if (eclat > 0) {
                p.fma(1 - (float) Math.exp(-2.4F * eclat), f.elan);
            }
            pixel(p, .055F + .008F * borne(3 * eclat), eclat > 0 && f.normale.x == 0 ? BLANC : eclat > 0 ? CYAN_PALE : f.rgb, Math.min(1, alpha));
        }
    }

    // ------------------------------------------------------------------ anneaux et caractères

    /** Avancée du centre d'un anneau, de 0 à 1. */
    private static float trajet(float[] a, float t) {
        return borne((t - a[0]) / DUREE_ANNEAU);
    }

    /** Léger frémissement des fragments au passage des anneaux. */
    private static float passage(Vector3f point, float t) {
        float s = 0;
        for (float[] a : ANNEAUX) {
            float k = trajet(a, t);
            boolean lateral = a[1] != a[4];
            float distance = lateral ? point.x - Mth.lerp(k, a[1], a[4]) : point.z - Mth.lerp(k, a[3], a[6]);
            s += .07F * (float) Math.exp(-30 * distance * distance);
        }
        return s;
    }

    private void anneaux(float t) {
        if (t < ANNEAUX[0][0] || t > ANNEAUX[ANNEAUX.length - 1][0] + DUREE_ANNEAU) {
            return;
        }
        for (int passe = 0; passe < 2; passe++) {
            boolean fond = passe == 0;
            if (fond) {
                Dessin.absorbant();
            } else {
                Dessin.additif();
            }
            d.debut("halo");
            for (float[] a : ANNEAUX) {
                float k = trajet(a, t);
                if (k <= 0 || k >= 1) {
                    continue;
                }
                float alpha = lisse(k / .2F) * (1 - lisse((k - .8F) / .2F));
                tracerAnneau(a, k);
                d.ruban(cercle, this::largeurAnneau, s -> fond ? Dessin.ombre(0x3C8CB8, .6F * alpha)
                    : argb(s > .4F && s < .6F ? OR_PALE : CYAN_PALE, alpha * (.7F + .3F * sin(Mth.TWO_PI * s + 3 * t))));
            }
            d.fin();
        }
    }

    private void tracerAnneau(float[] a, float k) {
        for (int i = 0; i <= COTES_ANNEAU; i++) {
            float b = Mth.TWO_PI * i / COTES_ANNEAU;
            cercle[i].set(a[7] * cos(b), a[7] * sin(b), 0).rotateX(a[8]).rotateY(a[9])
                .add(Mth.lerp(k, a[1], a[4]), Mth.lerp(k, a[2], a[5]), Mth.lerp(k, a[3], a[6]));
        }
    }

    /** Le ruban s'affine là où l'anneau fuit dans l'axe du regard, sans quoi il s'y tordrait. */
    private float largeurAnneau(float s) {
        int i = Math.round(s * COTES_ANNEAU);
        u.set(cercle[i % COTES_ANNEAU + 1]).sub(cercle[(i + COTES_ANNEAU - 1) % COTES_ANNEAU]).normalize();
        v.set(d.camera).sub(cercle[i]).normalize();
        return .085F * (.25F + .75F * lisse(2 * u.cross(v).length()));
    }

    /** Deux rondes de caractères, à deux hauteurs et en sens contraires. */
    private void caracteres(float t) {
        float force = doux(t, SYMBOLE + .5F, 0, SYMBOLE + 1.5F, 1, EFFACEMENT, 1, EFFACEMENT + .9F, 0);
        if (force <= 0) {
            return;
        }
        for (int passe = 0; passe <= PASSES_RUNE; passe++) {
            if (passe == 0) {
                Dessin.absorbant();
            } else {
                Dessin.additif();
            }
            d.debut("runes_mille");
            for (int i = 0; i < 2 * NB_CARACTERES; i++) {
                boolean haut = i >= NB_CARACTERES;
                float apparition = borne(force * 2 - (float) (i % NB_CARACTERES) / NB_CARACTERES);
                float a = Mth.TWO_PI * i / NB_CARACTERES + (haut ? -.55F : .7F) * t;
                float rayon = (haut ? 1.6F : 1.3F) + .5F * lisse((t - EFFACEMENT) / .9F);
                p.set(rayon * cos(a), rayon * sin(a), elevation(t) + (haut ? 2.2F : .45F) + .06F * sin(2 * t + i));
                float alpha = Math.min(force, apparition) * recul(p.x, p.y, p.z);
                caractere(i, a, haut ? .2F : .17F, passe == 0 ? Dessin.ombre(0x1E5C8A, .8F * alpha) : argb(CORRECTION_RUNE, alpha));
            }
            d.fin();
        }
        Dessin.additif();
    }

    /** Un des seize caractères de la couronne « runes_mille », posé en {@link #p} sur un cylindre et toujours lisible. */
    private void caractere(int rang, float angle, float taille, int c) {
        u.set(-sin(angle), cos(angle), 0);
        if (u.dot(d.ecranX) < 0) {
            u.negate();
        }
        u.mul(taille);
        float a = Mth.TWO_PI * rang / 16;
        float ca = cos(a);
        float sa = sin(a);
        for (int i = 0; i < 4; i++) {
            float x = i == 0 || i == 3 ? -1 : 1;
            float y = i < 2 ? -1 : 1;
            float r = .44F + .037F * y;
            float w = .037F * x;
            d.point(p.x + u.x * x, p.y + u.y * x, p.z + taille * y, .5F + r * sa + w * ca, .5F - r * ca + w * sa, c);
        }
    }

    // ------------------------------------------------------------------ grand cercle

    /** Disque bleu nuit derrière le joueur, aux bords fondus. */
    private void fondNuit(float force) {
        if (force <= 0) {
            return;
        }
        float[][] couronnes = {{0, .55F}, {.6F, .5F}, {1, .37F}, {1.4F, .14F}, {1.9F, 0}};
        for (int j = 0; j + 1 < couronnes.length; j++) {
            for (int i = 0; i < COTES_VOILE; i++) {
                pointFond(i, couronnes[j], force);
                pointFond(i + 1, couronnes[j], force);
                pointFond(i + 1, couronnes[j + 1], force);
                pointFond(i, couronnes[j + 1], force);
            }
        }
    }

    private void pointFond(int i, float[] couronne, float force) {
        float a = Mth.TWO_PI * i / COTES_VOILE;
        float r = RAYON_SYMBOLE * couronne[0];
        d.point(r * cos(a), SYMBOLE_Y + .1F, SYMBOLE_Z + r * sin(a), argb(NUIT, couronne[1] * force));
    }

    /** Cercle tracé d'un seul geste au pinceau, rosace continue et deux cercles fins ; il s'efface avec le joueur. */
    private void symbole(float t) {
        float force = doux(t, EFFACEMENT, 1, EFFACEMENT + 1.1F, 0);
        if (t < SYMBOLE || force <= 0) {
            return;
        }
        float ampleur = 1 + .1F * lisse((t - EFFACEMENT) / 1.1F);
        float geste = Mth.lerp(.6F, borne((t - SYMBOLE) / 1.7F), lisse((t - SYMBOLE) / 1.7F));
        for (float[] brin : BRINS) {
            pinceau(brin, geste, ampleur, force);
        }
        float rosace = borne((t - SYMBOLE - .3F) / 2);
        trait(POINTS_ROSACE, rosace, s -> .06F, .75F * force, CYAN_PALE,
            s -> 6 * Mth.PI * s + .12F * t, s -> RAYON_SYMBOLE * ampleur * (.6F + .15F * cos(16 * Mth.PI * s)));
        trait(POINTS_CERCLE, borne((t - SYMBOLE - .5F) / 1.3F), s -> .05F, .6F * force, OR_PALE,
            s -> -Mth.TWO_PI * s + Mth.HALF_PI, s -> RAYON_SYMBOLE * ampleur * .42F);
        trait(POINTS_CERCLE, borne((t - SYMBOLE - .2F) / 1.6F), s -> .045F, .5F * force, CYAN,
            s -> Mth.TWO_PI * s - Mth.HALF_PI, s -> RAYON_SYMBOLE * ampleur * .8F);
    }

    /** Un brin du pinceau : plein à l'attaque, sec et irrégulier vers la fin. */
    private void pinceau(float[] brin, float geste, float ampleur, float force) {
        float ouvert = Mth.TWO_PI - 2 * OUVERTURE;
        float phase = 40 * brin[0];
        trait(POINTS_TRAIT, Math.min(geste, brin[2]),
            s -> brin[1] * lisse(s / .06F + .1F) * lisse((brin[2] - s) / .35F + .15F) * (.72F + .28F * sin(23 * s + phase)),
            brin[3] * force, brin[0] == 0 ? BLANC : CYAN_PALE,
            s -> -Mth.HALF_PI - OUVERTURE - ouvert * s,
            s -> ampleur * (RAYON_SYMBOLE + brin[0] * (.55F + .75F * s) + .05F * sin(5 * s + phase) + .12F * s));
    }

    /**
     * Trait lumineux dans le plan du cercle, dessiné jusqu'à {@code progres}, la pointe plus vive.
     *
     * @param angle et rayon : courbe polaire, de 0 à 1
     */
    private void trait(int points, float progres, Dessin.Largeur largeur, float alpha, int rgb, Dessin.Largeur angle, Dessin.Largeur rayon) {
        float ax = 0;
        float az = 0;
        float nx = 0;
        float nz = 0;
        int avant = 0;
        for (int i = 0; i <= points; i++) {
            float s = Math.min((float) i / points, progres);
            float r = rayon.a(s);
            float x = r * cos(angle.a(s));
            float z = SYMBOLE_Z + r * sin(angle.a(s));
            float r2 = rayon.a(s + .002F);
            float tx = r2 * cos(angle.a(s + .002F)) - x;
            float tz = SYMBOLE_Z + r2 * sin(angle.a(s + .002F)) - z;
            float l = largeur.a(s) / Math.max(1e-5F, Mth.sqrt(tx * tx + tz * tz));
            float tete = progres < 1 ? borne(1 - (progres - s) / .06F) : 0;
            int c = argb(tete > .4F ? BLANC : rgb, Math.min(1, alpha * (1 + .8F * tete)));
            if (i > 0 && Math.max(z, az) > 0) {
                d.point(ax - nx, SYMBOLE_Y, az - nz, 0, .5F, avant);
                d.point(x + tz * l, SYMBOLE_Y, z - tx * l, 0, .5F, c);
                d.point(x - tz * l, SYMBOLE_Y, z + tx * l, 1, .5F, c);
                d.point(ax + nx, SYMBOLE_Y, az + nz, 1, .5F, avant);
            }
            if (s >= progres) {
                break;
            }
            ax = x;
            az = z;
            nx = -tz * l;
            nz = tx * l;
            avant = c;
        }
    }

    // ------------------------------------------------------------------ onde, éclats, aura

    /** Bulle à peine visible, sauf sur son bord irisé. */
    private void onde(float t) {
        float x = (t - ONDE) / DUREE_ONDE;
        if (x <= 0 || x >= 1) {
            return;
        }
        float rayon = .4F + RAYON_ONDE * puis(x, 1.35F);
        float force = lisse(x / .1F) * puis(1 - x, 1.2F);
        centre.set(0, 0, 1 + elevation(t));
        axe.set(d.camera).sub(centre);
        float bord = (float) Math.acos(Math.min(1, rayon / axe.length()));
        axe.normalize();
        u.set(d.ecranY).cross(axe).normalize();
        v.set(axe).cross(u);
        for (int j = 0; j < RANGS_ONDE; j++) {
            for (int i = 0; i < COTES_ONDE; i++) {
                pointOnde(i, j, rayon, bord, force);
                pointOnde(i + 1, j, rayon, bord, force);
                pointOnde(i + 1, j + 1, rayon, bord, force);
                pointOnde(i, j + 1, rayon, bord, force);
            }
        }
    }

    /** Point de la bulle, dont l'axe vise la caméra : son contour est ainsi un cercle net. {@code bord} est l'angle de ce contour. */
    private void pointOnde(int i, int j, float rayon, float bord, float force) {
        float a = Mth.TWO_PI * i / COTES_ONDE;
        float k = (float) j / RANGS_ONDE;
        float b = Mth.lerp(k * k, bord, Mth.PI);
        n.set(axe).mul(cos(b)).fma(sin(b) * cos(a), u).fma(sin(b) * sin(a), v);
        p.set(n).mul(rayon).add(centre);
        float rasant = 1 - Math.abs(q.set(d.camera).sub(p).normalize().dot(n));
        float teinte = 9 * rasant + 2 * n.z;
        int rgb = canal(teinte) << 16 | canal(teinte - 1.6F) << 8 | 0xFF;
        d.point(p, argb(rgb, force * recul(p.x, p.y, p.z) * (.05F + .75F * puis(rasant, 3))));
    }

    private static int canal(float angle) {
        return (int) (0xC4 + 0x3B * sin(angle));
    }

    private void eclats(float t) {
        float x = t - EXPLOSION;
        if (x <= 0 || x > 1.8F) {
            return;
        }
        float avance = 1 - (float) Math.exp(-2.6F * x);
        for (Grain g : eclats) {
            p.set(g.place).mul(avance).add(0, 0, 1 + ELEVATION + .15F * x * x);
            if (p.z > 0) {
                pixel(p, g.taille * (1 - .4F * x / 1.8F), g.rgb, lisse(x / .06F) * (1 - lisse((x - .35F) / (.7F + .7F * g.phase))));
            }
        }
    }

    /** Fragments qui flottent autour de lui jusqu'au bout. */
    private void flocons(float t) {
        float force = doux(t, EXPLOSION + .1F, 0, EXPLOSION + .9F, 1, DUREE - 1.1F, .9F, DUREE, 0);
        if (force <= 0) {
            return;
        }
        for (Grain g : flocons) {
            float a = g.place.y + .32F * (t - EXPLOSION);
            float r = g.place.x * (.35F + .65F * lisse((t - EXPLOSION) / .9F));
            p.set(r * cos(a), r * sin(a), g.place.z + .12F * sin(1.1F * t + g.phase));
            pixel(p, g.taille, g.rgb, force * (.65F + .35F * sin(1.9F * t + 2 * g.phase)));
        }
    }

    /** Lumière douce : cœur du nuage, explosion, mains de l'aura. */
    private void lueurs(float t) {
        float z = 1.05F + elevation(t);
        float nuage = doux(t, LUMIERE, 0, DEBUT_NUAGE, .22F, RETOUR, .14F, RETOUR + 1, 0);
        float choc = lin(t, EXPLOSION - .1F, 0, EXPLOSION + .12F, .75F, EXPLOSION + .9F, 0);
        d.lueur(0, .3F, z, 2.6F, argb(CYAN, nuage));
        d.lueur(0, .3F, z, 1.5F + 3 * borne((t - EXPLOSION) / .9F), argb(CYAN_PALE, choc));
        if (premierePersonne) {
            return;
        }
        float main = doux(t, FIN - .3F, 0, FIN + .5F, .5F, DUREE - 1, .4F, DUREE, 0);
        corps.point(d, Membre.BRAS_DROIT, -1, 11, 0, p);
        d.lueur(p.x, p.y, p.z, .34F, argb(CYAN_PALE, main));
    }
}
