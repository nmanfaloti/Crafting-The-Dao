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
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector3f;

/**
 * Transition vers le royaume 6 : Nascent Soul. Le Golden Core se fissure et se brise dans le dantian : l'âme en naît,
 * minuscule, et grandit en montant devant le joueur, à son image. Sous un ciel violet, une main spectrale géante descend
 * et l'éprouve d'une impulsion ; elle revient alors d'un coup dans le corps, qui explose de lumière.
 */
final class PerceeAme extends Percee {

    private static final int BLANC = 0xFFF8EC;
    private static final int OR = 0xFFB52E;
    private static final int OR_CLAIR = 0xFFDC8A;
    private static final int OR_SOMBRE = 0x8A5208;
    private static final int LAVANDE = 0xD9C2FF;
    private static final int VIOLET = 0x9A55FF;
    private static final int VIOLET_SOMBRE = 0x3A1478;
    private static final int NUIT = 0x1B0B3A;
    private static final int CIEL = 0x32176B;
    private static final int HORIZON = 0x6A3CA8;

    private static final float DUREE = 14.5F;
    /** Fin de la mise en scène, avant l'aura résiduelle. */
    private static final float FIN = DUREE - AURA;
    private static final float[] CRAQUEMENTS = {1.25F, 1.8F, 2.25F, 2.6F};
    /** Le noyau fissuré se tait et se resserre. */
    private static final float SILENCE = 2.8F;
    /** Le noyau se brise et l'âme naît. */
    private static final float BRIS = 3.1F;
    private static final float FIN_SORTIE = 4.9F;
    /** Les éclats du noyau commencent à tomber en poussière. */
    private static final float DISSOLUTION = 4.5F;
    private static final float CREPUSCULE = 5.7F;
    private static final float ANNEAUX = 6.2F;
    private static final float MAIN = 6.7F;
    private static final float MAIN_POSEE = 8.6F;
    private static final float IMPULSION = 8.95F;
    /** L'impulsion atteint l'âme. */
    private static final float IMPACT = 9.2F;
    private static final float RETOUR = 9.85F;
    private static final float EXPLOSION = 10.1F;
    private static final float SILHOUETTE = 10.45F;

    private static final int TICK_FIN_CONVERGENCE = 44;

    private static final float POITRINE = 1.2F;
    private static final float ECHELLE_AME = .45F;
    private static final float AME_Y = -1.15F;
    /** Vue par les yeux du joueur, l'âme flotte plus loin de son visage. */
    private static final float AME_Y_PREMIERE = -2.4F;
    /** Hauteur de la poitrine de l'âme quand elle flotte. */
    private static final float AME_Z = 2.4F;
    private static final float HAUTEUR_MAIN = 6.5F;
    private static final float RAYON_CIEL = 90;
    private static final float RAYON_ONDE = 15;
    private static final float DUREE_ONDE = 1.5F;
    private static final float SOL = .02F;

    private static final int NB_CONVERGENTS = 90;
    private static final int NB_ORBITES = 36;
    private static final int NB_ETOILES = 150;
    private static final int NB_RAYONS = 36;
    private static final int NB_ECLATS = 110;
    private static final int NB_VOLUTES = 14;
    private static final int NB_BRAISES = 22;
    private static final int NB_JETS = 10;
    private static final int NB_ANNEAUX_NOYAU = 6;
    /** Grains d'or laissés par chaque éclat du noyau. */
    private static final int NB_POUSSIERES = 10;
    private static final int SECTEURS_CIEL = 20;
    private static final int COURONNES_CIEL = 7;
    private static final int COTES_ONDE = 36;

    /** Points du corps reliés à l'âme : membre, puis position en pixels du modèle. */
    private static final Membre[] MEMBRES_LIENS = {Membre.TETE, Membre.TETE, Membre.TORSE, Membre.TORSE, Membre.TORSE,
        Membre.BRAS_DROIT, Membre.BRAS_DROIT, Membre.BRAS_GAUCHE, Membre.BRAS_GAUCHE, Membre.JAMBE_DROITE, Membre.JAMBE_GAUCHE};
    private static final float[][] POINTS_LIENS = {{-3, -5, -4}, {3, -5, -4}, {0, 3, -2}, {-3, 7, -2}, {3, 7, -2},
        {-2, 1, -2}, {-1, 9, -2}, {2, 1, -2}, {1, 9, -2}, {0, 6, -2}, {0, 6, -2}};

    /** Anneaux au-dessus de l'âme : texture, rayon, hauteur, vitesse. */
    private static final String[] RUNES = {"runes_branches", "dao_trigrammes", "runes_mille"};
    private static final float[][] ANNEAU = {{.95F, 3.3F, .5F}, {1.4F, 3.75F, -.35F}, {1.95F, 4.25F, .25F}};

    /** Doigts de la main, pouce compris : naissance (axe des doigts, côté du pouce), écart, rayon, trois phalanges. */
    private static final float[][] DOIGTS = {
        {1.45F, 1.12F, .16F, .36F, 1.3F, .85F, .62F},
        {1.65F, .39F, .04F, .38F, 1.45F, .98F, .68F},
        {1.58F, -.36F, -.07F, .36F, 1.35F, .9F, .64F},
        {1.32F, -1.06F, -.2F, .3F, 1.05F, .66F, .52F},
        {-.75F, .85F, .85F, .47F, 1.25F, 1.02F, .74F}};
    private static final int POUCE = 4;
    private static final int COTES_DOIGT = 8;
    private static final int COTES_PAUME = 16;
    private static final int COUPES_DOIGT = 10;
    /** Profil de la paume et de l'avant-bras : position sur l'axe, demi-largeur, demi-épaisseur, opacité. */
    private static final float[][] PAUME = {{-7.5F, 1.5F, 1.2F, 0}, {-5.5F, 1.15F, .95F, .35F}, {-3.7F, .92F, .72F, .85F},
        {-2.4F, .9F, .6F, 1}, {-1.7F, 1.12F, .62F, 1}, {-.8F, 1.42F, .62F, 1}, {.3F, 1.52F, .54F, 1}, {1.2F, 1.5F, .46F, 1},
        {1.72F, 1.4F, .36F, 1}, {1.95F, 1.15F, .12F, 1}};
    /** Lignes de la paume : suites de points (axe des doigts, côté du pouce). */
    private static final float[][] LIGNES = {
        {1.0F, 1.15F, .55F, .55F, -.2F, .22F, -1, .2F, -1.6F, .35F},
        {.75F, 1.2F, .45F, .5F, .1F, -.3F, -.3F, -1.05F},
        {1.3F, .55F, 1.0F, .05F, .85F, -.6F, .9F, -1.25F}};

    /** Ombre du joueur, vue de dessus : rectangles (x0, x1, distance aux pieds 0, 1). */
    private static final float[][] OMBRE = {{-.23F, 0, 0, .7F}, {0, .23F, 0, .7F}, {-.24F, .24F, .7F, 1.4F},
        {-.46F, -.24F, .7F, 1.4F}, {.24F, .46F, .7F, 1.4F}, {-.23F, .23F, 1.4F, 1.87F}};

    private static final Map<Integer, Son> SONS = Map.ofEntries(
        son(.3F, SoundEvents.AMETHYST_BLOCK_RESONATE, .8F, .6F),
        son(CRAQUEMENTS[0], SoundEvents.AMETHYST_CLUSTER_BREAK, .5F, .75F),
        son(CRAQUEMENTS[1], SoundEvents.GLASS_HIT, .8F, .6F),
        son(CRAQUEMENTS[2], SoundEvents.AMETHYST_BLOCK_BREAK, .7F, .9F),
        son(CRAQUEMENTS[3], SoundEvents.GLASS_BREAK, .5F, 1.5F),
        son(BRIS, SoundEvents.GLASS_BREAK, .9F, .7F),
        son(BRIS + .05F, SoundEvents.AMETHYST_CLUSTER_BREAK, .9F, .5F),
        son(BRIS + .2F, SoundEvents.SOUL_ESCAPE.value(), 1, .8F),
        son(DISSOLUTION + .1F, SoundEvents.AMETHYST_BLOCK_CHIME, .8F, 1.3F),
        son(CREPUSCULE + .1F, SoundEvents.PORTAL_TRIGGER, .35F, .6F),
        son(MAIN + .2F, SoundEvents.BELL_RESONATE, .9F, .55F),
        son(IMPULSION, SoundEvents.BEACON_POWER_SELECT, .9F, 1.3F),
        son(RETOUR, SoundEvents.TRIDENT_RETURN, .9F, .8F),
        son(EXPLOSION, SoundEvents.TOTEM_USE, .8F, .75F));

    /** Grain qui rejoint le noyau depuis {@code depart}, relatif à lui, entre deux instants. */
    private record Convergent(Vector3f depart, float debut, float duree, float tour, float taille, int rgb) {
    }

    /** Grain en orbite autour de l'âme, dans un plan incliné. */
    private record Orbite(Vector3f u, Vector3f v, float rayon, float vitesse, float phase, float taille, int rgb) {
    }

    private record Etoile(Vector3f direction, float taille, float phase, int rgb) {
    }

    /** Éclat ou rayon de l'explosion. */
    private record Eclat(Vector3f direction, float portee, float duree, float taille, int rgb) {
    }

    /** Vol d'un éclat du noyau autour du joueur : angle, rayon et hauteur où il reste suspendu. */
    private record Vol(float angle, float rayon, float hauteur, Vector3f axe, float vitesse, float phase) {
    }

    /** Coupe d'un volume de la main : ses sommets, leur normale et son opacité. */
    private static final class Coupe {
        final Vector3f[] points;
        final Vector3f[] normales;
        final int[] teintes;
        float opacite;

        Coupe(int cotes) {
            points = vecteurs(cotes);
            normales = vecteurs(cotes);
            teintes = new int[cotes];
        }
    }

    private final Convergent[] convergents = new Convergent[NB_CONVERGENTS];
    private final Orbite[] orbites = new Orbite[NB_ORBITES];
    private final Etoile[] etoiles = new Etoile[NB_ETOILES];
    private final Eclat[] rayons = new Eclat[NB_RAYONS];
    private final Eclat[] eclats = new Eclat[NB_ECLATS];
    private final Coupe[] paume = coupes(PAUME.length, COTES_PAUME);
    private final Coupe[][] doigts = new Coupe[DOIGTS.length][];

    private final NoyauDor or = new NoyauDor();
    private final NoyauDor.Coque coque;
    private final NoyauDor.Anneau[] anneauxNoyau = new NoyauDor.Anneau[NB_ANNEAUX_NOYAU];
    private final Vol[] vols = new Vol[NoyauDor.Coque.NB_ECLATS];
    /** Écart de départ de chaque grain de poussière, autour de son éclat. */
    private final Vector3f[] poussieres = new Vector3f[NoyauDor.Coque.NB_ECLATS * NB_POUSSIERES];
    private final float[] ouverture = new float[NoyauDor.Coque.NB_CRAQUEMENTS];
    private final Vector3f noyau = new Vector3f();

    /** Position des pieds de l'âme, son échelle, et sa poitrine. */
    private final Vector3f ame = new Vector3f();
    private float echelle;
    private final Vector3f coeurAme = new Vector3f();
    /** Repère de la main : centre de la paume, axe des doigts, côté du pouce, normale sortant de la paume. */
    private final Vector3f main = new Vector3f();
    private final Vector3f axeDoigts = new Vector3f();
    private final Vector3f axePouce = new Vector3f();
    private final Vector3f axePaume = new Vector3f();

    private final Vector3f[] lien = vecteurs(9);
    private final Vector3f[] trait = vecteurs(3);
    private final Vector3f[] ligne = vecteurs(13);
    private final Vector3f[] arc = vecteurs(5);
    private final Vector3f[] sillage = vecteurs(8);
    private final Vector3f p = new Vector3f();
    private final Vector3f q = new Vector3f();
    private final Vector3f u = new Vector3f();
    private final Vector3f v = new Vector3f();
    private final Vector3f vue = new Vector3f();
    private final Vector3f axe = new Vector3f();
    private final Vector3f lateral = new Vector3f();
    private final Vector3f normale = new Vector3f();

    PerceeAme(Player joueur, long graine) {
        super(joueur, graine);
        for (int i = 0; i < NB_CONVERGENTS; i++) {
            Vector3f depart = direction(-.25F).mul(entre(2, 4.5F));
            convergents[i] = new Convergent(depart, entre(0, 1.5F), entre(.9F, 1.3F), entre(.5F, 1.6F), entre(.03F, .06F),
                i % 3 == 0 ? VIOLET : i % 3 == 1 ? OR : OR_CLAIR);
        }
        for (int i = 0; i < NB_ORBITES; i++) {
            float plan = Mth.TWO_PI * (i % 3) / 3;
            Vector3f n = new Vector3f(.75F * cos(plan), .75F * sin(plan), 1).normalize();
            Vector3f u = new Vector3f(n).cross(1, .01F, 0).normalize();
            orbites[i] = new Orbite(u, new Vector3f(n).cross(u), entre(.58F, .8F), 1.5F + .35F * (i % 3), Mth.TWO_PI * i / NB_ORBITES,
                entre(.03F, .055F), i / 3 % 2 == 0 ? BLANC : VIOLET);
        }
        for (int i = 0; i < NB_ETOILES; i++) {
            etoiles[i] = new Etoile(direction(.12F), entre(.35F, .95F), entre(0, Mth.TWO_PI), i % 4 == 0 ? OR_CLAIR : LAVANDE);
        }
        for (int i = 0; i < NB_RAYONS; i++) {
            rayons[i] = new Eclat(direction(-.35F), entre(3, 6.5F), entre(.5F, .85F), entre(.09F, .2F), i % 2 == 0 ? OR : VIOLET);
        }
        for (int i = 0; i < NB_ECLATS; i++) {
            eclats[i] = new Eclat(direction(-.2F), entre(1.5F, 6), entre(.9F, 1.8F), entre(.04F, .1F),
                i % 5 == 0 ? BLANC : i % 5 < 3 ? OR : VIOLET);
        }
        for (int i = 0; i < doigts.length; i++) {
            doigts[i] = coupes(COUPES_DOIGT, COTES_DOIGT);
        }
        coque = new NoyauDor.Coque(hasard);
        for (int i = 0; i < NB_ANNEAUX_NOYAU; i++) {
            anneauxNoyau[i] = NoyauDor.Anneau.autour(direction(.05F), entre(0, Mth.TWO_PI));
        }
        for (int i = 0; i < vols.length; i++) {
            vols[i] = vol(i);
        }
        for (int i = 0; i < poussieres.length; i++) {
            poussieres[i] = direction(-1).mul(entre(.03F, .16F));
        }
    }

    /** Destination d'un éclat : tout autour du joueur, du côté où il est parti. */
    private Vol vol(int i) {
        Vector3f dir = coque.direction(i);
        float cote = dir.x < 0 ? -1 : 1;
        int rang = i / 2;
        float angle = cote * Mth.lerp((rang + entre(.1F, .9F)) / (vols.length / 2 + 1), .9F, Mth.PI);
        return new Vol(angle, entre(.95F, 1.6F), Mth.clamp(1.25F + .8F * dir.z + entre(-.45F, .45F), .4F, 2.3F),
            direction(-1), entre(1.6F, 3) * (hasard.nextBoolean() ? 1 : -1), entre(0, Mth.TWO_PI));
    }

    private static Map.Entry<Integer, Son> son(float instant, SoundEvent son, float volume, float hauteur) {
        return Map.entry(Math.round(instant * 20), new Son(son, volume, hauteur));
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

    /** Gros plan sur le noyau, recul avec l'âme, contre-plongée pour la main, puis retour devant le joueur. */
    @Override
    Cadre cadre(float t) {
        float lacet = doux(t, 0, 0, 1.2F, 10, BRIS, 20, 5.2F, 32, MAIN_POSEE, -14, RETOUR, -20, FIN, 0);
        float tangage = doux(t, 0, 10, .6F, 13, 1.3F, 6, BRIS, 5, 4.6F, 4, CREPUSCULE, 2, 7.8F, -14, RETOUR - .2F, -14, 10.9F, 3, FIN, 6);
        float distance = doux(t, 0, 4, .4F, 3.7F, 1.3F, 1.7F, BRIS, 1.55F, 4.3F, 3.5F, CREPUSCULE, 3.6F, 7.8F, 7.6F, RETOUR, 7.2F,
            10.9F, 5.6F, FIN, 3.8F);
        float hauteur = doux(t, 0, 1.1F, 1.3F, .96F, BRIS, .96F, 4.5F, 1.5F, CREPUSCULE, 1.6F, 7.8F, 2.75F, RETOUR - .2F, 2.75F,
            10.9F, 1.7F, FIN, 1.2F);
        return new Cadre(lacet, tangage, distance, hauteur);
    }

    /**
     * Bras tendus de part et d'autre du noyau, écartés quand il se brise, puis recueillement ; bras ouverts par
     * l'explosion, enfin port droit et tête relevée.
     */
    @Override
    void poser(PlayerModel<?> m, float t) {
        float recueil = doux(t, .1F, 0, .9F, 1, EXPLOSION - .03F, 1, EXPLOSION + .15F, 0);
        float joint = doux(t, 3.8F, 0, FIN_SORTIE, 1);
        float sursaut = doux(t, BRIS, 0, BRIS + .15F, 1, 3.8F, .7F, FIN_SORTIE, 0);
        float ouvert = doux(t, EXPLOSION - .03F, 0, EXPLOSION + .15F, 1, 10.8F, .85F, 11.8F, 0);
        float droit = doux(t, 10.8F, 0, 11.8F, 1, DUREE - 1, 1, DUREE, 0);
        float force = Math.min(1, recueil + ouvert + droit);
        m.head.xRot = Mth.lerp(force, m.head.xRot, (.42F - .3F * sursaut) * recueil - .4F * ouvert - .16F * droit);
        m.head.yRot *= 1 - force;
        for (int cote = -1; cote <= 1; cote += 2) {
            var bras = cote < 0 ? m.rightArm : m.leftArm;
            bras.xRot = Mth.lerp(force, bras.xRot, -.82F * recueil + .25F * ouvert + .08F * droit);
            bras.yRot = Mth.lerp(force, bras.yRot, cote * .62F * joint * recueil);
            bras.zRot = Mth.lerp(force, bras.zRot, -cote * ((.14F * (1 - joint) + .5F * sursaut) * recueil + .85F * ouvert + .2F * droit));
            var jambe = cote < 0 ? m.rightLeg : m.leftLeg;
            jambe.xRot *= 1 - force;
            jambe.zRot = Mth.lerp(force, jambe.zRot, -cote * (.12F * ouvert + .07F * droit));
        }
    }

    @Override
    int brume(float t) {
        return argb(HORIZON, .9F * crepuscule(t));
    }

    @Override
    int voile(float t) {
        if (t < EXPLOSION - .1F) {
            return argb(LAVANDE, lin(t, BRIS - .02F, 0, BRIS + .05F, .16F, BRIS + .4F, 0,
                IMPACT - .05F, 0, IMPACT + .05F, .07F, IMPACT + .35F, 0));
        }
        return argb(OR_CLAIR, lin(t, EXPLOSION - .03F, 0, EXPLOSION + .06F, .22F, EXPLOSION + .5F, 0));
    }

    @Override
    float secousse(float t) {
        return .1F * craquement(t) + lin(t, BRIS - .02F, 0, BRIS + .04F, .35F, BRIS + .45F, 0,
            MAIN + .4F, 0, MAIN_POSEE - .2F, .14F, MAIN_POSEE + .2F, 0, IMPACT - .02F, 0, IMPACT + .04F, .25F, IMPACT + .4F, 0,
            EXPLOSION - .02F, 0, EXPLOSION + .05F, .5F, EXPLOSION + .8F, 0);
    }

    @Override
    void tick(int tick) {
        if (tick < TICK_FIN_CONVERGENCE && tick % 3 == 0) {
            joueur.level().addParticle(ParticleTypes.PORTAL, joueur.getX(), joueur.getY() + 1, joueur.getZ(),
                entre(-2, 2), entre(-.5F, 1), entre(-2, 2));
        }
    }

    // ------------------------------------------------------------------ rendu

    @Override
    void dessiner(float t) {
        placerNoyau(t);
        placerAme(t);
        placerMain(t);

        ciel(t);
        main(t);
        eclatsNoyau(t);

        Dessin.absorbant();
        ombreAuSol(t);
        halos(t, true);
        anneaux(t, true);
        auraCorps(t, true);
        liens(t, true);
        onde(t, true);

        Dessin.additif();
        halos(t, false);
        anneaux(t, false);
        auraCorps(t, false);
        volutes(t);
        ame(t);
        silhouetteFinale(t);
        Dessin.additif();
        torse(t);
        noyau(t);
        liens(t, false);
        jaillissement(t);
        impulsion(t);
        rayons(t, BRIS, noyau, .3F);
        rayons(t, EXPLOSION, u.set(0, 0, POITRINE), 1);
        onde(t, false);

        Dessin.translucide();
        d.debutCouleur();
        convergents(t);
        poussieresNoyau(t);
        orbites(t);
        eclats(t);
        braises(t);
        d.fin();
        Dessin.additif();
    }

    /** Vaut 0 au contact de la caméra : rien ne doit la boucher ni l'éblouir. */
    private float recul(Vector3f point, float debut, float fin) {
        return lisse((point.distance(d.camera) - debut) / (fin - debut));
    }

    private static int melange(float x, int a, int b) {
        return FastColor.ARGB32.lerp(borne(x), a, b) & 0xFFFFFF;
    }

    /** Lueur décalée de {@code avance} vers la caméra (négatif : derrière), pour passer devant ou derrière un corps. */
    private void halo(float x, float y, float z, float avance, float rayon, int c) {
        q.set(d.camera).sub(x, y, z).normalize(avance).add(x, y, z);
        d.lueur(q.x, q.y, q.z, rayon, c);
    }

    private void halos(float t, boolean corps) {
        d.debut("lueur");
        haloAura(t, corps);
        haloBris(t, corps);
        haloAme(t, corps);
        haloExplosion(t, corps);
        haloMain(t, corps);
        d.fin();
    }

    /** Chaleur dorée qui reste dans la poitrine une fois le noyau brisé, et appelle l'âme au retour. */
    private void torse(float t) {
        float force = doux(t, BRIS + .3F, 0, 4.4F, .3F, IMPACT, .3F, RETOUR, .6F, EXPLOSION, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        float bat = 1 + .1F * sin(4.5F * t);
        Dessin.absorbant();
        d.debut("lueur");
        halo(0, 0, POITRINE, .5F, .8F * bat, Dessin.ombre(OR_SOMBRE, .8F * force));
        d.fin();
        Dessin.additif();
        d.debut("lueur");
        halo(0, 0, POITRINE, .5F, .75F * bat, argb(OR, .85F * force));
        halo(0, 0, POITRINE, .52F, .28F * bat, argb(BLANC, .8F * force));
        d.fin();
    }

    private static float aura(float t) {
        return doux(t, .8F, 0, 1.6F, .2F, SILENCE, .2F, BRIS + .9F, 1, RETOUR, .9F, EXPLOSION, 1, FIN, .9F, DUREE - .05F, 0);
    }

    /** Or autour du corps, et violet qui s'y mêle une fois l'âme née. */
    private void haloAura(float t, boolean corps) {
        float force = aura(t);
        if (force <= 0 || premierePersonne) {
            return;
        }
        float ne = lisse((t - EXPLOSION) / .6F);
        halo(0, 0, 1.25F, -.5F, 1.5F, corps ? Dessin.ombre(OR_SOMBRE, .75F * force) : argb(OR, .7F * force));
        halo(0, 0, 1.5F, -.7F, 2.1F, corps ? Dessin.ombre(VIOLET_SOMBRE, .7F * ne * force) : argb(VIOLET, .6F * ne * force));
    }

    // ------------------------------------------------------------------ Golden Core

    /** Force du dernier craquement, qui retombe aussitôt ; les suivants sont plus violents. */
    private static float craquement(float t) {
        float force = 0;
        for (int i = 0; i < CRAQUEMENTS.length; i++) {
            force += (.55F + .15F * i) * lin(t - CRAQUEMENTS[i], -.02F, 0, .03F, 1, .35F, 0);
        }
        return force;
    }

    /** Lumière violette passant par les fentes : elle monte à chaque craquement et retient son souffle avant le bris. */
    private float fuite(float t) {
        float somme = 0;
        for (float o : ouverture) {
            somme += o;
        }
        return somme / ouverture.length * doux(t, SILENCE, 1, BRIS - .08F, .45F, BRIS, 1);
    }

    /** Le noyau tient devant le ventre, comme à la fin de la transition précédente, et tremble de plus en plus. */
    private void placerNoyau(float t) {
        for (int i = 0; i < ouverture.length; i++) {
            ouverture[i] = lisse((t - CRAQUEMENTS[i]) / .28F);
        }
        float tremble = t < BRIS ? .011F * craquement(t) + .003F * fuite(t) : 0;
        corps.point(d, Membre.TORSE, 0, 10, -3, noyau).add(tremble * sin(61 * t), 0, tremble * sin(47 * t));
    }

    private static float rayonNoyau(float t) {
        return NoyauDor.RAYON * doux(t, .15F, 0, .8F, 1, SILENCE, 1, BRIS - .04F, .86F, BRIS, 1) * (1 + .05F * craquement(t));
    }

    /** Le Golden Core, sa lueur sur le torse, ses anneaux gravés, puis les fissures qui l'ouvrent. */
    private void noyau(float t) {
        if (t >= BRIS || premierePersonne) {
            return;
        }
        float force = lisse((t - .15F) / .5F);
        float vif = force * (.95F + .05F * sin(3 * t)) * doux(t, SILENCE, 1, BRIS - .08F, .35F);
        float r = rayonNoyau(t);
        float lumiere = fuite(t);
        Dessin.absorbant();
        or.lueur(d, noyau, 1, vif, true);
        Dessin.additif();
        or.lueur(d, noyau, 1, vif, false);
        d.debut("lueur");
        halo(noyau.x, noyau.y, noyau.z, .1F, 1, argb(OR, .3F * vif));
        halo(noyau.x, noyau.y, noyau.z, .12F, .5F, argb(VIOLET, .7F * lumiere));
        d.fin();
        Dessin.translucide();
        or.dessiner(d, noyau, r, t, force, 1, force, .06F * craquement(t));
        d.debutCouleur();
        for (NoyauDor.Anneau n : anneauxNoyau) {
            or.anneau(d, n, noyau, t, 1.015F * r, .7F * t, 28, .004F, force, 0, true, true);
        }
        d.fin();
        coque.fissures(d, noyau, r, ouverture, borne(lumiere + .3F * craquement(t)));
        d.debut("lueur");
        halo(noyau.x, noyau.y, noyau.z, .3F, .34F, argb(VIOLET, .2F * lumiere + .3F * craquement(t)));
        d.fin();
    }

    /** Rais de lumière qui sortent des fentes. */
    private void jaillissement(float t) {
        float force = fuite(t) * (.55F + .45F * craquement(t));
        if (t >= BRIS || force <= 0 || premierePersonne) {
            return;
        }
        d.debut("halo");
        for (int i = 0; i < NB_JETS; i++) {
            Vector3f dir = coque.direction(i);
            float longueur = (.22F + .2F * fract(i * .618F)) * force;
            for (int k = 0; k < trait.length; k++) {
                trait[k].set(noyau).fma(NoyauDor.RAYON * .95F + longueur * k / 2F, dir);
            }
            d.ruban(trait, s -> .012F + .04F * s, s -> argb(melange(s, LAVANDE, VIOLET), .8F * force * (1 - s)));
        }
        d.fin();
    }

    /** Éclair violet et blanc, puis petite onde horizontale à hauteur du ventre. */
    private void haloBris(float t, boolean corps) {
        float force = lin(t, BRIS - .02F, 0, BRIS + .04F, 1, BRIS + .25F, .6F, BRIS + .7F, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        float souffle = puis(borne((t - BRIS) / .5F), .5F);
        halo(noyau.x, noyau.y, noyau.z, .15F, .5F + 1.3F * souffle, corps ? Dessin.ombre(VIOLET_SOMBRE, .8F * force) : argb(VIOLET, .8F * force));
        if (!corps) {
            halo(noyau.x, noyau.y, noyau.z, .4F, .25F + .35F * souffle, argb(BLANC, force * force));
        }
    }

    /** Place {@link #p} au milieu d'un éclat : il jaillit, ralentit, puis reste suspendu en dérivant. */
    private void placerEclat(int i, float t) {
        Vol o = vols[i];
        float age = t - BRIS;
        float s = elan(age);
        float a = -Mth.HALF_PI + o.angle * s + .22F * age;
        float r = Mth.lerp(s, -noyau.y, o.rayon);
        p.set(r * cos(a), r * sin(a), Mth.lerp(s, noyau.z, o.hauteur) + .05F * s * sin(1.8F * t + o.phase))
            .fma(NoyauDor.RAYON * (1 - s), coque.direction(i));
    }

    private static float elan(float age) {
        return 1 - puis(1 - borne(age / 1.1F), 3);
    }

    private static float debutPoussiere(int i) {
        return DISSOLUTION + .04F * i;
    }

    /** Morceaux de la coque brisée, un peu agrandis en s'éloignant pour rester lisibles. */
    private void eclatsNoyau(float t) {
        if (t < BRIS || t >= debutPoussiere(vols.length) + .4F) {
            return;
        }
        or.orienter(d, noyau);
        Dessin.translucide();
        RenderSystem.depthMask(true);
        d.debutCouleur();
        for (int i = 0; i < vols.length; i++) {
            placerEclat(i, t);
            float s = elan(t - BRIS);
            float taille = (1 + .7F * s) * (1 - lisse((t - debutPoussiere(i)) / .4F)) * recul(p, .8F, 1.3F);
            if (taille > 0) {
                coque.eclat(or, d, i, p, NoyauDor.RAYON * taille, vols[i].axe, vols[i].vitesse * (1.4F * s + .45F * (t - BRIS)));
            }
        }
        d.fin();
        RenderSystem.depthMask(false);
        Dessin.additif();
    }

    /** Chaque éclat tombe en poussière d'or, que l'âme aspire en spirale. */
    private void poussieresNoyau(float t) {
        if (t < DISSOLUTION || t > CREPUSCULE + .5F) {
            return;
        }
        for (int i = 0; i < poussieres.length; i++) {
            int eclat = i / NB_POUSSIERES;
            float depart = debutPoussiere(eclat) + .03F * (i % NB_POUSSIERES);
            float s = (t - depart) / .85F;
            if (s <= 0 || s >= 1) {
                continue;
            }
            placerEclat(eclat, t);
            float chute = s * s * (3 - 2 * s);
            p.add(poussieres[i]).sub(coeurAme).mul(1 - chute).rotateZ(1.6F * chute).add(coeurAme);
            grain(.045F, i % 3 == 0 ? BLANC : i % 3 == 1 ? OR : OR_CLAIR, lisse(s / .12F) * (1 - lisse((s - .85F) / .15F)));
        }
    }

    // ------------------------------------------------------------------ âme

    /**
     * L'âme : elle tremble d'abord dans le corps, à taille réelle, au rythme des craquements, et s'engouffre dans le noyau.
     * Quand il se brise, elle en naît minuscule, grandit en montant devant le joueur, flotte, puis revient d'un coup.
     */
    private void placerAme(float t) {
        if (t < BRIS) {
            float aspire = puis(borne((t - SILENCE) / (BRIS - SILENCE)), 2);
            float tremble = .006F + .045F * craquement(t);
            echelle = Mth.lerp(aspire, 1.03F, .05F);
            coeurAme.set(tremble * sin(43 * t), -.05F + tremble * .5F * sin(37 * t), POITRINE + .02F).lerp(noyau, aspire);
        } else {
            float sort = t < RETOUR ? lisse((t - BRIS) / (FIN_SORTIE - BRIS)) : 1 - puis(borne((t - RETOUR) / (EXPLOSION - RETOUR)), 2);
            float choc = .07F * lin(t, IMPACT - .02F, 0, IMPACT + .03F, 1, IMPACT + .55F, 0);
            echelle = Mth.lerp(sort, t < RETOUR ? .06F : .16F, ECHELLE_AME);
            coeurAme.set(sort * .05F * sin(1.6F * t) + choc * sin(47 * t),
                Mth.lerp(puis(sort, .7F), noyau.y, premierePersonne ? AME_Y_PREMIERE : AME_Y),
                Mth.lerp(sort, t < RETOUR ? noyau.z : POITRINE, AME_Z) + sort * .06F * sin(2.2F * t) - choc);
        }
        ame.set(coeurAme).sub(0, 0, POITRINE * echelle);
    }

    /** Discrète tant que le noyau la retient : la vedette est à lui. */
    private static float presenceAme(float t) {
        return t < BRIS ? doux(t, .6F, 0, 1.4F, .3F) + .25F * craquement(t) : doux(t, EXPLOSION - .04F, 1, EXPLOSION, 0);
    }

    /** L'âme en trois couches : une ombre violette qui lui donne du corps, la peau du joueur, puis ses contours lumineux. */
    private void ame(float t) {
        float force = presenceAme(t) * recul(coeurAme, .5F, 1.1F);
        if (force <= 0 || premierePersonne && t < BRIS) {
            return;
        }
        float petite = lisse((t - BRIS + .1F) / .1F);
        float choc = lin(t, BRIS, 1, FIN_SORTIE, 0, IMPACT - .03F, 0, IMPACT + .05F, 1, RETOUR, .35F, EXPLOSION, .8F);
        Dessin.absorbant();
        corps.silhouette(d, ame, echelle, false, Dessin.ombre(VIOLET_SOMBRE, Mth.lerp(petite, .3F, .6F) * force));
        Dessin.translucide();
        corps.silhouette(d, ame, echelle, true, argb(melange(petite, 0xE6D2FF, 0xFFF2F0), Mth.lerp(petite, .75F, 1) * force));
        Dessin.additif();
        corps.silhouette(d, ame, echelle, false, argb(melange(petite * .35F, VIOLET, OR_CLAIR), (.55F + .35F * choc) * force));
    }

    private void haloAme(float t, boolean corps) {
        float force = lisse((t - BRIS) / .15F) * presenceAme(t) * recul(coeurAme, .8F, 1.8F);
        if (force <= 0) {
            return;
        }
        float choc = lin(t, IMPACT - .03F, 0, IMPACT + .06F, 1, IMPACT + .6F, .2F);
        float taille = Mth.lerp(borne((echelle - .06F) / (ECHELLE_AME - .06F)), .45F, 1);
        halo(coeurAme.x, coeurAme.y, coeurAme.z, -.3F * taille, .95F * taille, corps ? Dessin.ombre(VIOLET_SOMBRE, .85F * force) : argb(VIOLET, .7F * force));
        if (!corps) {
            halo(coeurAme.x, coeurAme.y, coeurAme.z, -.25F * taille, (.55F + .7F * choc) * taille, argb(LAVANDE, (.35F + .2F * choc) * force));
            float or = doux(t, DISSOLUTION + .5F, 0, 5.5F, .6F, 6.3F, 0);
            halo(coeurAme.x, coeurAme.y, coeurAme.z, -.2F, .8F, argb(OR, or * force));
        }
    }

    /** Filaments vers chaque point de l'âme : depuis le noyau, puis, une fois brisé, depuis le même point du corps. */
    private void liens(float t, boolean ombre) {
        float force = doux(t, .8F, 0, 1.4F, .5F, BRIS, .5F, FIN_SORTIE, .75F, CREPUSCULE + 1, .6F, RETOUR, .8F, EXPLOSION, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        float choc = lin(t, IMPACT, 0, IMPACT + .1F, 1, IMPACT + .7F, 0);
        d.debut("halo");
        for (int k = 0; k < MEMBRES_LIENS.length; k++) {
            float[] o = POINTS_LIENS[k];
            corps.point(d, MEMBRES_LIENS[k], o[0], o[1], o[2], p);
            q.set(p).mul(echelle).add(ame);
            p.lerp(noyau, 1 - lisse((t - BRIS - .2F) / 1.2F));
            float tendu = p.distance(q);
            for (int i = 0; i < lien.length; i++) {
                float s = (float) i / (lien.length - 1);
                float ventre = sin(Mth.PI * s) * Math.min(.1F, .18F * tendu);
                lien[i].set(p).lerp(q, s).add(ventre * sin(2.1F * t + 1.9F * k + 4 * s), -.4F * ventre, ventre * cos(1.7F * t + 2.3F * k + 3 * s));
            }
            float phase = fract(.55F * t + .37F * k);
            float vif = force * lisse(tendu / .12F);
            if (ombre) {
                d.ruban(lien, s -> .034F, s -> Dessin.ombre(VIOLET_SOMBRE, .5F * vif));
            } else {
                d.ruban(lien, s -> .02F + .012F * choc, s -> {
                    float perle = borne(1 - Math.abs(s - phase) / .16F);
                    float naissance = t < BRIS ? lisse((s - .1F) / .3F) : 1;
                    return argb(melange(s + .5F * perle, OR, LAVANDE), naissance * vif * (.6F + .4F * perle + .3F * choc + .3F * craquement(t)));
                });
            }
        }
        d.fin();
    }

    // ------------------------------------------------------------------ corps physique

    /** L'ombre du joueur glisse vers l'arrière et décolle du sol, puis reprend sa place avec l'âme. */
    private void ombreAuSol(float t) {
        float force = doux(t, .2F, 0, .7F, .8F, FIN_SORTIE, .7F, CREPUSCULE + .8F, .5F, RETOUR, .5F, EXPLOSION, 0);
        if (force <= 0) {
            return;
        }
        float ecart = doux(t, .4F, 0, 1.7F, 1, RETOUR, 1.1F, EXPLOSION, 0) + .06F * sin(1.8F * t) * lisse(t - 1.5F);
        d.debutCouleur();
        for (float[] r : OMBRE) {
            int pres = Dessin.ombre(0x1A0C30, force * (1 - .25F * r[2]));
            int loin = Dessin.ombre(0x1A0C30, force * (1 - .25F * r[3]));
            pointOmbre(r[0], r[2], ecart, pres);
            pointOmbre(r[1], r[2], ecart, pres);
            pointOmbre(r[1], r[3], ecart, loin);
            pointOmbre(r[0], r[3], ecart, loin);
        }
        d.fin();
    }

    private void pointOmbre(float x, float s, float ecart, int c) {
        float lacet = 1.15F;
        float allonge = .25F * ecart + s;
        float flotte = ecart * (.05F + .16F * s);
        d.point(x * cos(lacet) + allonge * sin(lacet), .1F - x * sin(lacet) + allonge * cos(lacet), SOL + flotte, c);
    }

    /** Pellicule dorée sur le corps immobile, plus vive sur ses contours. */
    private void auraCorps(float t, boolean ombre) {
        float force = aura(t) * (.85F + .15F * sin(2.6F * t));
        if (force <= 0 || premierePersonne) {
            return;
        }
        int c = ombre ? Dessin.ombre(OR_SOMBRE, .42F * force) : argb(OR, .48F * force);
        corps.silhouette(d, p.set(0, 0, -.05F), 1.06F, false, c);
    }

    /** Volutes d'aura qui montent en s'enroulant autour du corps. */
    private void volutes(float t) {
        float force = aura(t);
        if (force <= 0 || premierePersonne) {
            return;
        }
        float ne = lisse((t - EXPLOSION) / .8F);
        d.debut("halo");
        for (int k = 0; k < NB_VOLUTES; k++) {
            float vie = fract(.42F * t + k * .618F);
            float a0 = Mth.TWO_PI * k / NB_VOLUTES;
            for (int i = 0; i < sillage.length; i++) {
                float s = (float) i / (sillage.length - 1);
                float z = 2.1F * vie + .55F * s;
                float r = .55F - .1F * z + .05F * sin(5 * z + k);
                float a = a0 + .9F * z;
                sillage[i].set(r * cos(a), r * sin(a), z - .2F);
            }
            float vif = .8F * force * sin(Mth.PI * vie);
            int rgb = k % 2 == 0 ? OR : melange(ne, OR_CLAIR, VIOLET);
            d.ruban(sillage, s -> .06F * sin(Mth.PI * s), s -> argb(rgb, vif * sin(Mth.PI * s)));
        }
        d.fin();
    }

    // ------------------------------------------------------------------ ciel

    private static float crepuscule(float t) {
        return doux(t, CREPUSCULE, 0, 7.3F, 1, EXPLOSION, 1, FIN + .4F, 0);
    }

    /** Dôme violet calme, nébuleuse et étoiles. Il s'efface à l'horizon, où {@link #brume} prend le relais. */
    private void ciel(float t) {
        float force = crepuscule(t);
        if (force <= 0) {
            return;
        }
        Dessin.translucide();
        d.debutCouleur();
        dome(t, force, false);
        d.fin();
        Dessin.additif();
        d.debut("energie");
        dome(t, force, true);
        d.fin();
        d.debut("lueur");
        for (Etoile e : etoiles) {
            float eclat = force * lisse((e.direction.z - .1F) / .3F) * (.65F + .35F * sin(1.3F * t + e.phase));
            if (!visible(e.direction)) {
                continue;
            }
            p.set(e.direction).mul(RAYON_CIEL * .97F);
            d.lueur(p.x, p.y, p.z, 1.7F * e.taille, argb(e.rgb, eclat));
        }
        d.fin();
    }

    /** Vrai si cette direction du ciel peut se trouver à l'écran. */
    private boolean visible(Vector3f direction) {
        return vue.set(d.ecranY).cross(d.ecranX).dot(direction) > .2F;
    }

    private void dome(float t, float force, boolean nebuleuse) {
        for (int j = 0; j < COURONNES_CIEL; j++) {
            for (int i = 0; i < SECTEURS_CIEL; i++) {
                float a = Mth.TWO_PI * (i + .5F) / SECTEURS_CIEL;
                float b = Mth.HALF_PI * puis((j + .5F) / COURONNES_CIEL, 1.35F);
                if (!visible(p.set(cos(b) * cos(a), cos(b) * sin(a), sin(b)))) {
                    continue;
                }
                pointDome(t, i, j, force, nebuleuse);
                pointDome(t, i + 1, j, force, nebuleuse);
                pointDome(t, i + 1, j + 1, force, nebuleuse);
                pointDome(t, i, j + 1, force, nebuleuse);
            }
        }
    }

    private void pointDome(float t, int i, int j, float force, boolean nebuleuse) {
        float a = Mth.TWO_PI * i / SECTEURS_CIEL;
        float k = (float) j / COURONNES_CIEL;
        float b = Mth.HALF_PI * puis(k, 1.35F);
        float x = cos(b) * cos(a);
        float y = cos(b) * sin(a);
        float z = sin(b);
        if (nebuleuse) {
            float bande = puis(borne(1 - Math.abs(.8F * x + .35F * y + .45F * z - .3F) / .75F), 1.5F) * lisse((z - .08F) / .35F);
            // reste à l'intérieur de la texture, dont les bords ne se raccordent pas
            float r = (1 - k) * .4F;
            d.point(RAYON_CIEL * .98F * x, RAYON_CIEL * .98F * y, RAYON_CIEL * .98F * z, .5F + r * cos(a) + .006F * t, .5F + r * sin(a),
                argb(0xA050E0, .3F * force * bande));
        } else {
            d.point(RAYON_CIEL * x, RAYON_CIEL * y, RAYON_CIEL * z,
                argb(melange(2.2F * k, HORIZON, k > .45F ? melange((k - .45F) / .55F, CIEL, NUIT) : CIEL), .92F * force * lisse(k / .28F)));
        }
    }

    /** Anneaux de runes empilés au-dessus de l'âme, qui tournent en sens opposés. */
    private void anneaux(float t, boolean ombre) {
        for (int k = 0; k < RUNES.length; k++) {
            float force = doux(t, ANNEAUX + .3F * k, 0, ANNEAUX + .3F * k + .7F, 1, RETOUR, 1, EXPLOSION + .25F, 0);
            if (force <= 0) {
                continue;
            }
            float[] n = ANNEAU[k];
            float passage = lin(t, IMPACT - .06F * k - .1F, 0, IMPACT - .06F * k, 1, IMPACT + .5F, 0);
            float r = n[0] * (.6F + .4F * force + .1F * passage + 1.2F * lisse((t - EXPLOSION + .05F) / .4F));
            float a = n[2] * t + 2 * (1 - force);
            // légèrement inclinés vers l'avant, pour que les runes se lisent d'en bas
            float pente = .32F;
            u.set(r * cos(a), r * sin(a) * cos(pente), -r * sin(a) * sin(pente));
            v.set(-r * sin(a), r * cos(a) * cos(pente), -r * cos(a) * sin(pente));
            p.set(0, .5F * AME_Y, n[1]);
            d.debut(RUNES[k]);
            if (ombre) {
                gommer(u, v, force);
            } else {
                d.plaque(p, u, v, 0, 0, 1, 1, argb(BLANC, force));
            }
            d.fin();
            if (!ombre) {
                d.debut("lueur");
                d.plaque(p, u.mul(1.5F), v.mul(1.5F), 0, 0, 1, 1, argb(VIOLET, (.12F + .4F * passage) * force));
                d.fin();
            }
        }
    }

    /** Efface le violet du ciel sous un sceau centré en {@link #p}, plusieurs fois : ses traits d'or absorbent peu le bleu. */
    private void gommer(Vector3f u, Vector3f v, float force) {
        for (int i = 0; i < 3; i++) {
            d.plaque(p, u, v, 0, 0, 1, 1, Dessin.ombre(0, .9F * force));
        }
    }

    // ------------------------------------------------------------------ main spectrale

    private static float presenceMain(float t) {
        return doux(t, MAIN, 0, MAIN + .8F, 1, RETOUR, 1, EXPLOSION + .25F, 0);
    }

    /** La main descend paume vers le bas, l'avant-bras venant du haut du ciel, puis remonte un peu en s'effaçant. */
    private void placerMain(float t) {
        float descente = doux(t, MAIN, 7, MAIN_POSEE, 0, RETOUR, 0, EXPLOSION + .25F, 1.2F) + .1F * sin(1.4F * t);
        axePaume.set(.12F, -.55F, -.85F).normalize();
        axeDoigts.set(.5F, .75F, -.42F);
        axeDoigts.fma(-axeDoigts.dot(axePaume), axePaume).normalize();
        axePouce.set(axeDoigts).cross(axePaume);
        main.set(-.3F, .5F * AME_Y - .3F, HAUTEUR_MAIN + descente);
    }

    /** Point du repère de la main. */
    private Vector3f surMain(float f, float l, float n, Vector3f sortie) {
        return sortie.set(main).fma(f, axeDoigts).fma(l, axePouce).fma(n, axePaume);
    }

    /**
     * Volume translucide de la main. Un premier passage, presque invisible, n'écrit que la profondeur : une seule
     * épaisseur se voit ensuite, sans laisser paraître les doigts à travers la paume.
     */
    private void main(float t) {
        float force = presenceMain(t);
        if (force <= 0) {
            return;
        }
        coupesPaume();
        float pli = doux(t, MAIN, .75F, MAIN_POSEE, .4F, IMPULSION - .1F, .52F, IMPULSION + .1F, .22F, RETOUR, .4F);
        for (int i = 0; i < DOIGTS.length; i++) {
            coupesDoigt(i, pli + .05F * sin(1.3F * t + i));
        }
        Dessin.translucide();
        RenderSystem.depthMask(true);
        d.debutCouleur();
        volumes(0);
        d.fin();
        RenderSystem.depthMask(false);
        d.debutCouleur();
        volumes(force);
        d.fin();
        Dessin.additif();
        lignesMain(t, force);
        sceauPaume(t, force);
    }

    private void coupesPaume() {
        for (int i = 0; i < PAUME.length; i++) {
            float[] c = PAUME[i];
            surMain(c[0], 0, 0, p);
            coupe(paume[i], p, axePouce, axePaume, c[1], c[2], c[3], .72F);
        }
    }

    /** Doigt : trois phalanges qui se plient vers la paume, renflées aux articulations, et un bout arrondi. */
    private void coupesDoigt(int i, float pli) {
        float[] g = DOIGTS[i];
        boolean pouce = i == POUCE;
        surMain(g[0], g[1], pouce ? .12F : 0, p);
        axe.set(axeDoigts).mul(cos(g[2])).fma(sin(g[2]), axePouce);
        normale.set(axePaume);
        lateral.set(axe).cross(normale).normalize();
        if (pouce) {
            tourner(.35F);
            normale.fma(-.45F, axePouce);
            normale.fma(-normale.dot(axe), axe).normalize();
            lateral.set(axe).cross(normale);
        }
        Coupe[] c = doigts[i];
        int n = 0;
        float r = g[3];
        for (int phalange = 0; phalange < 3; phalange++) {
            float angle = pli * (pouce ? .35F : phalange == 0 ? .55F : 1);
            tourner(angle / 2);
            float gros = r * (1 - .13F * phalange);
            coupe(c[n++], p, lateral, normale, gros * 1.06F, gros * 1.04F, 1, 1);
            tourner(angle / 2);
            float longueur = g[4 + phalange];
            p.fma(longueur * .5F, axe);
            coupe(c[n++], p, lateral, normale, gros * .91F, gros * .95F, 1, 1);
            p.fma(longueur * .5F, axe);
        }
        float bout = r * .74F;
        coupe(c[n++], p, lateral, normale, bout * .92F, bout * .9F, 1, 1);
        coupe(c[n++], p.fma(bout * .5F, axe), lateral, normale, bout * .72F, bout * .7F, 1, 1);
        coupe(c[n++], p.fma(bout * .3F, axe), lateral, normale, bout * .4F, bout * .38F, 1, 1);
        coupe(c[n], p.fma(bout * .1F, axe), lateral, normale, .01F, .01F, 1, 1);
    }

    /** Plie le doigt en cours vers la paume. */
    private void tourner(float angle) {
        q.set(axe);
        axe.mul(cos(angle)).fma(sin(angle), normale);
        normale.mul(cos(angle)).fma(-sin(angle), q);
    }

    /** Contour ovale d'un volume ; {@code rondeur} inférieure à 1 l'aplatit en rectangle arrondi. */
    private void coupe(Coupe c, Vector3f centre, Vector3f cote, Vector3f face, float largeur, float epaisseur, float opacite, float rondeur) {
        int n = c.points.length;
        c.opacite = opacite;
        for (int i = 0; i < n; i++) {
            float a = Mth.TWO_PI * i / n;
            float x = Math.signum(cos(a)) * puis(Math.abs(cos(a)), rondeur);
            float y = Math.signum(sin(a)) * puis(Math.abs(sin(a)), rondeur);
            c.points[i].set(centre).fma(x * largeur, cote).fma(y * epaisseur, face);
            c.normales[i].set(cote).mul(cos(a) * epaisseur).fma(sin(a) * largeur, face).normalize();
        }
    }

    private void volumes(float force) {
        volume(paume, force);
        for (Coupe[] doigt : doigts) {
            volume(doigt, force);
        }
    }

    /** Relie les coupes ; les faces tournées à l'opposé de la caméra ne sont pas tracées. */
    private void volume(Coupe[] coupes, float force) {
        for (Coupe c : coupes) {
            for (int i = 0; i < c.points.length; i++) {
                c.teintes[i] = force > 0 ? teinteMain(c.points[i], c.normales[i], c.opacite * force) : c.opacite < .5F ? 0 : argb(0, .005F);
            }
        }
        for (int j = 0; j + 1 < coupes.length; j++) {
            Coupe a = coupes[j];
            Coupe b = coupes[j + 1];
            int n = a.points.length;
            for (int i = 0; i < n; i++) {
                int k = (i + 1) % n;
                vue.set(d.camera).sub(a.points[i]);
                if (vue.dot(a.normales[i]) > 0 || vue.dot(a.normales[k]) > 0 || vue.dot(b.normales[i]) > 0 || vue.dot(b.normales[k]) > 0) {
                    d.point(a.points[i], a.teintes[i]);
                    d.point(a.points[k], a.teintes[k]);
                    d.point(b.points[k], b.teintes[k]);
                    d.point(b.points[i], b.teintes[i]);
                }
            }
        }
    }

    /** Violet profond de face, éclairé d'en bas par les anneaux, lavande lumineux sur les contours. */
    private int teinteMain(Vector3f point, Vector3f n, float opacite) {
        vue.set(d.camera).sub(point).normalize();
        float bord = puis(1 - Math.abs(vue.dot(n)), 2);
        float jour = borne(.35F + .3F * n.dot(axePaume) - .35F * n.x);
        int rgb = melange(1.1F * bord, melange(jour, 0x4A1EA6, 0xA873F5), 0xF0E2FF);
        return argb(rgb, opacite * (.62F + .36F * bord));
    }

    /** Lignes de la paume et plis des phalanges, tracés de lumière. */
    private void lignesMain(float t, float force) {
        float charge = lin(t, MAIN_POSEE - .5F, .55F, IMPULSION, 1, RETOUR, .6F);
        d.debut("halo");
        for (float[] l : LIGNES) {
            int segments = l.length / 2 - 1;
            for (int i = 0; i < ligne.length; i++) {
                float s = (float) i / (ligne.length - 1) * segments;
                int k = Math.min((int) s, segments - 1);
                courbe(l, k, s - k, segments);
                surMain(u.x, u.y, surfacePaume(u.x, u.y) + .04F, ligne[i]);
            }
            d.ruban(ligne, s -> .02F + .04F * sin(Mth.PI * s), s -> argb(OR_CLAIR, charge * force * borne(6 * s * (1 - s))));
        }
        for (Coupe[] doigt : doigts) {
            for (int j = 0; j <= 4; j += 2) {
                for (int i = 0; i < arc.length; i++) {
                    arc[i].set(doigt[j].points[i]).fma(.03F, doigt[j].normales[i]);
                }
                d.ruban(arc, s -> .045F, s -> argb(LAVANDE, .7F * force * sin(Mth.PI * s)));
            }
        }
        d.fin();
    }

    /** Courbe lisse (Catmull-Rom) entre les points d'une ligne ; résultat dans {@link #u}. */
    private void courbe(float[] l, int k, float s, int segments) {
        int avant = Math.max(k - 1, 0) * 2;
        int apres = Math.min(k + 2, segments) * 2;
        u.set(catmull(l[avant], l[2 * k], l[2 * k + 2], l[apres], s), catmull(l[avant + 1], l[2 * k + 1], l[2 * k + 3], l[apres + 1], s), 0);
    }

    private static float catmull(float a, float b, float c, float e, float s) {
        return .5F * (2 * b + (c - a) * s + (2 * a - 5 * b + 4 * c - e) * s * s + (3 * b - a - 3 * c + e) * s * s * s);
    }

    /** Hauteur de la peau au-dessus du plan de la paume. */
    private static float surfacePaume(float f, float l) {
        for (int i = 1; i < PAUME.length; i++) {
            if (f <= PAUME[i][0]) {
                float s = (f - PAUME[i - 1][0]) / (PAUME[i][0] - PAUME[i - 1][0]);
                float x = Math.min(.98F, Math.abs(l) / Mth.lerp(s, PAUME[i - 1][1], PAUME[i][1]));
                return Mth.lerp(s, PAUME[i - 1][2], PAUME[i][2]) * puis(1 - puis(x, 2 / .72F), .36F);
            }
        }
        return 0;
    }

    /** Sceau doré qui s'allume au creux de la paume avant l'impulsion. */
    private void sceauPaume(float t, float force) {
        float charge = force * lin(t, MAIN_POSEE - .6F, 0, IMPULSION, 1, RETOUR, .4F);
        if (charge <= 0) {
            return;
        }
        float a = .8F * t;
        surMain(0, 0, .72F, p);
        u.set(axeDoigts).mul(cos(a)).fma(sin(a), axePouce).mul(1.05F);
        v.set(axePouce).mul(cos(a)).fma(-sin(a), axeDoigts).mul(1.05F);
        Dessin.absorbant();
        d.debut("runes_trigrammes");
        gommer(u, v, charge);
        d.fin();
        Dessin.additif();
        d.debut("runes_trigrammes");
        d.plaque(p, u, v, 0, 0, 1, 1, argb(BLANC, charge));
        d.fin();
        d.debut("lueur");
        halo(p.x, p.y, p.z, 1.6F, 1.1F + lin(t, IMPULSION - .1F, 0, IMPULSION, 1, IMPACT + .2F, 0), argb(OR, .6F * charge));
        d.fin();
    }

    private void haloMain(float t, boolean corps) {
        float force = presenceMain(t);
        if (force > 0 && !corps) {
            halo(main.x, main.y, main.z, -2.5F, 7.5F, argb(VIOLET, .4F * force));
        }
    }

    /** Trait de lumière qui part de la paume, traverse les anneaux et l'âme, et finit au sol. */
    private void impulsion(float t) {
        float force = lin(t, IMPULSION, 0, IMPULSION + .05F, 1, IMPACT + .15F, 1, IMPACT + .5F, 0);
        if (force <= 0) {
            return;
        }
        float tete = borne((t - IMPULSION) / (IMPACT - IMPULSION));
        float queue = lisse((t - IMPACT - .1F) / .4F);
        surMain(0, 0, .75F, p);
        float suite = borne((t - IMPACT) / .12F);
        q.set(p).lerp(coeurAme, tete).lerp(u.set(coeurAme.x, coeurAme.y - .1F, SOL), suite);
        for (int i = 0; i < trait.length; i++) {
            trait[i].set(p).lerp(coeurAme, queue).lerp(q, i / 2F);
        }
        d.debut("halo");
        d.ruban(trait, s -> .5F, s -> argb(VIOLET, .6F * force * (.4F + .6F * s)));
        d.ruban(trait, s -> .16F, s -> argb(OR, .8F * force * (.4F + .6F * s)));
        d.ruban(trait, s -> .06F, s -> argb(BLANC, .9F * force));
        d.fin();
        d.debut("lueur");
        d.lueur(q.x, q.y, q.z, .5F, argb(OR_CLAIR, .6F * force * (1 - suite)));
        float r = 1.6F * borne((t - IMPACT) / .4F);
        d.plaque(u.set(coeurAme.x, coeurAme.y, SOL + .02F), axe.set(r, 0, 0), lateral.set(0, r, 0), 0, 0, 1, 1, argb(VIOLET, .8F * force * suite));
        d.fin();
    }

    // ------------------------------------------------------------------ naissance

    private void haloExplosion(float t, boolean corps) {
        float force = lin(t, EXPLOSION - .02F, 0, EXPLOSION + .06F, 1, EXPLOSION + .3F, .7F, EXPLOSION + .95F, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        float souffle = puis(borne((t - EXPLOSION) / .7F), .5F);
        halo(0, 0, POITRINE, -.4F, 2 + 4 * souffle, corps ? Dessin.ombre(VIOLET_SOMBRE, .9F * force) : argb(VIOLET, .85F * force));
        halo(0, 0, POITRINE, .4F, .9F + 2.1F * souffle, corps ? Dessin.ombre(OR_SOMBRE, .6F * force) : argb(OR, force));
    }

    /** Gerbe de rayons partie de {@code centre} à l'instant {@code debut}. */
    private void rayons(float t, float debut, Vector3f centre, float echelle) {
        if (t <= debut || t >= debut + .85F || premierePersonne) {
            return;
        }
        d.debut("halo");
        for (Eclat e : rayons) {
            float s = (t - debut) / e.duree;
            if (s >= 1) {
                continue;
            }
            float loin = echelle * e.portee * puis(s, .45F);
            float pres = loin * lisse(1.2F * s);
            for (int i = 0; i < trait.length; i++) {
                trait[i].set(centre).fma(.1F + Mth.lerp(i / 2F, pres, loin), e.direction);
            }
            float vif = .9F * (1 - s) * recul(trait[2], 1, 2);
            d.ruban(trait, x -> .7F * e.taille * Mth.sqrt(echelle), x -> argb(e.rgb, vif * 4 * x * (1 - x)));
        }
        d.fin();
    }

    /** Onde au sol et rideau bas de lumière : front doré, traîne violette. */
    private void onde(float t, boolean ombre) {
        float s = (t - EXPLOSION) / DUREE_ONDE;
        float r = RAYON_ONDE * (1 - puis(1 - s, 1.8F));
        float force = lisse(s / .06F) * (1 - puis(s, 1.5F));
        d.debutCouleur();
        ondeBris(t, ombre);
        for (int i = 0; s > 0 && s < 1 && i < COTES_ONDE; i++) {
            float a0 = Mth.TWO_PI * i / COTES_ONDE;
            float a1 = Mth.TWO_PI * (i + 1) / COTES_ONDE;
            bandeOnde(a0, a1, .55F * r, SOL + .02F, 0, r - .2F, SOL + .02F, VIOLET, .55F * force, ombre);
            bandeOnde(a0, a1, r - .2F, SOL + .02F, VIOLET, r, SOL + .02F, OR, .9F * force, ombre);
            bandeOnde(a0, a1, r, SOL, OR, r, .5F, VIOLET, .75F * force, ombre);
            bandeOnde(a0, a1, r, .5F, VIOLET, r + .15F, 1.5F, 0, .75F * force, ombre);
        }
        d.fin();
    }

    /** Petite onde horizontale du bris, à hauteur du ventre. */
    private void ondeBris(float t, boolean ombre) {
        float s = (t - BRIS) / .8F;
        if (s <= 0 || s >= 1) {
            return;
        }
        float r = .2F + 2.6F * (1 - puis(1 - s, 2));
        float force = lisse(s / .1F) * (1 - s);
        for (int i = 0; i < COTES_ONDE; i++) {
            float a0 = Mth.TWO_PI * i / COTES_ONDE;
            float a1 = Mth.TWO_PI * (i + 1) / COTES_ONDE;
            bandeOnde(a0, a1, .7F * r, noyau.z, 0, r, noyau.z, VIOLET, .6F * force, ombre);
            bandeOnde(a0, a1, r, noyau.z, OR, 1.04F * r, noyau.z, 0, .9F * force, ombre);
        }
    }

    /** Bande entre deux cercles ; une couleur 0 est transparente. */
    private void bandeOnde(float a0, float a1, float r0, float z0, int c0, float r1, float z1, int c1, float force, boolean ombre) {
        pointOnde(a0, r0, z0, c0, force, ombre);
        pointOnde(a1, r0, z0, c0, force, ombre);
        pointOnde(a1, r1, z1, c1, force, ombre);
        pointOnde(a0, r1, z1, c1, force, ombre);
    }

    private void pointOnde(float a, float r, float z, int rgb, float force, boolean ombre) {
        p.set(r * cos(a), r * sin(a), z);
        float vif = rgb == 0 ? 0 : force * recul(p, 1, 2.8F);
        d.point(p, ombre ? Dessin.ombre(rgb == OR ? OR_SOMBRE : VIOLET_SOMBRE, .8F * vif) : argb(rgb == 0 ? VIOLET : rgb, vif));
    }

    /** Grande âme lumineuse qui se dresse un instant derrière le joueur. */
    private void silhouetteFinale(float t) {
        float force = doux(t, SILHOUETTE, 0, SILHOUETTE + .35F, 1, 11.4F, .85F, FIN + .1F, 0);
        if (force <= 0) {
            return;
        }
        float taille = doux(t, SILHOUETTE, 1.6F, 11.2F, 2.05F, FIN, 2.15F);
        p.set(0, 1.1F, .1F);
        d.debut("lueur");
        d.lueur(0, 1.8F, 2.5F, 2.7F, argb(OR, .5F * force));
        d.fin();
        Dessin.absorbant();
        corps.silhouette(d, p, taille, false, Dessin.ombre(VIOLET_SOMBRE, .7F * force));
        Dessin.additif();
        corps.silhouette(d, p, taille, false, argb(VIOLET, .8F * force));
        corps.silhouette(d, p.set(0, 1.08F, .06F), taille * 1.02F, false, argb(OR, .28F * force));
    }

    // ------------------------------------------------------------------ particules

    private void grain(float taille, int rgb, float force) {
        d.pixel(p.x, p.y, p.z, taille * Math.min(1, p.distance(d.camera) / 3), 1, argb(rgb, force * recul(p, .7F, 1.4F)));
    }

    private void convergents(float t) {
        for (Convergent c : convergents) {
            float s = (t - c.debut) / c.duree;
            if (s <= 0 || s >= 1) {
                continue;
            }
            p.set(c.depart).mul(1 - s * s).rotateZ(c.tour * s * s).add(noyau);
            p.z = Math.max(p.z, .05F);
            grain(c.taille, c.rgb, lisse(s / .25F) * (1 - lisse((s - .85F) / .15F)));
        }
    }

    /** Grains blancs et violets autour de l'âme, chacun suivi d'une courte traîne. */
    private void orbites(float t) {
        float force = doux(t, 4.1F, 0, 5.2F, 1, RETOUR, 1, EXPLOSION, 0);
        if (force <= 0) {
            return;
        }
        for (Orbite o : orbites) {
            float r = o.rayon * (1.6F - .6F * force);
            for (int k = 0; k < 3; k++) {
                float a = o.phase + o.vitesse * (t - .06F * k);
                p.set(coeurAme).fma(r * cos(a), o.u).fma(r * sin(a), o.v);
                grain(o.taille * (1 - .2F * k), o.rgb, force * (1 - .3F * k));
            }
        }
    }

    private void eclats(float t) {
        for (Eclat e : eclats) {
            float s = (t - EXPLOSION) / e.duree;
            if (s <= 0 || s >= 1) {
                continue;
            }
            p.set(0, 0, POITRINE).fma(e.portee * (1 - puis(1 - s, 2.5F)), e.direction);
            p.z = Math.max(.05F, p.z - .9F * s * s);
            grain(e.taille, e.rgb, 1 - lisse((s - .4F) / .6F));
        }
    }

    /** Petites lueurs d'or et de violet qui montent autour du joueur dans l'aura finale. */
    private void braises(float t) {
        float force = doux(t, 11, 0, FIN, 1, DUREE - .05F, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        for (int k = 0; k < NB_BRAISES; k++) {
            float vie = fract(.3F * t + k * .618F);
            float a = k * 2.4F + .8F * t;
            float r = .6F + .25F * sin(k * 1.7F);
            p.set(r * cos(a), r * sin(a), 2.3F * vie);
            grain(.045F, k % 3 == 0 ? BLANC : k % 3 == 1 ? OR : VIOLET, force * sin(Mth.PI * vie));
        }
    }
}
