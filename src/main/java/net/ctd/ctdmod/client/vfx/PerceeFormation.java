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
import static net.ctd.ctdmod.client.vfx.Dessin.ombre;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Map;
import net.ctd.ctdmod.client.vfx.Corps.Membre;
import net.ctd.ctdmod.tribulation.Transition;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector3f;

/**
 * Transition vers le royaume 7 : Soul Formation. Un monde intérieur s'ouvre dans le joueur : un cosmos naît dans une
 * sphère entre ses mains, puis descend dans son dantian et se répand. Le décor s'efface un instant derrière le domaine
 * de l'âme, où des portes spectrales s'enchaînent au dantian. Enfin une porte monumentale s'ouvre, aspire la lumière,
 * se referme et entre dans son corps.
 */
final class PerceeFormation extends Percee {

    private static final int BLANC = 0xFFFAFF;
    private static final int OR = 0xFFB940;
    private static final int OR_CLAIR = 0xFFE0A0;
    private static final int LAVANDE = 0xD8C4FF;
    private static final int VIOLET = 0x9450FF;
    private static final int VIOLET_PROFOND = 0x4A1CA8;
    private static final int VIOLET_SOMBRE = 0x2A0F66;
    private static final int NUIT = 0x0D0524;
    private static final int BLEU = 0x5A6CFF;
    /** Rend violettes les textures dorées, tracées {@link #PASSES} fois. */
    private static final int ENCRE = 0x443AFF;
    private static final int PASSES = 3;

    private static final float DUREE = Transition.duree(7);
    /** Fin de la mise en scène, avant l'aura résiduelle. */
    private static final float FIN = DUREE - AURA;
    private static final float SILHOUETTE = .5F;
    private static final float CERCLES = 1;
    private static final float RUNES = 1.1F;
    private static final float SYMBOLE = 2.2F;
    private static final float SPHERE = 3;
    /** Le voile laiteux de la sphère s'ouvre sur les étoiles. */
    private static final float EVEIL = 3.6F;
    private static final float CONSTELLATIONS = 4.3F;
    /** La sphère descend dans le dantian, et le domaine en jaillit. */
    private static final float DESCENTE = 5.6F;
    private static final float VAGUE = 5.95F;
    private static final float DIMENSION = 6.6F;
    private static final float PORTES = 6.8F;
    private static final float CHAINES = 7.3F;
    private static final float TENSION = 8.1F;
    private static final float FIN_DIMENSION = 8.9F;
    private static final float MONUMENT = 9;
    private static final float OUVERTURE = 9.75F;
    private static final float FERMETURE = 11;
    private static final float RETOUR = 11.4F;
    private static final float PULSATION = 11.95F;

    private static final float SOL = .02F;
    private static final float DANTIAN = .9F;
    private static final float ECHELLE_SILHOUETTE = 1.8F;

    private static final float RAYON_SPHERE = .42F;
    private static final float RAYON_MINIATURE = .15F;
    /** Portée du ciel vu dans la sphère, en rayons de celle-ci. */
    private static final float PROFONDEUR = 2.4F;
    private static final int COTES_SPHERE = 32;
    private static final float[] COURONNES_SPHERE = {0, .45F, .78F, .94F, 1, 1.04F};
    private static final int NB_ETOILES = 110;
    private static final int NB_GALAXIE = 64;

    /** Constellations de la sphère (la Grande Ourse, puis deux autres) : largeur, hauteur, profondeur, en rayons. */
    private static final float[][] ASTRES = {
        {-.66F, .3F, .1F}, {-.5F, .44F, .1F}, {-.32F, .46F, .15F}, {-.14F, .5F, .2F}, {-.08F, .3F, .2F}, {.18F, .36F, .25F}, {.18F, .6F, .25F},
        {.14F, -.42F, -.2F}, {.3F, -.58F, -.15F}, {.42F, -.36F, -.1F}, {.6F, -.42F, -.1F}, {.7F, -.18F, -.05F},
        {-.62F, -.2F, .3F}, {-.44F, -.36F, .3F}, {-.56F, -.56F, .35F}, {-.26F, -.6F, .35F}};
    private static final int[][] TRAITS = {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}, {5, 6}, {6, 3}, {7, 8}, {8, 9}, {9, 10}, {10, 11},
        {12, 13}, {13, 14}, {13, 15}, {14, 15}};

    private static final float RAYON_DOMAINE = 15;
    private static final int COTES_DOMAINE = 36;
    private static final float[] BANDES_SOL = {0, .3F, .6F, .85F, 1};
    private static final int COURONNES_DOME = 6;
    /** Hauteur, en radians, du point du ciel autour duquel tournent les étoiles du domaine. */
    private static final float POLE = .5F;
    private static final int NB_ARCS = 52;
    private static final int NB_ABYSSE = 60;

    /** Portes spectrales : angle autour du joueur depuis son dos ; le devant reste libre pour la caméra. */
    private static final float[] ANGLES_PORTES = {-.46F, .46F, -1.22F, 1.22F, -2.05F, 2.05F};
    private static final float DISTANCE_PORTES = 5.5F;
    private static final int MAILLONS = 18;

    private static final float DISTANCE_MONUMENT = 5;
    private static final float DEMI_BAIE = 2.1F;
    private static final float SEUIL = .3F;
    private static final float LINTEAU = 5.3F;
    /** Profondeur des cadres du couloir de lumière, derrière la porte monumentale. */
    private static final float[] COULOIR = {0, 1, 2.5F, 5, 10, 22};
    private static final int[] LUEURS_COULOIR = {0x140638, 0x2A0F70, 0x4A1EB4, 0x7038EA, 0x9458FF, 0xB88AFF};
    private static final float OUVERT = 1.85F;

    private static final int NB_CONVERGENTS = 80;
    private static final int NB_RUNES = 10;
    private static final int NB_ASPIRES = 110;
    private static final int NB_ECLATS = 90;
    private static final int NB_VOLUTES = 12;
    private static final int NB_POUSSIERES = 26;

    private static final Map<Integer, Son> SONS = Map.of(
        4, new Son(SoundEvents.AMETHYST_BLOCK_RESONATE, .8F, .6F),
        Math.round(SYMBOLE * 20), new Son(SoundEvents.ENCHANTMENT_TABLE_USE, .8F, .6F),
        Math.round(VAGUE * 20), new Son(SoundEvents.PORTAL_TRIGGER, .5F, .8F),
        Math.round(CHAINES * 20), new Son(SoundEvents.CHAIN_PLACE, 1, .6F),
        Math.round(TENSION * 20), new Son(SoundEvents.CHAIN_BREAK, .8F, .75F),
        Math.round(OUVERTURE * 20), new Son(SoundEvents.IRON_DOOR_OPEN, .9F, .5F),
        Math.round((FERMETURE + .35F) * 20), new Son(SoundEvents.IRON_DOOR_CLOSE, 1, .5F),
        Math.round(PULSATION * 20), new Son(SoundEvents.BEACON_ACTIVATE, .9F, .7F));

    /** Grain de lumière : direction ou départ, portée, instant de départ, durée, taille, couleur. */
    private record Grain(Vector3f lieu, float portee, float debut, float duree, float taille, int rgb) {
    }

    /** Arc d'étoile du domaine : distance au pôle, position, longueur. */
    private record Arc(float ecart, float phase, float longueur, int rgb) {
    }

    /** Repère d'une porte : origine, axe de sa largeur, axe de sa profondeur (vers l'arrière), taille. */
    private static final class Repere {
        final Vector3f origine = new Vector3f();
        final Vector3f large = new Vector3f(1, 0, 0);
        final Vector3f fond = new Vector3f(0, 1, 0);
        /** Caméra dans ce repère. */
        final Vector3f oeil = new Vector3f();
        float taille = 1;

        Vector3f point(float x, float y, float z, Vector3f sortie) {
            return sortie.set(origine).fma(x * taille, large).fma(y * taille, fond).add(0, 0, z * taille);
        }

        void viser(Vector3f camera) {
            float x = camera.x - origine.x;
            float y = camera.y - origine.y;
            oeil.set(x * large.x + y * large.y, x * fond.x + y * fond.y, camera.z - origine.z).div(taille);
        }
    }

    private final Grain[] convergents = new Grain[NB_CONVERGENTS];
    private final Grain[] aspires = new Grain[NB_ASPIRES];
    private final Grain[] eclats = new Grain[NB_ECLATS];
    private final Grain[] etoiles = new Grain[NB_ETOILES];
    private final Grain[] abysse = new Grain[NB_ABYSSE];
    private final Grain[] galaxie = new Grain[NB_GALAXIE];
    private final Arc[] arcs = new Arc[NB_ARCS];
    private final Repere[] portes = new Repere[ANGLES_PORTES.length];
    private final Repere monument = new Repere();
    private final Repere battant = new Repere();

    /** Opacité et hauteur de révélation de la porte en cours de tracé. */
    private float opacite;
    private float revele;

    private final Vector3f centreSphere = new Vector3f();
    private final Vector3f regard = new Vector3f();
    private final Vector3f sphereU = new Vector3f();
    private final Vector3f sphereV = new Vector3f();
    private float rayonSphere;

    private final Vector3f[] segment = vecteurs(2);
    private final Vector3f[] maillon = vecteurs(7);
    private final Vector3f[] cercle = vecteurs(33);
    private final Vector3f[] volute = vecteurs(8);
    private final Vector3f[] traine = vecteurs(5);
    private final Vector3f p = new Vector3f();
    private final Vector3f q = new Vector3f();
    private final Vector3f u = new Vector3f();
    private final Vector3f v = new Vector3f();
    private final Vector3f a = new Vector3f();
    private final Vector3f b = new Vector3f();
    private final Vector3f vue = new Vector3f();
    private final Vector3f dantian = new Vector3f();

    PerceeFormation(Player joueur, long graine) {
        super(joueur, graine);
        for (int i = 0; i < NB_CONVERGENTS; i++) {
            convergents[i] = new Grain(direction(-.2F), entre(2, 4.5F), entre(0, 2.2F), entre(.9F, 1.5F), entre(.03F, .06F),
                i % 5 == 0 ? OR : i % 2 == 0 ? VIOLET : LAVANDE);
        }
        for (int i = 0; i < NB_ASPIRES; i++) {
            Vector3f depart = new Vector3f(entre(-6, 6), entre(-3, 4), entre(.1F, 5));
            aspires[i] = new Grain(depart, entre(-1, 1), OUVERTURE + entre(.2F, .95F), entre(.55F, .95F), entre(.03F, .06F),
                i % 4 == 0 ? OR : i % 2 == 0 ? LAVANDE : VIOLET);
        }
        for (int i = 0; i < NB_ECLATS; i++) {
            eclats[i] = new Grain(direction(-.2F), entre(1.2F, 5), PULSATION, entre(.8F, 1.6F), entre(.035F, .08F),
                i % 4 == 0 ? OR : i % 4 == 1 ? BLANC : VIOLET);
        }
        for (int i = 0; i < NB_ETOILES; i++) {
            etoiles[i] = new Grain(direction(-1), PROFONDEUR * puis(entre(.05F, 1), .4F), 0, entre(1, 3), entre(.018F, .055F),
                i % 7 == 0 ? OR_CLAIR : i % 3 == 0 ? 0xB8B0FF : BLANC);
        }
        for (int i = 0; i < NB_ABYSSE; i++) {
            Vector3f lieu = new Vector3f(entre(-16, 16), entre(-10, 26), -entre(1.5F, 9));
            abysse[i] = new Grain(lieu, 1, 0, entre(1, 3), entre(.05F, .13F), i % 5 == 0 ? OR_CLAIR : LAVANDE);
        }
        for (int i = 0; i < NB_GALAXIE; i++) {
            float s = (i / 2 + .5F) / (NB_GALAXIE / 2F);
            float angle = Mth.PI * (i % 2) + 4.4F * s + entre(-.16F, .16F);
            float r = .08F + .54F * s;
            Vector3f lieu = new Vector3f(r * cos(angle), r * sin(angle), entre(-.02F, .02F));
            galaxie[i] = new Grain(lieu, 0, 0, 1, Mth.lerp(s, .1F, .06F) * entre(.7F, 1.3F),
                melange(1.3F * s, OR_CLAIR, i % 3 == 0 ? BLEU : 0xB070FF));
        }
        for (int i = 0; i < NB_ARCS; i++) {
            arcs[i] = new Arc(.1F + 1.35F * (i + entre(0, 1)) / NB_ARCS, entre(0, Mth.TWO_PI), entre(.35F, 1), i % 6 == 0 ? OR_CLAIR : i % 2 == 0 ? LAVANDE : 0xA98CFF);
        }
        for (int i = 0; i < portes.length; i++) {
            float angle = ANGLES_PORTES[i];
            portes[i] = new Repere();
            portes[i].origine.set(DISTANCE_PORTES * sin(angle), DISTANCE_PORTES * cos(angle), SOL);
            portes[i].fond.set(sin(angle), cos(angle), 0);
            portes[i].large.set(cos(angle), -sin(angle), 0);
        }
    }

    private static Vector3f[] vecteurs(int n) {
        Vector3f[] sortie = new Vector3f[n];
        for (int i = 0; i < n; i++) {
            sortie[i] = new Vector3f();
        }
        return sortie;
    }

    /** Direction au hasard, dont la hauteur est au moins {@code bas} (de -1 à 1). */
    private Vector3f direction(float bas) {
        float z = entre(bas, 1);
        float angle = entre(0, Mth.TWO_PI);
        float r = Mth.sqrt(1 - z * z);
        return new Vector3f(r * cos(angle), r * sin(angle), z);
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

    /** Plongée sur le symbole, approche de la sphère, recul dans le domaine, contre-plongée sur la porte, puis retour. */
    @Override
    Cadre cadre(float t) {
        float lacet = doux(t, 0, 0, 1.9F, -20, 3.2F, -12, DESCENTE, 13, 7, 12, FIN_DIMENSION, -10, OUVERTURE, -13, FERMETURE, 10, FIN, 0);
        float tangage = doux(t, 0, 8, 1.9F, 7, 3.1F, 27, 4.2F, 23, DESCENTE, 21, 7, 9, FIN_DIMENSION, 6, OUVERTURE, -7, RETOUR, -6, FIN, 7);
        float distance = doux(t, 0, 4, 1.9F, 4.6F, 3.1F, 5.6F, 4.2F, 2.7F, DESCENTE, 2.35F, 7, 5.8F, FIN_DIMENSION, 5.1F, OUVERTURE, 6.6F,
            RETOUR, 6.2F, FIN, 3.4F);
        float hauteur = doux(t, 0, 1.1F, 1.9F, 1.6F, 3.1F, .9F, 4.2F, 1.2F, DESCENTE, 1.22F, 7, 1.9F, FIN_DIMENSION, 2, OUVERTURE, 3.2F,
            RETOUR, 3.1F, FIN, 1.2F);
        return new Cadre(lacet, tangage, distance, hauteur);
    }

    /** Il flotte légèrement dans son domaine, jusqu'à ce que la porte entre en lui. */
    @Override
    float elevation(float t) {
        return doux(t, VAGUE, 0, 7, .3F, RETOUR, .3F, FIN, 0) * (1 + .12F * sin(1.7F * t));
    }

    /** Recueilli, puis mains tendues sous la sphère, bras ouverts dans le domaine, enfin une main offerte. */
    @Override
    void poser(PlayerModel<?> m, float t) {
        float recueil = doux(t, .1F, 0, 1, 1, 2.5F, 1, 3.1F, 0);
        float offrande = doux(t, 2.5F, 0, 3.1F, 1, DESCENTE, 1, VAGUE + .1F, 0);
        float domaine = doux(t, DESCENTE, 0, VAGUE + .1F, 1, RETOUR, 1, PULSATION, 0);
        float main = doux(t, RETOUR, 0, PULSATION, 1, DUREE - .9F, 1, DUREE, 0);
        float force = Math.min(1, recueil + offrande + domaine + main);
        float tire = lin(t, TENSION - .1F, 0, TENSION, 1, TENSION + .5F, 0);
        m.head.xRot = Mth.lerp(force, m.head.xRot, .28F * recueil + .12F * offrande - (.12F + .15F * tire) * domaine + .1F * main);
        m.head.yRot = Mth.lerp(force, m.head.yRot, .12F * main);
        for (int cote = -1; cote <= 1; cote += 2) {
            var bras = cote < 0 ? m.rightArm : m.leftArm;
            float offert = cote < 0 ? main : 0;
            float libre = main - offert;
            bras.xRot = Mth.lerp(force, bras.xRot, -.25F * recueil - 1.1F * offrande - .15F * domaine - 1.15F * offert + .1F * libre);
            bras.yRot = Mth.lerp(force, bras.yRot, cote * (.25F * recueil - .34F * offrande) - .1F * offert);
            bras.zRot = Mth.lerp(force, bras.zRot, -cote * (.12F * recueil + .1F * offrande + (.62F + .2F * tire) * domaine + .16F * libre));
            var jambe = cote < 0 ? m.rightLeg : m.leftLeg;
            jambe.xRot *= 1 - force;
            jambe.zRot = Mth.lerp(force, jambe.zRot, -cote * .06F * force);
        }
    }

    @Override
    int brume(float t) {
        return argb(VIOLET_PROFOND, .95F * dimension(t));
    }

    @Override
    int voile(float t) {
        if (t < DIMENSION) {
            return argb(VIOLET, lin(t, VAGUE - .04F, 0, VAGUE + .06F, .16F, VAGUE + .5F, 0));
        }
        return argb(LAVANDE, lin(t, PULSATION - .04F, 0, PULSATION + .06F, .2F, PULSATION + .45F, 0));
    }

    @Override
    float secousse(float t) {
        return lin(t, VAGUE - .02F, 0, VAGUE + .05F, .3F, VAGUE + .6F, 0, TENSION - .02F, 0, TENSION + .04F, .22F, TENSION + .35F, 0,
            MONUMENT, 0, MONUMENT + .3F, .2F, MONUMENT + .8F, .05F, OUVERTURE + .1F, .16F, OUVERTURE + .8F, 0,
            FERMETURE + .33F, 0, FERMETURE + .38F, .35F, FERMETURE + .7F, 0, PULSATION - .02F, 0, PULSATION + .05F, .35F, PULSATION + .6F, 0);
    }

    // ------------------------------------------------------------------ rendu

    @Override
    void dessiner(float t) {
        corps.point(d, Membre.TORSE, 0, 10, 0, dantian);
        placerMonument(t);

        solDuDomaine(t);
        dome(t);
        symbole(t);
        frontDeVague(t);
        halos(t);
        silhouette(t);
        portesSpectrales(t);
        monument(t);
        cercles(t);
        auraCorps(t);
        volutes(t);
        chaines(t);
        runes(t);
        aspirees(t);
        spheres(t);
        pulsation(t);

        Dessin.translucide();
        d.debutCouleur();
        convergents(t);
        eclats(t);
        d.fin();
        Dessin.additif();
        poussieres(t);
    }

    private static int melange(float x, int de, int vers) {
        return FastColor.ARGB32.lerp(borne(x), 0xFF000000 | de, 0xFF000000 | vers) & 0xFFFFFF;
    }

    /** Vaut 0 au contact de la caméra : rien ne doit la boucher ni l'éblouir. */
    private float recul(Vector3f point, float debut, float fin) {
        return lisse((point.distance(d.camera) - debut) / (fin - debut));
    }

    /** Vrai si cette direction peut se trouver à l'écran. */
    private boolean visible(Vector3f direction, float marge) {
        return vue.set(d.ecranY).cross(d.ecranX).dot(direction) > marge * direction.length();
    }

    /** Lueur décalée de {@code avance} vers la caméra (négatif : derrière), pour passer devant ou derrière un corps. */
    private void halo(Vector3f c, float avance, float rayon, int couleur) {
        q.set(d.camera).sub(c).normalize(avance).add(c);
        d.lueur(q.x, q.y, q.z, rayon, couleur);
    }

    private void trait(Vector3f de, Vector3f vers, float largeur, int couleur) {
        segment[0].set(de);
        segment[1].set(vers);
        d.ruban(segment, s -> largeur, s -> couleur);
    }

    /** Point où l'on voit {@code lieu} à travers le plan (centre, normale) ; faux si le plan n'est pas devant lui. */
    private boolean projeter(Vector3f lieu, Vector3f centre, Vector3f normale, Vector3f sortie) {
        float oeil = vue.set(d.camera).sub(centre).dot(normale);
        float fond = sortie.set(lieu).sub(centre).dot(normale);
        if (Math.abs(oeil) < .05F || oeil * (oeil - fond) <= 0 || Math.abs(oeil - fond) < .05F) {
            return false;
        }
        sortie.set(d.camera).lerp(lieu, oeil / (oeil - fond));
        return true;
    }

    // ------------------------------------------------------------------ 1. l'âme s'étend

    private static float aura(float t) {
        return doux(t, .05F, 0, .9F, 1, DESCENTE, .8F, 7, .7F, PULSATION, .8F, PULSATION + .15F, 1.15F, FIN, 1, DUREE - 1.2F, .9F, DUREE - .05F, 0);
    }

    private void halos(float t) {
        float force = aura(t);
        if (force <= 0 || premierePersonne) {
            return;
        }
        float bat = 1 + .05F * sin(2.4F * t);
        Dessin.absorbant();
        d.debut("lueur");
        nimbe(t, 2.1F * bat, ombre(VIOLET_PROFOND, force));
        nimbe(t, 1.4F * bat, ombre(VIOLET_PROFOND, .7F * force));
        d.fin();
        Dessin.additif();
        d.debut("lueur");
        nimbe(t, 1.9F * bat, argb(VIOLET, .85F * force));
        d.fin();
    }

    /** Lueur dressée derrière le corps ; elle s'arrête au ras du sol, qui la couperait net. */
    private void nimbe(float t, float rayon, int couleur) {
        p.set(d.camera.x, d.camera.y, 0).normalize(-.5F).add(0, 0, 1.3F + elevation(t));
        d.plaque(p, u.set(d.ecranX).mul(rayon), v.set(0, 0, Math.min(rayon, 1.28F)), 0, 0, 1, 1, couleur);
    }

    /** Pellicule violette sur les contours du corps. */
    private void auraCorps(float t) {
        float force = aura(t) * (.85F + .15F * sin(2.6F * t));
        if (force <= 0 || premierePersonne) {
            return;
        }
        Dessin.absorbant();
        corps.silhouette(d, p.set(0, 0, -.05F), 1.06F, false, ombre(VIOLET_PROFOND, .35F * force));
        Dessin.additif();
        corps.silhouette(d, p, 1.06F, false, argb(VIOLET, .45F * force));
    }

    /** Volutes qui montent en s'enroulant autour du corps. */
    private void volutes(float t) {
        float force = aura(t) * doux(t, DESCENTE, 1, VAGUE, .4F, PULSATION, .4F, FIN, 1);
        if (force <= 0 || premierePersonne) {
            return;
        }
        d.debut("halo");
        for (int k = 0; k < NB_VOLUTES; k++) {
            float vie = fract(.3F * t + k * .618F);
            float depart = Mth.TWO_PI * k / NB_VOLUTES + .3F * t;
            for (int i = 0; i < volute.length; i++) {
                float s = (float) i / (volute.length - 1);
                float z = 1.9F * vie + .6F * s;
                float r = .6F + .06F * sin(4 * z + k);
                volute[i].set(r * cos(depart + 1.1F * z), r * sin(depart + 1.1F * z), z - .1F + elevation(t));
            }
            float vif = .75F * Math.min(1, force) * sin(Mth.PI * vie);
            int rgb = k % 4 == 0 ? OR : VIOLET;
            d.ruban(volute, s -> .055F * sin(Mth.PI * s), s -> argb(rgb, vif * sin(Mth.PI * s)));
        }
        d.fin();
    }

    /** Grande silhouette spirituelle, calme, derrière lui. */
    private void silhouette(float t) {
        float force = doux(t, SILHOUETTE, 0, SILHOUETTE + 1.2F, 1, 3.4F, .9F, 4.4F, .55F, DESCENTE, .5F, VAGUE + .3F, 0);
        if (force <= 0) {
            return;
        }
        float souffle = .05F * sin(1.5F * t);
        float taille = ECHELLE_SILHOUETTE * doux(t, SILHOUETTE, .8F, SILHOUETTE + 1.4F, 1);
        p.set(0, 1.15F, .12F + souffle);
        d.debut("lueur");
        halo(a.set(0, 1.4F, 2 + souffle), -.3F, 2.1F, argb(VIOLET, .35F * force));
        d.fin();
        Dessin.translucide();
        corps.silhouette(d, p, taille, false, argb(0x6A2CE0, .72F * force));
        Dessin.additif();
        corps.silhouette(d, p, taille, false, argb(VIOLET, .3F * force));
    }

    /** Cercles concentriques qui se propagent autour de sa tête, dans un plan vertical, comme un nimbe. */
    private void cercles(float t) {
        float force = doux(t, CERCLES, 0, CERCLES + .7F, 1, 3.6F, 1, 4.4F, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        corps.point(d, Membre.TETE, 0, -4, 0, a).add(0, .34F, 0);
        for (int passe = 0; passe < 2; passe++) {
            boolean sombre = passe == 0;
            if (sombre) {
                Dessin.absorbant();
            } else {
                Dessin.additif();
            }
            d.debut("halo");
            for (int k = 0; k < 4; k++) {
                float s = fract((k + .35F * t) / 4);
                float r = .36F + .72F * s;
                float vif = force * lisse(s / .2F) * lisse((1 - s) / .35F);
                for (int i = 0; i < cercle.length; i++) {
                    float angle = Mth.TWO_PI * i / (cercle.length - 1);
                    cercle[i].set(a).add(r * cos(angle), 0, r * sin(angle));
                }
                int rgb = k % 2 == 0 ? LAVANDE : VIOLET;
                d.ruban(cercle, x -> sombre ? .045F : .03F, x -> sombre ? ombre(VIOLET_SOMBRE, .7F * vif) : argb(rgb, vif));
            }
            d.fin();
            float r = .86F * (.7F + .3F * force);
            float angle = .25F * t;
            u.set(r * cos(angle), 0, r * sin(angle));
            v.set(-r * sin(angle), 0, r * cos(angle));
            d.debut("runes_mille");
            d.plaque(a, u, v, 0, 0, 1, 1, sombre ? ombre(VIOLET_SOMBRE, .9F * force) : argb(BLANC, .9F * force));
            d.fin();
        }
    }

    /** Caractères violets qui gravitent lentement autour de lui, tournés vers la caméra. */
    private void runes(float t) {
        float force = doux(t, RUNES, 0, RUNES + .8F, 1, DESCENTE - .2F, 1, VAGUE, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        Dessin.absorbant();
        d.debut("runes_branches");
        runesFlottantes(t, force, true);
        d.fin();
        Dessin.additif();
        d.debut("lueur");
        for (int k = 0; k < NB_RUNES; k++) {
            placerRune(t, k);
            d.lueur(a.x, a.y, a.z, .24F, argb(VIOLET, .6F * force * recul(a, 1.5F, 2.5F)));
        }
        d.fin();
        d.debut("runes_branches");
        for (int i = 0; i < PASSES; i++) {
            runesFlottantes(t, force, false);
        }
        d.fin();
    }

    private void placerRune(float t, int k) {
        float angle = Mth.TWO_PI * k / NB_RUNES + .42F * t;
        float r = 1.2F + .12F * (k % 2);
        a.set(r * cos(angle), r * sin(angle), .5F + 1.35F * fract(k * .382F) + .07F * sin(1.4F * t + 2 * k));
    }

    private void runesFlottantes(float t, float force, boolean sombre) {
        for (int k = 0; k < NB_RUNES; k++) {
            placerRune(t, k);
            float vif = force * recul(a, 1.5F, 2.5F);
            int c = sombre ? ombre(0x180A40, vif) : argb(ENCRE, vif);
            glyphe(a, u.set(d.ecranX).mul(.13F), v.set(d.ecranY).mul(.13F), k, c);
        }
    }

    /** Un caractère de « runes_branches », redressé. */
    private void glyphe(Vector3f c, Vector3f droite, Vector3f haut, int numero, int couleur) {
        float angle = Mth.TWO_PI * numero / 12;
        for (int i = 0; i < 4; i++) {
            float x = i == 0 || i == 3 ? -1 : 1;
            float y = i < 2 ? -1 : 1;
            float r = .428F + .045F * y;
            d.point(c.x + droite.x * x + haut.x * y, c.y + droite.y * x + haut.y * y, c.z + droite.z * x + haut.z * y,
                .5F + r * sin(angle) + .045F * x * cos(angle), .5F - r * cos(angle) + .045F * x * sin(angle), couleur);
        }
    }

    // ------------------------------------------------------------------ 2. le monde intérieur

    /** Immense symbole au sol, tracé cercle après cercle ; il reste le cœur du domaine. */
    private void symbole(float t) {
        float force = doux(t, SYMBOLE, 0, SYMBOLE + .2F, 1, FIN_DIMENSION, 1, FIN_DIMENSION + .6F, 0);
        if (force <= 0) {
            return;
        }
        bassin(.75F * force * lisse((t - SYMBOLE) / 1.1F) * (1 - lisse((t - VAGUE) / .5F)));
        force *= doux(t, 6.8F, 1, CHAINES, .6F);
        Dessin.absorbant();
        p.set(0, 0, SOL + .02F);
        anneauSymbole("runes_mille", 5.6F, .12F * t, borne((t - SYMBOLE) / .9F), force, true);
        anneauSymbole("dao_trigrammes", 4.3F, -.16F * t, borne((t - SYMBOLE - .15F) / .9F), force, true);
        anneauSymbole("runes_etoile", 3.1F, .1F * t, borne((t - SYMBOLE - .3F) / .9F), force, true);
        anneauSymbole("runes_branches", 1.7F, -.2F * t, borne((t - SYMBOLE - .45F) / .9F), force, true);
        Dessin.additif();
        anneauSymbole("runes_mille", 5.6F, .12F * t, borne((t - SYMBOLE) / .9F), force, false);
        anneauSymbole("dao_trigrammes", 4.3F, -.16F * t, borne((t - SYMBOLE - .15F) / .9F), force, false);
        anneauSymbole("runes_etoile", 3.1F, .1F * t, borne((t - SYMBOLE - .3F) / .9F), force, false);
        anneauSymbole("runes_branches", 1.7F, -.2F * t, borne((t - SYMBOLE - .45F) / .9F), force, false);
    }

    /** Nappe violette qui assombrit le sol sous le symbole. */
    private void bassin(float force) {
        if (force <= 0) {
            return;
        }
        Dessin.translucide();
        d.debutCouleur();
        bande(0, SOL, argb(VIOLET_PROFOND, force), 4.6F, SOL, argb(VIOLET_SOMBRE, force));
        bande(4.6F, SOL, argb(VIOLET_SOMBRE, force), 6.6F, SOL, argb(VIOLET_SOMBRE, 0));
        d.fin();
    }

    /** Anneau du symbole : une seule plaque une fois tracé. */
    private void anneauSymbole(String texture, float r, float angle, float trace, float force, boolean sombre) {
        if (trace <= 0) {
            return;
        }
        d.debut(texture);
        boolean violet = !sombre && texture.equals("runes_etoile");
        int rgb = sombre ? ombre(VIOLET_SOMBRE, .95F * force) : violet ? ENCRE : BLANC;
        float vif = sombre ? 1 : .9F * force;
        u.set(r, 0, 0);
        v.set(0, r, 0);
        if (trace >= 1) {
            u.set(r * cos(angle), r * sin(angle), 0);
            v.set(-r * sin(angle), r * cos(angle), 0);
        }
        for (int passe = 0; passe < (violet ? PASSES : 1); passe++) {
            if (trace < 1) {
                d.disque(p, u, v, angle, trace, rgb, vif);
            } else {
                d.plaque(p, u, v, 0, 0, 1, 1, sombre ? rgb : argb(rgb, vif));
            }
        }
        d.fin();
    }

    /** La grande sphère entre ses mains, puis la miniature de la pose finale. */
    private void spheres(float t) {
        if (t > SPHERE && t < VAGUE + .05F) {
            float naissance = doux(t, SPHERE, 0, EVEIL + .1F, 1);
            float descente = puis(borne((t - DESCENTE) / (VAGUE - DESCENTE)), 1.6F);
            centreSphere.set(0, premierePersonne ? -1.7F : -.72F, 1.12F + .02F * sin(2 * t)).lerp(dantian, descente);
            float rayon = RAYON_SPHERE * naissance * (1 - .85F * descente);
            sphere(t, rayon, lisse((t - SPHERE) / .3F) * lisse((1 - descente) / .15F), lisse((t - EVEIL) / 1),
                borne((t - CONSTELLATIONS) / 1), COTES_SPHERE, NB_ETOILES);
        }
        float force = doux(t, PULSATION + .1F, 0, FIN + .1F, 1, DUREE - 1.1F, 1, DUREE - .1F, 0);
        if (force > 0 && !premierePersonne) {
            corps.point(d, Membre.BRAS_DROIT, -1, 10, 0, centreSphere).add(0, -.04F, .24F + .015F * sin(2.2F * t));
            sphere(t, RAYON_MINIATURE * (.6F + .4F * force), force, 1, 0, 20, 40);
        }
    }

    /**
     * Fenêtre ronde sur un petit cosmos : fond de nuit, nébuleuse, étoiles à plusieurs profondeurs vues à travers le
     * disque (elles glissent quand la caméra tourne), galaxie et constellations.
     *
     * @param eveil part du voile laiteux déjà ouverte, depuis le centre
     * @param trace part des constellations déjà reliée
     */
    private void sphere(float t, float rayon, float force, float eveil, float trace, int cotes, int nbEtoiles) {
        if (rayon <= .01F || force <= 0) {
            return;
        }
        float distance = regard.set(d.camera).sub(centreSphere).length();
        float presence = force * lisse((distance - .7F) / .4F);
        if (presence <= 0) {
            return;
        }
        regard.div(distance);
        sphereU.set(regard).cross(0, 0, -1).normalize();
        sphereV.set(sphereU).cross(regard).negate();
        if (sphereV.z < 0) {
            sphereV.negate();
        }
        rayonSphere = rayon * distance / Mth.sqrt(distance * distance - rayon * rayon);

        Dessin.absorbant();
        d.debut("lueur");
        d.plaque(centreSphere, u.set(sphereU).mul(2.5F * rayon), v.set(sphereV).mul(2.5F * rayon), 0, 0, 1, 1, ombre(VIOLET_SOMBRE, .7F * presence));
        d.fin();
        Dessin.additif();
        d.debut("lueur");
        d.plaque(centreSphere, u, v, 0, 0, 1, 1, argb(VIOLET, .85F * presence));
        d.fin();
        Dessin.translucide();
        d.debutCouleur();
        for (int i = 0; i + 1 < COURONNES_SPHERE.length; i++) {
            couronneSphere(COURONNES_SPHERE[i], COURONNES_SPHERE[i + 1], cotes, presence, eveil);
        }
        d.fin();
        Dessin.additif();
        nebuleuse(t, cotes, presence * eveil);
        d.debut("lueur");
        etoilesSphere(t, presence * eveil, nbEtoiles);
        galaxie(t, presence * lisse(1.6F * eveil - .6F));
        d.plaque(p.set(centreSphere).fma(-.45F * rayonSphere, sphereU).fma(.62F * rayonSphere, sphereV),
            u.set(sphereU).fma(.7F, sphereV).mul(.2F * rayon), v.set(sphereV).fma(-.7F, sphereU).mul(.07F * rayon), 0, 0, 1, 1, argb(BLANC, .8F * presence));
        d.fin();
        if (trace > 0) {
            constellations(t, presence, trace);
        }
    }

    /** Bord violet lumineux, centre laiteux qui s'ouvre sur la nuit. */
    private void couronneSphere(float r0, float r1, int cotes, float force, float eveil) {
        int c0 = teinteSphere(r0, force, eveil);
        int c1 = teinteSphere(r1, force, eveil);
        for (int i = 0; i < cotes; i++) {
            float a0 = Mth.TWO_PI * i / cotes;
            float a1 = Mth.TWO_PI * (i + 1) / cotes;
            d.point(surDisque(r0, a0), c0);
            d.point(surDisque(r0, a1), c0);
            d.point(surDisque(r1, a1), c1);
            d.point(surDisque(r1, a0), c1);
        }
    }

    private Vector3f surDisque(float r, float angle) {
        return p.set(centreSphere).fma(rayonSphere * r * cos(angle), sphereU).fma(rayonSphere * r * sin(angle), sphereV);
    }

    private static int teinteSphere(float r, float force, float eveil) {
        float ouvert = lisse((1.8F * eveil - .8F * r) / .9F);
        int lait = melange(r, 0xB48AFF, VIOLET);
        int nuit = r < .8F ? melange(r / .8F, NUIT, 0x1E0B4C) : r < .97F ? 0x5A28C8 : LAVANDE;
        return argb(melange(ouvert, lait, nuit), r > 1.01F ? 0 : force * Mth.lerp(ouvert, .8F, .97F));
    }

    /** Deux nappes de gaz qui glissent l'une sur l'autre quand la caméra tourne. */
    private void nebuleuse(float t, int cotes, float force) {
        if (force <= 0) {
            return;
        }
        float lacet = (float) Math.atan2(regard.x, -regard.y);
        d.debut("energie");
        for (int nappe = 0; nappe < 2; nappe++) {
            float du = .3F + .37F * nappe + (.22F + .16F * nappe) * lacet + .012F * t;
            float dv = .4F + .3F * nappe + .2F * regard.z;
            float echelle = .2F + .1F * nappe;
            int rgb = nappe == 0 ? 0x8A3CFF : 0x4A3CE0;
            for (int j = 0; j < 2; j++) {
                float r0 = .5F * j;
                float r1 = j == 0 ? .5F : .95F;
                for (int i = 0; i < cotes; i++) {
                    float a0 = Mth.TWO_PI * i / cotes;
                    float a1 = Mth.TWO_PI * (i + 1) / cotes;
                    pointNebuleuse(r0, a0, du, dv, echelle, argb(rgb, .42F * force));
                    pointNebuleuse(r0, a1, du, dv, echelle, argb(rgb, .42F * force));
                    pointNebuleuse(r1, a1, du, dv, echelle, argb(rgb, j == 0 ? .42F * force : 0));
                    pointNebuleuse(r1, a0, du, dv, echelle, argb(rgb, j == 0 ? .42F * force : 0));
                }
            }
        }
        d.fin();
    }

    private void pointNebuleuse(float r, float angle, float du, float dv, float echelle, int couleur) {
        surDisque(r, angle);
        d.point(p.x, p.y, p.z, du + echelle * r * cos(angle), dv - echelle * r * sin(angle), couleur);
    }

    /** Étoile vue à travers le disque de la sphère, éteinte à l'approche du bord. */
    private void astre(Vector3f lieu, float taille, int rgb, float force) {
        if (!projeter(lieu, centreSphere, regard, p)) {
            return;
        }
        float bord = lisse((.96F - p.distance(centreSphere) / rayonSphere) / .14F);
        if (bord > 0) {
            float r = taille * d.camera.distance(p) / d.camera.distance(lieu);
            d.plaque(p, u.set(sphereU).mul(r), v.set(sphereV).mul(r), 0, 0, 1, 1, argb(rgb, force * bord));
        }
    }

    private void etoilesSphere(float t, float force, int nombre) {
        float tour = .05F * t;
        for (int i = 0; i < nombre && force > 0; i++) {
            Grain e = etoiles[i];
            a.set(e.lieu).rotateZ(tour).mul(e.portee * rayonSphere);
            float fond = -a.dot(regard) / rayonSphere;
            if (fond > 0) {
                float scintille = .7F + .3F * sin(e.duree * t + i);
                astre(b.set(centreSphere).add(a), 1.5F * e.taille * rayonSphere * (1 + .5F * fond), e.rgb, force * lisse(fond / .4F) * scintille);
            }
        }
    }

    /** Petite spirale inclinée, au cœur doré. */
    private void galaxie(float t, float force) {
        if (force <= 0) {
            return;
        }
        for (int i = 0; i < NB_GALAXIE + 3; i++) {
            boolean coeur = i >= NB_GALAXIE;
            Grain g = galaxie[coeur ? 0 : i];
            a.set(g.lieu).rotateZ(.35F * t).mul(coeur ? 0 : rayonSphere).rotateX(.95F).rotateY(.35F);
            b.set(centreSphere).add(a).add(.12F * rayonSphere, .25F * rayonSphere, -.02F * rayonSphere);
            if (coeur) {
                int k = i - NB_GALAXIE;
                astre(b, rayonSphere * (.6F - .22F * k), k == 0 ? VIOLET : k == 1 ? OR : BLANC, force * (.3F + .12F * k));
            } else {
                astre(b, 1.15F * g.taille * rayonSphere, g.rgb, .5F * force);
            }
        }
    }

    /** Étoiles reliées par des traits fins, qui se tracent l'un après l'autre. */
    private void constellations(float t, float force, float trace) {
        float avance = trace * TRAITS.length;
        d.debut("halo");
        for (int k = 0; k < TRAITS.length; k++) {
            float s = borne(avance - k);
            placerAstre(TRAITS[k][0], a);
            placerAstre(TRAITS[k][1], b).sub(a).mul(s).add(a);
            if (s > 0 && projeter(a, centreSphere, regard, p) && projeter(b, centreSphere, regard, q)) {
                trait(p, q, .012F * rayonSphere / RAYON_SPHERE, argb(OR_CLAIR, .75F * force));
            }
        }
        d.fin();
        d.debut("lueur");
        for (int k = 0; k < ASTRES.length; k++) {
            float s = lisse(avance - k + 1);
            float bat = 1 + .15F * sin(2.3F * t + 1.7F * k);
            astre(placerAstre(k, b), .13F * rayonSphere * bat, OR, .8F * force * s);
            astre(b, .06F * rayonSphere * bat, BLANC, force * s);
        }
        d.fin();
    }

    private Vector3f placerAstre(int k, Vector3f sortie) {
        float[] c = ASTRES[k];
        return sortie.set(c[0], c[2] + .1F, c[1]).mul(rayonSphere).add(centreSphere);
    }

    // ------------------------------------------------------------------ 3. le domaine de l'âme

    /** Rayon atteint par la vague violette. */
    private static float etendue(float t) {
        return RAYON_DOMAINE * lisse((t - VAGUE) / 1.15F);
    }

    private static float domaine(float t) {
        return doux(t, VAGUE, 0, VAGUE + .15F, 1, FIN_DIMENSION, 1, OUVERTURE, .96F, RETOUR, .96F, PULSATION + .2F, 0);
    }

    /** Opacité de la dimension spirituelle. */
    private static float dimension(float t) {
        return doux(t, DIMENSION, 0, 7.15F, 1, FIN_DIMENSION - .1F, 1, FIN_DIMENSION + .65F, 0);
    }

    /** La dimension n'existe que pour qui se trouve dedans. */
    private float dedans() {
        return lisse((RAYON_DOMAINE - .5F - d.camera.length()) / 2);
    }

    /** Miroir d'encre violette qui recouvre le terrain, avec des étoiles dans sa profondeur. */
    private void solDuDomaine(float t) {
        float force = domaine(t);
        float r = etendue(t);
        if (force <= 0 || r <= .1F) {
            return;
        }
        float voile = dimension(t);
        Dessin.translucide();
        d.debutCouleur();
        for (int j = 0; j + 1 < BANDES_SOL.length; j++) {
            for (int i = 0; i < COTES_DOMAINE; i++) {
                pointSol(i, BANDES_SOL[j], r, force, voile);
                pointSol(i + 1, BANDES_SOL[j], r, force, voile);
                pointSol(i + 1, BANDES_SOL[j + 1], r, force, voile);
                pointSol(i, BANDES_SOL[j + 1], r, force, voile);
            }
        }
        d.fin();
        Dessin.additif();
        d.debut("lueur");
        b.set(0, 0, SOL);
        a.set(0, 0, 1);
        for (int i = 0; i < NB_ABYSSE; i++) {
            Grain e = abysse[i];
            if (visible(p.set(e.lieu).sub(d.camera), .5F) && projeter(e.lieu, b, a, p)) {
                float vif = force * lisse((r - p.length()) / 1.5F) * (.7F + .3F * sin(e.duree * t + i));
                lueurAuSol(e.taille, argb(e.rgb, vif));
            }
        }
        d.fin();
    }

    /** Lueur vue en {@link #p} au sol, avancée vers la caméra pour ne pas s'y enfoncer. */
    private void lueurAuSol(float rayon, int couleur) {
        float avance = Math.min(.5F, 1.3F * rayon / Math.max(.2F, d.camera.z));
        p.lerp(d.camera, avance);
        d.lueur(p.x, p.y, p.z, rayon, couleur);
    }

    private void pointSol(int i, float part, float r, float force, float voile) {
        float angle = Mth.TWO_PI * i / COTES_DOMAINE;
        int rgb = part < .6F ? melange(part / .6F, 0x2A1064, NUIT) : melange((part - .6F) / .4F, NUIT, VIOLET_PROFOND);
        float bord = part >= 1 ? Math.max(borne(1.2F - r / RAYON_DOMAINE), voile) : 1;
        d.point(part * r * cos(angle), part * r * sin(angle), SOL, argb(rgb, .93F * force * bord));
    }

    /** Crête lumineuse de la vague : un rideau bas qui court sur le sol. */
    private void frontDeVague(float t) {
        float r = etendue(t);
        float force = lin(t, VAGUE, 0, VAGUE + .12F, 1, 6.8F, .8F, 7.15F, 0);
        if (force <= 0) {
            return;
        }
        anneauDeLumiere(r, 1.1F + .5F * borne(r / 8), force);
    }

    /** Anneau au sol surmonté d'un rideau, violet avec un liseré d'or. */
    private void anneauDeLumiere(float r, float hauteur, float force) {
        Dessin.absorbant();
        d.debutCouleur();
        bande(r, SOL + .03F, ombre(VIOLET_SOMBRE, .7F * force), r + .1F, hauteur, 0xFF000000);
        d.fin();
        Dessin.additif();
        d.debutCouleur();
        bande(Math.max(0, r - 2.2F), SOL + .03F, argb(VIOLET, 0), r - .12F * Math.min(1, r), SOL + .03F, argb(VIOLET, .7F * force));
        bande(r - .12F * Math.min(1, r), SOL + .03F, argb(OR, .9F * force), r, SOL + .04F, argb(OR, .9F * force));
        bande(r, SOL + .03F, argb(VIOLET, .85F * force), r + .1F, hauteur, argb(VIOLET, 0));
        d.fin();
    }

    private void bande(float r0, float z0, int c0, float r1, float z1, int c1) {
        for (int i = 0; i < COTES_DOMAINE; i++) {
            float a0 = Mth.TWO_PI * i / COTES_DOMAINE;
            float a1 = Mth.TWO_PI * (i + 1) / COTES_DOMAINE;
            d.point(r0 * cos(a0), r0 * sin(a0), z0, c0);
            d.point(r0 * cos(a1), r0 * sin(a1), z0, c0);
            d.point(r1 * cos(a1), r1 * sin(a1), z1, c1);
            d.point(r1 * cos(a0), r1 * sin(a0), z1, c1);
        }
    }

    /** Voûte du domaine, où les étoiles tracent de longs arcs autour d'un pôle dressé derrière le joueur. */
    private void dome(float t) {
        float force = dimension(t) * dedans();
        if (force <= 0) {
            return;
        }
        Dessin.translucide();
        d.debutCouleur();
        voute(t, force, false);
        d.fin();
        Dessin.additif();
        d.debut("energie");
        voute(t, force, true);
        d.fin();
        d.debut("halo");
        float allonge = lisse((t - DIMENSION) / 1.6F);
        for (Arc arc : arcs) {
            float tete = arc.phase + .16F * t;
            if (!visible(vers(arc.ecart, tete - .5F * arc.longueur, p).sub(d.camera), .35F)) {
                continue;
            }
            for (int i = 0; i < traine.length; i++) {
                vers(arc.ecart, tete - allonge * arc.longueur * i / (traine.length - 1), traine[i]);
            }
            float vif = force * lisse(traine[0].z / 2.5F);
            d.ruban(traine, s -> .06F * (1 - .6F * s), s -> argb(arc.rgb, .85F * vif * (1 - s)));
        }
        d.fin();
        d.debut("lueur");
        for (Arc arc : arcs) {
            vers(arc.ecart, arc.phase + .16F * t, p);
            if (p.z > 0 && visible(a.set(p).sub(d.camera), .45F)) {
                d.lueur(p.x, p.y, p.z, .2F, argb(BLANC, force * lisse(p.z / 2.5F)));
            }
        }
        d.fin();
    }

    /** Point de la voûte à {@code ecart} radians du pôle. */
    private static Vector3f vers(float ecart, float angle, Vector3f sortie) {
        float r = sin(ecart);
        float h = r * sin(angle);
        return sortie.set(r * cos(angle), cos(ecart) * cos(POLE) - h * sin(POLE), cos(ecart) * sin(POLE) + h * cos(POLE)).mul(RAYON_DOMAINE * .97F);
    }

    private void voute(float t, float force, boolean gaz) {
        int pas = 2;
        int secteurs = COTES_DOMAINE / pas;
        for (int j = 0; j < COURONNES_DOME; j++) {
            for (int i = 0; i < secteurs; i++) {
                float angle = Mth.TWO_PI * (i + .5F) / secteurs;
                float b0 = Mth.HALF_PI * (j + .5F) / COURONNES_DOME;
                p.set(cos(b0) * cos(angle), cos(b0) * sin(angle), sin(b0)).mul(RAYON_DOMAINE).sub(d.camera);
                if (visible(p, .2F)) {
                    pointVoute(t, i, j, secteurs, force, gaz);
                    pointVoute(t, i + 1, j, secteurs, force, gaz);
                    pointVoute(t, i + 1, j + 1, secteurs, force, gaz);
                    pointVoute(t, i, j + 1, secteurs, force, gaz);
                }
            }
        }
    }

    private void pointVoute(float t, int i, int j, int secteurs, float force, boolean gaz) {
        float angle = Mth.TWO_PI * i / secteurs;
        float k = (float) j / COURONNES_DOME;
        float b0 = Mth.HALF_PI * k;
        float r = RAYON_DOMAINE * (gaz ? .985F : 1);
        float x = r * cos(b0) * cos(angle);
        float y = r * cos(b0) * sin(angle);
        float z = r * sin(b0) + SOL;
        if (gaz) {
            // le gaz s'enroule autour du pôle
            float pres = borne(1 - p.set(x, y, z).distance(vers(0, 0, q)) / 15);
            float s = (1 - k) * .55F;
            d.point(x, y, z, .5F + s * cos(angle + 1.5F * k + .02F * t), .5F + s * sin(angle + 1.5F * k + .02F * t),
                argb(0x7A3CFF, force * (.06F + .32F * pres) * lisse(k * 5)));
        } else {
            int rgb = k < .34F ? melange(k / .34F, VIOLET_PROFOND, 0x22095A) : melange((k - .34F) / .5F, 0x22095A, NUIT);
            d.point(x, y, z, argb(rgb, .985F * force));
        }
    }

    // ------------------------------------------------------------------ portes : éléments communs

    private int teinte(int rgb, float force, float z) {
        return argb(rgb, opacite * force * lisse((revele - z) / 1.2F));
    }

    private void sommet(Repere r, float x, float y, float z, int rgb, float force) {
        d.point(r.point(x, y, z, p), teinte(rgb, force, z));
    }

    /** Boîte dont seules les faces tournées vers la caméra sont tracées ; plus sombre sur les côtés et en bas. */
    private void boite(Repere r, float x0, float x1, float y0, float y1, float z0, float z1, int rgb, float force) {
        int bas = melange(.35F, rgb, NUIT);
        if (r.oeil.y < y0 || r.oeil.y > y1) {
            float y = r.oeil.y < y0 ? y0 : y1;
            sommet(r, x0, y, z0, bas, force);
            sommet(r, x1, y, z0, bas, force);
            sommet(r, x1, y, z1, rgb, force);
            sommet(r, x0, y, z1, rgb, force);
        }
        int cote = melange(.45F, rgb, NUIT);
        if (r.oeil.x < x0 || r.oeil.x > x1) {
            float x = r.oeil.x < x0 ? x0 : x1;
            sommet(r, x, y0, z0, cote, force);
            sommet(r, x, y1, z0, cote, force);
            sommet(r, x, y1, z1, cote, force);
            sommet(r, x, y0, z1, cote, force);
        }
        if (r.oeil.z < z0 || r.oeil.z > z1) {
            float z = r.oeil.z < z0 ? z0 : z1;
            int plat = r.oeil.z < z0 ? melange(.6F, rgb, NUIT) : melange(.25F, rgb, LAVANDE);
            sommet(r, x0, y0, z, plat, force);
            sommet(r, x1, y0, z, plat, force);
            sommet(r, x1, y1, z, plat, force);
            sommet(r, x0, y1, z, plat, force);
        }
    }

    /** Hauteur du bord d'un toit chinois : les coins se relèvent. */
    private static float releve(float s, float levee) {
        return levee * puis(Math.abs(s), 3);
    }

    /** Toit à deux pentes : faîte de demi-longueur {@code faite}, bord de demi-longueur {@code demi} aux coins relevés. */
    private void toit(Repere r, float cx, float demi, float faite, float prof, float zBord, float zFaite, float levee, int n, int rgb, float force) {
        for (int pente = -1; pente <= 1; pente += 2) {
            for (int j = 0; j < 2; j++) {
                for (int i = 0; i < n; i++) {
                    int c0 = melange(.55F * j, melange(.45F, rgb, NUIT), rgb);
                    int c1 = melange(.55F * (j + 1), melange(.45F, rgb, NUIT), rgb);
                    sommetToit(r, cx, demi, faite, pente * prof, zBord, zFaite, levee, 2F * i / n - 1, j / 2F, c0, force);
                    sommetToit(r, cx, demi, faite, pente * prof, zBord, zFaite, levee, 2F * (i + 1) / n - 1, j / 2F, c0, force);
                    sommetToit(r, cx, demi, faite, pente * prof, zBord, zFaite, levee, 2F * (i + 1) / n - 1, (j + 1) / 2F, c1, force);
                    sommetToit(r, cx, demi, faite, pente * prof, zBord, zFaite, levee, 2F * i / n - 1, (j + 1) / 2F, c1, force);
                }
            }
        }
    }

    private void sommetToit(Repere r, float cx, float demi, float faite, float prof, float zBord, float zFaite, float levee, float s, float k, int rgb,
        float force) {
        placerToit(r, cx, demi, faite, prof, zBord, zFaite, levee, s, k, p);
        d.point(p, teinte(rgb, force, Mth.lerp(k, zBord, zFaite)));
    }

    /** Point d'une pente : {@code s} de -1 à 1 en largeur, {@code k} de 0 (bord) à 1 (faîte), avec une pente creuse. */
    private void placerToit(Repere r, float cx, float demi, float faite, float prof, float zBord, float zFaite, float levee, float s, float k, Vector3f sortie) {
        float creux = Mth.lerp(k, k * k, k) * (zFaite - zBord);
        r.point(cx + s * Mth.lerp(k, demi, faite), prof * (1 - k), zBord + creux + releve(s, levee) * (1 - .75F * k), sortie);
    }

    /** Arêtes lumineuses du toit : bord avant, faîte et coins. */
    private void aretesToit(Repere r, float cx, float demi, float faite, float prof, float zBord, float zFaite, float levee, int n, float largeur, float force) {
        float avant = r.oeil.y < 0 ? -prof : prof;
        for (int bord = 0; bord < 2; bord++) {
            for (int i = 0; i < n; i++) {
                placerToit(r, cx, demi, faite, avant, zBord, zFaite, levee, 2F * i / n - 1, bord, a);
                placerToit(r, cx, demi, faite, avant, zBord, zFaite, levee, 2F * (i + 1) / n - 1, bord, b);
                trait(a, b, largeur, teinte(bord == 0 ? OR : LAVANDE, force, bord == 0 ? zBord : zFaite));
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            for (int k = 0; k < 2; k++) {
                placerToit(r, cx, demi, faite, avant, zBord, zFaite, levee, s, k / 2F, a);
                placerToit(r, cx, demi, faite, avant, zBord, zFaite, levee, s, (k + 1) / 2F, b);
                trait(a, b, largeur, teinte(LAVANDE, force, zBord));
            }
        }
    }

    private void arete(Repere r, float x0, float y0, float z0, float x1, float y1, float z1, float largeur, int rgb, float force) {
        trait(r.point(x0, y0, z0, a), r.point(x1, y1, z1, b), largeur, teinte(rgb, force, Math.min(z0, z1)));
    }

    /** Place le battant du côté {@code cote} d'une porte : son repère part du gond, sa largeur va vers le milieu. */
    private void placerBattant(Repere porte, int cote, float gond, float y, float angle) {
        battant.taille = porte.taille;
        porte.point(cote * gond, y, 0, battant.origine);
        battant.large.set(porte.large).mul(-cote * cos(angle)).fma(-sin(angle), porte.fond);
        battant.fond.set(porte.fond).mul(cos(angle)).fma(-cote * sin(angle), porte.large);
        battant.viser(d.camera);
    }

    // ------------------------------------------------------------------ portes spectrales et chaînes

    private float presencePorte(float t, int i) {
        float debut = PORTES + .09F * i;
        return doux(t, debut, 0, debut + .55F, 1, FIN_DIMENSION, 1, FIN_DIMENSION + .5F, 0);
    }

    private boolean porteVisible(int i) {
        return visible(p.set(portes[i].origine).add(0, 0, 1.4F).sub(d.camera), .2F);
    }

    private void portesSpectrales(float t) {
        if (t < PORTES || t > FIN_DIMENSION + .5F) {
            return;
        }
        for (int i = 0; i < portes.length; i++) {
            opacite = presencePorte(t, i) * lisse((portes[i].origine.distance(d.camera) - 2) / 1.5F);
            if (opacite <= 0 || !porteVisible(i)) {
                continue;
            }
            revele = 5 * opacite;
            float ouvert = .75F * lisse((t - CHAINES + .25F) / .5F);
            porteSpectrale(portes[i], ouvert);
        }
    }

    private void porteSpectrale(Repere r, float ouvert) {
        r.viser(d.camera);
        Dessin.additif();
        d.debut("lueur");
        halo(r.point(0, .2F, 1.4F, a), -.2F, 2.3F, argb(VIOLET, .55F * opacite));
        d.fin();
        Dessin.translucide();
        d.debutCouleur();
        boite(r, -.8F, .8F, .05F, .1F, .05F, 2.2F, 0x7A48E8, .55F);
        for (int cote = -1; cote <= 1; cote += 2) {
            boite(r, cote * .92F - .12F, cote * .92F + .12F, -.12F, .12F, 0, 2.55F, VIOLET, .7F);
        }
        boite(r, -1.25F, 1.25F, -.1F, .1F, 2.12F, 2.32F, VIOLET, .75F);
        toit(r, 0, 1.55F, 1, .5F, 2.5F, 3, .32F, 6, 0x7A3CE8, .75F);
        for (int cote = -1; cote <= 1; cote += 2) {
            placerBattant(r, cote, .8F, -.02F, ouvert);
            boite(battant, 0, .79F, -.03F, .03F, .05F, 2.1F, VIOLET_PROFOND, .7F);
        }
        d.fin();
        Dessin.additif();
        d.debut("halo");
        aretesToit(r, 0, 1.55F, 1, .5F, 2.5F, 3, .32F, 6, .035F, 1);
        for (int cote = -1; cote <= 1; cote += 2) {
            arete(r, cote * .8F, -.12F, 0, cote * .8F, -.12F, 2.12F, .022F, LAVANDE, .9F);
            arete(r, cote * 1.04F, -.12F, 0, cote * 1.04F, -.12F, 2.5F, .022F, LAVANDE, .9F);
            arete(r, -1.25F, -.1F, 2.22F + .1F * cote, 1.25F, -.1F, 2.22F + .1F * cote, .022F, LAVANDE, .9F);
            placerBattant(r, cote, .8F, -.02F, ouvert);
            arete(battant, .77F, -.04F, .08F, .77F, -.04F, 2.08F, .02F, OR, .9F);
            arete(battant, .12F, -.04F, 1.1F, .66F, -.04F, 1.1F, .014F, LAVANDE, .7F);
            arete(battant, .12F, -.04F, 1.85F, .66F, -.04F, 1.85F, .014F, LAVANDE, .7F);
        }
        d.fin();
        d.debut("lueur");
        halo(r.point(0, 0, 1.2F, a), .1F, .7F, argb(LAVANDE, .8F * opacite * ouvert));
        d.fin();
    }

    /** Chaînes de lumière, des portes au dantian : elles se déroulent en pendant, puis se tendent d'un coup. */
    private void chaines(float t) {
        if (t < CHAINES || t > FIN_DIMENSION + .3F) {
            return;
        }
        float force = lisse((FIN_DIMENSION + .3F - t) / .5F);
        float tendu = lisse((t - TENSION + .12F) / .14F);
        float choc = lin(t, TENSION, 0, TENSION + .05F, 1, TENSION + .6F, 0);
        if (!premierePersonne) {
            attache(t, force * lisse((t - TENSION + .5F) / .4F), choc);
        }
        d.debut("halo");
        for (int i = 0; i < portes.length; i++) {
            if (!porteVisible(i)) {
                continue;
            }
            float avance = lisse((t - CHAINES - .05F * i) / .55F);
            float creux = Mth.lerp(tendu, .75F, .06F) + .05F * choc * sin(60 * t + i);
            for (int k = 0; k < MAILLONS && avance > 0; k++) {
                float s = (k + .5F) / MAILLONS;
                float vif = force * lisse((avance * (MAILLONS + 2) - k) / 2);
                if (vif > 0) {
                    maillon(i, k, s, creux, vif, .5F * choc + borne(1 - Math.abs(fract(s - 1.1F * t) - .5F) / .12F));
                }
            }
        }
        d.fin();
    }

    private Vector3f surChaine(int porte, float s, float creux, Vector3f sortie) {
        Repere r = portes[porte];
        r.point(0, -.05F, 1.25F, sortie).lerp(q.set(dantian).fma(.26F, r.fond), s);
        return sortie.sub(0, 0, creux * 4 * s * (1 - s));
    }

    /** Un maillon : de face en ovale, le suivant par la tranche. */
    private void maillon(int porte, int k, float s, float creux, float force, float eclat) {
        float demi = .64F / MAILLONS;
        surChaine(porte, s - demi, creux, a);
        surChaine(porte, s + demi, creux, b);
        int couleur = argb(melange(eclat, 0xB890FF, 0xFFF0D8), force * recul(a, .7F, 1.6F));
        if (k % 2 == 1) {
            trait(a, b, .038F, couleur);
            return;
        }
        u.set(b).sub(a).cross(vue.set(d.camera).sub(a)).normalize(.075F);
        for (int i = 0; i < maillon.length; i++) {
            int j = i % 6;
            float le = j == 0 ? 0 : j == 3 ? 1 : j == 1 || j == 5 ? .2F : .8F;
            float cote = j == 0 || j == 3 ? 0 : j < 3 ? 1 : -1;
            maillon[i].set(a).lerp(b, le).fma(cote, u);
        }
        d.ruban(maillon, x -> .024F, x -> couleur);
    }

    /** Sceau autour de la taille, où se nouent les chaînes. */
    private void attache(float t, float force, float choc) {
        if (force <= 0) {
            return;
        }
        float r = .85F + .12F * choc;
        float angle = .9F * t;
        // penché vers l'avant, pour que les runes se lisent
        u.set(r * cos(angle), r * sin(angle) * .85F, r * sin(angle) * .5F);
        v.set(-r * sin(angle), r * cos(angle) * .85F, r * cos(angle) * .5F);
        d.debut("runes_branches");
        d.plaque(dantian, u, v, 0, 0, 1, 1, argb(BLANC, force));
        d.fin();
        Dessin.absorbant();
        d.debut("lueur");
        halo(dantian, .34F, .45F + .4F * choc, ombre(VIOLET_PROFOND, force));
        d.fin();
        Dessin.additif();
        d.debut("lueur");
        halo(dantian, .35F, .4F + .4F * choc, argb(VIOLET, .8F * force));
        halo(dantian, .37F, .16F + .12F * choc, argb(OR_CLAIR, .9F * force));
        d.fin();
    }

    // ------------------------------------------------------------------ 4. la porte monumentale

    /** Elle se dresse derrière lui, puis rétrécit en glissant dans son dantian. */
    private void placerMonument(float t) {
        float k = lisse((t - RETOUR) / (PULSATION - RETOUR));
        monument.taille = Mth.lerp(puis(k, .8F), 1, .02F);
        monument.origine.set(0, DISTANCE_MONUMENT * (1 - k), SOL).lerp(q.set(dantian.x, 0, dantian.z), puis(k, 1.5F));
        monument.origine.y = DISTANCE_MONUMENT * (1 - k);
        monument.viser(d.camera);
    }

    private static float ouverture(float t) {
        return OUVERT * doux(t, OUVERTURE, 0, OUVERTURE + .85F, 1, FERMETURE, 1, FERMETURE + .36F, 0);
    }

    private void monument(float t) {
        if (t < MONUMENT || t > PULSATION) {
            return;
        }
        opacite = lisse((t - MONUMENT) / .3F) * lisse((PULSATION - t) / .08F);
        revele = 11 * lisse((t - MONUMENT) / .75F);
        float angle = ouverture(t);
        float lumiere = angle / OUVERT;
        Repere r = monument;
        Dessin.absorbant();
        d.debut("lueur");
        halo(r.point(0, .5F, 4, a), -.5F, 7 * r.taille, ombre(VIOLET_SOMBRE, .75F * opacite));
        d.fin();
        Dessin.additif();
        d.debut("lueur");
        halo(a, -.5F, 7 * r.taille, argb(VIOLET, (.45F + .25F * lumiere) * opacite));
        d.fin();
        boolean devant = r.oeil.y < -.3F;
        if (devant && angle > 0) {
            interieur(t, lumiere);
        }
        // la profondeur est écrite : l'ordre des volumes ne compte plus, quel que soit l'angle de vue
        Dessin.translucide();
        RenderSystem.depthMask(true);
        d.debutCouleur();
        structure(r);
        battants(angle, lumiere);
        d.fin();
        RenderSystem.depthMask(false);
        Dessin.additif();
        ornements(r);
        ornementsBattants(angle);
        lumiereDeLaPorte(t, lumiere);
    }

    /** Socle, colonnes, poutres, consoles et toits. */
    private void structure(Repere r) {
        boite(r, -4.5F, 4.5F, -.9F, .9F, 0, .3F, 0x4A2490, .97F);
        boite(r, -2.7F, 2.7F, -1.4F, -.9F, 0, .15F, 0x5A30A4, .97F);
        for (int cote = -1; cote <= 1; cote += 2) {
            colonne(r, cote * 2.5F, .36F, .3F, 6.4F);
            boite(r, cote * 2.5F - .5F, cote * 2.5F + .5F, -.5F, .5F, .3F, .7F, 0x6A3CC0, .97F);
            colonne(r, cote * 4.05F, .24F, .3F, 4.6F);
            boite(r, cote * 4.05F - .34F, cote * 4.05F + .34F, -.34F, .34F, .3F, .6F, 0x6A3CC0, .97F);
            boite(r, cote * 3.3F - .7F, cote * 3.3F + .7F, -.06F, .06F, .3F, 4.2F, 0x2C1266, .95F);
            boite(r, cote * 3.35F - 1, cote * 3.35F + 1, -.24F, .24F, 4.1F, 4.45F, 0x6A3CC0, .97F);
            toit(r, cote * 3.75F, 1.35F, .85F, .85F, 4.6F, 5.25F, .4F, 6, 0x5E32C8, .97F);
        }
        boite(r, -2.9F, 2.9F, -.4F, .4F, LINTEAU, 5.75F, 0x7444D0, .97F);
        boite(r, -2.2F, 2.2F, -.2F, .2F, 5.75F, 6.4F, 0x2C1266, .97F);
        boite(r, -3.2F, 3.2F, -.45F, .45F, 6.4F, 6.7F, 0x7444D0, .97F);
        for (int i = -3; i <= 3; i++) {
            boite(r, i - .16F, i + .16F, -.75F, .75F, 6.7F, 6.95F, 0x8A58E0, .97F);
        }
        toit(r, 0, 4.2F, 2.7F, 1.5F, 6.9F, 8.3F, .75F, 10, 0x5E32C8, .97F);
    }

    /** Colonne ronde : demi-tour visible, éclairée par le milieu. */
    private void colonne(Repere r, float x, float rayon, float z0, float z1) {
        float face = (float) Math.atan2(r.oeil.y, r.oeil.x - x);
        for (int i = 0; i < 6; i++) {
            float a0 = Mth.PI * (i / 6F - .5F);
            float a1 = Mth.PI * ((i + 1) / 6F - .5F);
            int c0 = melange(cos(a0), 0x2E1470, 0xA070F0);
            int c1 = melange(cos(a1), 0x2E1470, 0xA070F0);
            sommet(r, x + rayon * cos(face + a0), rayon * sin(face + a0), z0, c0, .97F);
            sommet(r, x + rayon * cos(face + a1), rayon * sin(face + a1), z0, c1, .97F);
            sommet(r, x + rayon * cos(face + a1), rayon * sin(face + a1), z1, c1, .97F);
            sommet(r, x + rayon * cos(face + a0), rayon * sin(face + a0), z1, c0, .97F);
        }
    }

    private void battants(float angle, float lumiere) {
        for (int cote = -1; cote <= 1; cote += 2) {
            placerBattant(monument, cote, DEMI_BAIE, -.05F, angle);
            // la face intérieure reçoit la lumière de la baie
            int rgb = battant.oeil.y > 0 ? melange(.5F * lumiere, 0x4A2098, 0xA078FF) : 0x4E22A0;
            boite(battant, 0, DEMI_BAIE - .02F, -.09F, .09F, SEUIL, LINTEAU, rgb, .97F);
        }
    }

    private void ornements(Repere r) {
        float y = r.oeil.y < 0 ? -1 : 1;
        d.debut("halo");
        aretesToit(r, 0, 4.2F, 2.7F, 1.5F, 6.9F, 8.3F, .75F, 10, .07F * r.taille, 1);
        for (int i = -5; i <= 5; i++) {
            placerToit(r, 0, 4.2F, 2.7F, y * 1.5F, 6.93F, 8.33F, .75F, i / 6F, 0, a);
            placerToit(r, 0, 4.2F, 2.7F, y * 1.5F, 6.93F, 8.33F, .75F, i / 6F, .5F, b);
            trait(a, b, .03F * r.taille, teinte(LAVANDE, .4F, 7));
            placerToit(r, 0, 4.2F, 2.7F, y * 1.5F, 6.93F, 8.33F, .75F, i / 6F, 1, a);
            trait(b, a, .03F * r.taille, teinte(LAVANDE, .4F, 7.5F));
        }
        arete(r, -2.9F, y * .42F, 5.32F, 2.9F, y * .42F, 5.32F, .035F * r.taille, OR, .9F);
        arete(r, -2.9F, y * .42F, 5.73F, 2.9F, y * .42F, 5.73F, .035F * r.taille, OR, .9F);
        arete(r, -3.2F, y * .47F, 6.42F, 3.2F, y * .47F, 6.42F, .035F * r.taille, LAVANDE, .9F);
        arete(r, -4.5F, y * .92F, .3F, 4.5F, y * .92F, .3F, .04F * r.taille, LAVANDE, .8F);
        for (int cote = -1; cote <= 1; cote += 2) {
            aretesToit(r, cote * 3.75F, 1.35F, .85F, .85F, 4.6F, 5.25F, .4F, 6, .05F * r.taille, .9F);
            arete(r, cote * (DEMI_BAIE + .02F), y * .12F, SEUIL, cote * (DEMI_BAIE + .02F), y * .12F, LINTEAU, .045F * r.taille, OR, .8F);
            // treillis des panneaux latéraux
            for (int k = 0; k < 4; k++) {
                float z = .75F + .8F * k;
                arete(r, cote * 3.3F - .5F, y * .08F, z, cote * 3.3F + .5F, y * .08F, z + .8F, .022F * r.taille, VIOLET, .9F);
                arete(r, cote * 3.3F + .5F, y * .08F, z, cote * 3.3F - .5F, y * .08F, z + .8F, .022F * r.taille, VIOLET, .9F);
            }
        }
        d.fin();
        d.debut("runes_branches");
        for (int i = -2; i <= 2; i++) {
            u.set(r.large).mul(-y * .26F * r.taille);
            glyphe(r.point(.85F * i, y * .23F, 6.07F, a), u, v.set(0, 0, .26F * r.taille), i + 5, teinte(OR_CLAIR, 1, 6));
            glyphe(a, u, v, i + 5, teinte(OR_CLAIR, .6F, 6));
        }
        d.fin();
    }

    /** Sceau partagé entre les deux battants, clous, heurtoirs et cadres, sur leur face extérieure. */
    private void ornementsBattants(float angle) {
        for (int cote = -1; cote <= 1; cote += 2) {
            placerBattant(monument, cote, DEMI_BAIE, -.05F, angle);
            if (battant.oeil.y > -.09F) {
                continue;
            }
            float echelle = battant.taille;
            float y = -.11F;
            demiSceau("runes_trigrammes", cote, y, 1.5F);
            demiSceau("runes_etoile", cote, y, .85F);
            d.debut("lueur");
            for (int i = 0; i < 4; i++) {
                for (int j = 0; j < 7; j++) {
                    if (j < 2 || j > 5) {
                        clou(.3F + .5F * i, y, .75F + .67F * j, echelle);
                    }
                }
            }
            battant.point(DEMI_BAIE - .42F, y - .06F, 2.25F, a);
            d.plaque(a, u.set(battant.large).mul(.3F * echelle), v.set(0, 0, .3F * echelle), 0, 0, 1, 1, teinte(OR, 1, 2));
            d.plaque(a, u.mul(.5F), v.mul(.5F), 0, 0, 1, 1, teinte(OR_CLAIR, 1, 2));
            d.fin();
            d.debut("halo");
            arete(battant, .06F, y, SEUIL + .06F, .06F, y, LINTEAU - .06F, .03F * echelle, LAVANDE, .8F);
            arete(battant, DEMI_BAIE - .06F, y, SEUIL + .06F, DEMI_BAIE - .06F, y, LINTEAU - .06F, .035F * echelle, OR, .9F);
            arete(battant, .06F, y, SEUIL + .06F, DEMI_BAIE - .06F, y, SEUIL + .06F, .03F * echelle, LAVANDE, .8F);
            arete(battant, .06F, y, LINTEAU - .08F, DEMI_BAIE - .06F, y, LINTEAU - .08F, .03F * echelle, LAVANDE, .8F);
            for (int i = 0; i < 8; i++) {
                float a0 = Mth.TWO_PI * i / 8;
                float a1 = Mth.TWO_PI * (i + 1) / 8;
                arete(battant, DEMI_BAIE - .42F + .17F * sin(a0), y - .07F, 2.05F + .19F * cos(a0),
                    DEMI_BAIE - .42F + .17F * sin(a1), y - .07F, 2.05F + .19F * cos(a1), .035F * echelle, OR_CLAIR, 1);
            }
            d.fin();
        }
    }

    private void clou(float x, float y, float z, float echelle) {
        d.plaque(battant.point(x, y, z, a), u.set(battant.large).mul(.13F * echelle), v.set(0, 0, .13F * echelle), 0, 0, 1, 1, teinte(OR_CLAIR, .95F, z));
    }

    /** Moitié d'un sceau centré sur la jonction des battants. */
    private void demiSceau(String texture, int cote, float y, float r) {
        battant.point(DEMI_BAIE - r / 2, y, 2.95F, a);
        u.set(battant.large).mul(cote * -.5F * r * battant.taille);
        v.set(0, 0, r * battant.taille);
        d.debut(texture);
        float u0 = cote > 0 ? .5F : 0;
        d.plaque(a, u, v, u0, 0, u0 + .5F, 1, teinte(OR_CLAIR, 1, 2));
        d.fin();
    }

    /** Couloir de lumière vu à travers la baie : cadres successifs de plus en plus clairs, étoiles et tourbillon. */
    private void interieur(float t, float lumiere) {
        Repere r = monument;
        Dessin.translucide();
        d.debutCouleur();
        for (int k = 0; k + 1 < COULOIR.length; k++) {
            for (int c = 0; c < 4; c++) {
                coinCouloir(k, c);
                coinCouloir(k, c + 1);
                coinCouloir(k + 1, c + 1);
                coinCouloir(k + 1, c);
            }
        }
        for (int c = 0; c < 4; c++) {
            coinCouloir(COULOIR.length - 1, c);
        }
        d.fin();
        Dessin.additif();
        d.debut("halo");
        for (int k = 1; k + 1 < COULOIR.length; k++) {
            float proche = 1 / (1 + .35F * COULOIR[k]);
            for (int c = 0; c < 4; c++) {
                trait(dansCouloir(k, c, a), dansCouloir(k, c + 1, b), .08F * proche * r.taille, argb(k % 2 == 0 ? OR_CLAIR : LAVANDE, .8F * opacite));
            }
        }
        d.fin();
        d.debut("lueur");
        for (int i = 0; i < NB_GALAXIE; i++) {
            float s = fract(.45F * t + i * .618F);
            float angle = 2.4F * i + 3 * s + .8F * t;
            float ecart = 1.9F * (1 - .35F * s);
            if (traverser(ecart * cos(angle), 14 * s, 2.8F + 1.15F * ecart * sin(angle), a)) {
                float rayon = .16F / (1 + 1.2F * s) * r.taille;
                d.plaque(a, u.set(r.large).mul(rayon), v.set(0, 0, rayon), 0, 0, 1, 1, argb(i % 3 == 0 ? OR_CLAIR : BLANC, opacite * lumiere * sin(Mth.PI * s)));
            }
        }
        if (traverser(0, 22, 2.8F, a)) {
            float bat = 1 + .08F * sin(5 * t);
            d.plaque(a, u.set(r.large).mul(1.9F * bat * r.taille), v.set(0, 0, 2.3F * bat * r.taille), 0, 0, 1, 1, argb(LAVANDE, .4F * opacite * lumiere));
        }
        d.fin();
    }

    /** Coin d'un cadre du couloir, vu à travers la baie et ramené dans son ouverture. */
    private Vector3f dansCouloir(int k, int coin, Vector3f sortie) {
        int c = coin % 4;
        float retrait = k == 0 ? 0 : .25F;
        traverser((c == 0 || c == 3 ? -1 : 1) * (DEMI_BAIE - retrait), COULOIR[k], c < 2 ? SEUIL : LINTEAU - retrait, sortie);
        return sortie;
    }

    private void coinCouloir(int k, int coin) {
        d.point(dansCouloir(k, coin, p), argb(LUEURS_COULOIR[k], .98F * opacite));
    }

    /** Place dans le plan de la baie un point situé derrière elle ; faux s'il a fallu le ramener dans l'ouverture. */
    private boolean traverser(float x, float y, float z, Vector3f sortie) {
        Vector3f oeil = monument.oeil;
        float k = -oeil.y / (y - oeil.y);
        float px = Mth.lerp(k, oeil.x, x);
        float pz = Mth.lerp(k, oeil.z, z);
        float bx = Mth.clamp(px, -DEMI_BAIE, DEMI_BAIE);
        float bz = Mth.clamp(pz, SEUIL, LINTEAU);
        monument.point(bx, 0, bz, sortie);
        return bx == px && bz == pz;
    }

    /** Fente dorée avant l'ouverture, puis lumière violette qui déborde de la baie et coule sur le sol. */
    private void lumiereDeLaPorte(float t, float lumiere) {
        Repere r = monument;
        float fente = opacite * lin(t, OUVERTURE - .35F, 0, OUVERTURE, 1, OUVERTURE + .25F, 0);
        if (fente > 0) {
            d.debut("halo");
            trait(r.point(0, -.2F, SEUIL, a), r.point(0, -.2F, LINTEAU, b), .16F, argb(OR_CLAIR, fente));
            d.fin();
        }
        float force = lumiere * opacite;
        if (force <= 0) {
            return;
        }
        d.debut("lueur");
        halo(r.point(0, -.4F, 2.8F, a), .3F, 4.2F * r.taille, argb(VIOLET, .22F * force));
        d.fin();
        d.debutCouleur();
        r.point(-DEMI_BAIE, -.95F, .04F, a);
        r.point(DEMI_BAIE, -.95F, .04F, b);
        for (int i = -1; i <= 1; i += 2) {
            Vector3f bord = i < 0 ? a : b;
            d.point(0, bord.y, bord.z, argb(VIOLET, .7F * force));
            d.point(1.25F * bord.x, bord.y, bord.z, argb(VIOLET, 0));
            d.point(1.8F * bord.x, -2, bord.z, argb(VIOLET, 0));
            d.point(0, -3, bord.z, argb(VIOLET, 0));
        }
        d.fin();
    }

    /** Traits de lumière arrachés au décor, qui s'enroulent et disparaissent dans la baie. */
    private void aspirees(float t) {
        if (t < OUVERTURE || t > FERMETURE + .3F) {
            return;
        }
        d.debut("halo");
        for (Grain g : aspires) {
            float s = (t - g.debut) / g.duree;
            if (s <= 0 || s >= 1) {
                continue;
            }
            placerAspire(g, s, a);
            placerAspire(g, Math.max(0, s - .07F), b);
            trait(b, a, .7F * g.taille, argb(g.rgb, lisse(s / .2F) * lisse((1 - s) / .1F) * recul(a, 2, 3.5F)));
        }
        d.fin();
    }

    private void placerAspire(Grain g, float s, Vector3f sortie) {
        float k = s * s;
        float angle = 2.2F * g.portee * k;
        float x = g.lieu.x * (1 - k);
        float z = (g.lieu.z - 2.8F) * (1 - k);
        sortie.set(x * cos(angle) - z * sin(angle), Mth.lerp(k, g.lieu.y, DISTANCE_MONUMENT), Math.max(.06F, 2.8F + x * sin(angle) + z * cos(angle)));
    }

    // ------------------------------------------------------------------ pulsation et aura finale

    /** La porte est entrée en lui : éclat au dantian, onde au sol, puis silhouette qui s'éteint. */
    private void pulsation(float t) {
        float s = (t - PULSATION) / 1.1F;
        float appel = lin(t, RETOUR, 0, PULSATION, 1, PULSATION + .5F, 0);
        if (appel > 0 && !premierePersonne) {
            float souffle = 1 + 2.2F * lisse(2 * s);
            Dessin.absorbant();
            d.debut("lueur");
            halo(dantian, .3F, 1.1F * souffle, ombre(VIOLET_PROFOND, appel));
            d.fin();
            Dessin.additif();
            d.debut("lueur");
            halo(dantian, .3F, souffle, argb(VIOLET, appel));
            halo(dantian, .34F, .3F * souffle, argb(OR_CLAIR, appel));
            d.fin();
        }
        if (s > 0 && s < 1) {
            anneauDeLumiere(.3F + 7 * (1 - puis(1 - s, 2)), .8F, lisse(s / .1F) * (1 - s));
        }
    }

    private void grain(float taille, int rgb, float force) {
        d.pixel(p.x, p.y, p.z, taille * Math.min(1, p.distance(d.camera) / 3), 1, argb(rgb, force * recul(p, .7F, 1.4F)));
    }

    private void convergents(float t) {
        for (Grain c : convergents) {
            float s = (t - c.debut) / c.duree;
            if (s > 0 && s < 1) {
                p.set(c.lieu).mul(c.portee * (1 - s * s)).rotateZ(1.2F * s * s).add(0, 0, 1.1F);
                p.z = Math.max(p.z, .05F);
                grain(c.taille, c.rgb, lisse(s / .25F) * lisse((1 - s) / .2F));
            }
        }
    }

    private void eclats(float t) {
        for (Grain e : eclats) {
            float s = (t - e.debut) / e.duree;
            if (s > 0 && s < 1) {
                p.set(0, 0, DANTIAN).fma(e.portee * (1 - puis(1 - s, 2.5F)), e.lieu);
                p.z = Math.max(p.z, .05F);
                grain(e.taille, e.rgb, 1 - lisse((s - .4F) / .6F));
            }
        }
    }

    /** Poussière d'étoiles qui tourne lentement autour de lui dans l'aura finale. */
    private void poussieres(float t) {
        float force = doux(t, PULSATION + .1F, 0, FIN + .2F, 1, DUREE - .9F, .9F, DUREE - .05F, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        d.debut("lueur");
        for (int k = 0; k < NB_POUSSIERES; k++) {
            float angle = 2.4F * k + (.35F + .1F * (k % 3)) * t;
            float r = .75F + .4F * fract(.618F * k);
            p.set(r * cos(angle), r * sin(angle), .25F + 1.9F * fract(.382F * k) + .06F * sin(1.3F * t + k));
            float vif = force * (.65F + .35F * sin(2 * t + 2.1F * k));
            d.lueur(p.x, p.y, p.z, .13F, argb(k % 4 == 0 ? BLEU : VIOLET, vif));
            d.lueur(p.x, p.y, p.z, .03F, argb(BLANC, vif));
        }
        d.fin();
    }
}
