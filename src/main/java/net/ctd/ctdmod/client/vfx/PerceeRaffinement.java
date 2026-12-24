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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.vfx.Corps.Membre;
import net.ctd.ctdmod.tribulation.Transition;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Transition vers le royaume 11 : Dao Refinement. Une aura d'encre et d'or s'éveille et tout ploie : le sol s'enfonce en
 * cercles, les pierres retombent. Un souverain sans visage se dresse derrière le joueur et ouvre les bras autour d'un astre
 * noir ; une onde sombre enchaîne les créatures et relie les alliés. Le souverain entre enfin dans le corps du joueur, et
 * un immense taiji se referme sous ses pieds.
 * <p>
 * Le noir se trace en mélange translucide ou absorbant, toujours bordé d'or pour se lire aussi de nuit.
 */
final class PerceeRaffinement extends Percee {

    private static final int OR = 0xFFA834;
    private static final int OR_CLAIR = 0xFFD37A;
    private static final int OR_MAT = 0xDE8E24;
    private static final int OR_SOMBRE = 0x7A4508;
    private static final int BLANC_CHAUD = 0xFFF1D2;
    private static final int NOIR = 0x050403;
    private static final int POUSSIERE = 0x74644C;
    private static final int PIERRE = 0x6E675E;
    private static final int VIOLET = 0xA56BFF;
    private static final int VIOLET_PALE = 0xD9BCFF;
    private static final int VIOLET_SOMBRE = 0x2C1152;
    private static final int HORIZON = 0x1E1612;
    private static final int ZENITH = 0x0C0A0C;

    private static final float DUREE = Transition.duree(11);
    private static final float FIN = DUREE - AURA;
    private static final float CERCLES = .55F;
    private static final float ECART_CERCLES = .42F;
    private static final float CHUTE_CERCLE = .32F;
    private static final float SYMBOLES = 1.1F;
    private static final float DISTORSION = 1.3F;
    /** Tout ce qui flottait est plaqué au sol. */
    private static final float POIDS = 2.75F;
    private static final float SOUVERAIN = 3.2F;
    private static final float BRAS = 4.3F;
    private static final float ASTRE = 4.6F;
    private static final float ANNEAUX = 5.75F;
    private static final float ONDE = 7.3F;
    private static final float DUREE_ONDE = 2.1F;
    private static final float DUREE_CHAINES = 2.2F;
    private static final float FUSION = 9.6F;
    private static final float CHOC = FUSION + .8F;
    private static final float OUVERTURE = CHOC - .12F;
    private static final float CONTRACTION = 11.3F;
    private static final float DISPARITION = CONTRACTION + .5F;

    private static final float SOL = .02F;
    private static final float RAYON_CIEL = 90;
    private static final float RAYON_ONDE = 24;
    private static final double PORTEE = 12;
    private static final int MAX_CIBLES = 12;
    private static final float RAYON_SYMBOLE = 7;
    private static final float RAYON_ASTRE = 1.4F;
    private static final Vector3f CENTRE_ASTRE = new Vector3f(0, 2.1F, 1.85F);

    /** Souverain : distance derrière le joueur, cadre de l'image du corps, taille de la manche (blocs). */
    private static final float DISTANCE_SOUVERAIN = 5;
    private static final float DEMI_LARGEUR_CORPS = 2.45F;
    private static final float BAS_CORPS = -.3F;
    private static final float HAUT_CORPS = 9.5F;
    private static final float ECHELLE_MANCHE = .84F;
    private static final float LONGUEUR_MANCHE = 6.9F * ECHELLE_MANCHE;
    private static final float HAUT_MANCHE = .97F * ECHELLE_MANCHE;
    private static final float HAUTEUR_MANCHE = 4.14F * ECHELLE_MANCHE;
    private static final float STATURE = 1.1F;
    private static final int LIGNES_CORPS = 14;
    private static final int PAS_MANCHE = 18;
    private static final int LIGNES_MANCHE = 3;
    private static final ResourceLocation IMAGE_CORPS = image("raffinement_corps");
    private static final ResourceLocation IMAGE_MANCHE = image("raffinement_manche");

    /** Cercles au sol, du plus petit au plus grand : rayon, demi-largeur du trait. */
    private static final float[][] RAYONS = {{.95F, .1F}, {1.6F, .08F}, {2.4F, .11F}, {3.35F, .08F}, {4.5F, .13F}};
    /** Anneaux d'énergie de l'astre : inclinaison et azimut de leur axe (radians), retard. */
    private static final float[][] PLANS = {{.25F, .4F, 0}, {1.35F, 1.2F, .14F}, {1.0F, -.7F, .28F}, {1.5F, 2.7F, .42F}, {.65F, 2.2F, .56F}};
    /** Colonnes d'une flamme : position dans la largeur, opacité ; or sur les bords, noir au cœur. */
    private static final float[][] FLAMME = {{-1, 0}, {-.74F, .95F}, {-.46F, .97F}, {.46F, .97F}, {.74F, .95F}, {1, 0}};

    /** Racines des flammes, par paires symétriques : 0 tête ou 1 tronc, x et y en pixels du modèle, hauteur, penchant. */
    private static final float[][] RACINES = {{0, 1.6F, -5, .75F, .2F}, {1, 5, 1, 1.25F, .8F}, {0, 3.6F, -1, .95F, .6F}, {1, 6, 8, 1.2F, 1.1F}, {1, 4, 13, .95F, .8F},
        {1, 7, 4, 1.35F, 1.4F}, {1, 4.5F, 20, 1.15F, .5F}, {1, 5.5F, 11, 1, 1.3F}};
    private static final int NB_FLAMMES = 2 * RACINES.length;
    private static final int PAS_FLAMME = 7;
    private static final int NB_SYMBOLES = 9;
    private static final int NB_CAILLOUX = 26;
    private static final int NB_BOUFFEES = 18;
    private static final int NB_GOUTTES = 44;
    private static final int NB_RAYONS = 30;
    private static final int NB_FILETS = 9;
    private static final int NB_CHAINES = 5;
    private static final int NB_BRAISES = 50;
    private static final int COTES_CERCLE = 40;
    private static final int COTES_ONDE = 36;
    private static final int COTES_ANNEAU = 64;
    private static final int COTES_ASTRE = 36;
    private static final int BANDES_TAIJI = 40;
    private static final int SECTEURS_CIEL = 16;
    private static final int COURONNES_CIEL = 4;
    private static final int MAILLONS = 12;

    private static final Map<Integer, Son> SONS = Map.of(
        8, new Son(SoundEvents.WARDEN_HEARTBEAT, 1, .55F),
        Math.round(POIDS * 20), new Son(SoundEvents.MACE_SMASH_GROUND_HEAVY, .6F, .6F),
        Math.round(SOUVERAIN * 20) + 4, new Son(SoundEvents.ELDER_GUARDIAN_CURSE, .4F, .5F),
        Math.round(ANNEAUX * 20), new Son(SoundEvents.BEACON_POWER_SELECT, .7F, .55F),
        Math.round(ONDE * 20), new Son(SoundEvents.WARDEN_SONIC_BOOM, .45F, .5F),
        Math.round(ONDE * 20) + 12, new Son(SoundEvents.CHAIN_PLACE, .9F, .6F),
        Math.round(CHOC * 20), new Son(SoundEvents.GENERIC_EXPLODE.value(), .45F, .5F),
        Math.round(CONTRACTION * 20), new Son(SoundEvents.BEACON_DEACTIVATE, .7F, .6F));

    /** Langue d'encre qui part d'un point du corps (pixels du modèle) ; {@code cote} : penchant vers la gauche ou la droite. */
    private record Flamme(Membre membre, Vector3f source, float hauteur, float largeur, float phase, float cote) {
    }

    /** Place ou élan, retard, durée et taille d'un petit élément. */
    private record Grain(Vector3f place, float debut, float duree, float taille) {
    }

    /** Être vivant touché par l'onde. */
    private static final class Cible {
        final LivingEntity etre;
        final boolean allie;
        final Vector3f place = new Vector3f();
        float largeur;
        float hauteur;

        Cible(LivingEntity etre, boolean allie) {
            this.etre = etre;
            this.allie = allie;
            largeur = etre.getBbWidth();
            hauteur = etre.getBbHeight();
        }
    }

    private final Flamme[] flammes = new Flamme[NB_FLAMMES];
    private final Grain[] cailloux = new Grain[NB_CAILLOUX];
    private final Grain[] bouffees = new Grain[NB_BOUFFEES];
    private final Grain[] gouttes = new Grain[NB_GOUTTES];
    private final Grain[] braises = new Grain[NB_BRAISES];
    private final float[] alea = new float[64];
    private final List<Cible> cibles = new ArrayList<>();

    private final Vector3f[] ligne = vecteurs(12);
    private final Vector3f[] rayon = vecteurs(2);
    private final Vector3f[] cercle = vecteurs(COTES_ANNEAU + 1);
    private final Vector3f[][] toile = {vecteurs(LIGNES_MANCHE + 1), vecteurs(LIGNES_MANCHE + 1)};
    /** Rangée précédente d'une flamme, et dernier sommet tracé. */
    private final Vector3f[] rangFlamme = vecteurs(FLAMME.length);
    private final int[] teintesFlamme = new int[FLAMME.length];
    private final Vector3f precedent = new Vector3f();
    private int teintePrecedente;
    /** Pieds du souverain, sa taille, et l'horizontale de son plan, tourné vers la caméra. */
    private final Vector3f pieds = new Vector3f();
    private final Vector3f plan = new Vector3f();
    private float taille;
    private final Vector3f p = new Vector3f();
    private final Vector3f q = new Vector3f();
    private final Vector3f u = new Vector3f();
    private final Vector3f v = new Vector3f();
    private final Vector3f w = new Vector3f();
    private final Vector3f vue = new Vector3f();
    private final Vector3f poitrine = new Vector3f();

    PerceeRaffinement(Player joueur, long graine) {
        super(joueur, graine);
        for (int i = 0; i < NB_FLAMMES; i++) {
            float[] racine = RACINES[i / 2];
            float cote = i % 2 == 0 ? 1 : -1;
            flammes[i] = new Flamme(racine[0] == 0 ? Membre.TETE : Membre.TORSE,
                new Vector3f(cote * racine[1] + entre(-.6F, .6F), racine[2] + entre(-1, 1), 2), racine[3] * entre(.9F, 1.1F), entre(.2F, .3F),
                entre(0, 7), cote * racine[4]);
        }
        for (int i = 0; i < NB_CAILLOUX; i++) {
            cailloux[i] = new Grain(autour(1.1F, 4.6F, entre(.35F, 1.5F)), entre(0, .8F), entre(-.05F, .1F), entre(.05F, .13F));
        }
        for (int i = 0; i < NB_BOUFFEES; i++) {
            float a = Mth.TWO_PI * (i + entre(-.3F, .3F)) / NB_BOUFFEES;
            bouffees[i] = new Grain(new Vector3f(cos(a), sin(a), entre(.15F, .4F)), entre(0, .12F), entre(1, 1.6F), entre(.5F, .9F));
        }
        for (int i = 0; i < NB_GOUTTES; i++) {
            gouttes[i] = new Grain(autour(2, 5, entre(-.2F, 3)), entre(0, 1), entre(1.1F, 1.8F), entre(.04F, .09F));
        }
        for (int i = 0; i < NB_BRAISES; i++) {
            braises[i] = new Grain(autour(1.5F, 6.5F, entre(1, 4.5F)), entre(0, .08F), entre(1, 1.9F), entre(.035F, .08F));
        }
        for (int i = 0; i < alea.length; i++) {
            alea[i] = hasard.nextFloat();
        }
        if (joueur != null) {
            // déjà chargées quand le souverain apparaît
            Minecraft.getInstance().getTextureManager().preload(IMAGE_CORPS, Util.backgroundExecutor());
            Minecraft.getInstance().getTextureManager().preload(IMAGE_MANCHE, Util.backgroundExecutor());
        }
    }

    private static ResourceLocation image(String nom) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/vfx/transition/" + nom + ".png");
    }

    private Vector3f autour(float r0, float r1, float z) {
        float a = entre(0, Mth.TWO_PI);
        float r = entre(r0, r1);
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

    /** Plongée sur les cercles, contre-plongée sur le souverain, recul pour l'onde, plongée sur le symbole, retour de face. */
    @Override
    Cadre cadre(float t) {
        float lacet = doux(t, 0, 0, 2.2F, -20, 4.6F, -8, 6.9F, 11, 9, 5, 11, -9, FIN, 0);
        float tangage = doux(t, 0, 8, 1.7F, 17, 3, 9, 4.7F, -19, ONDE - .2F, -18, 8.4F, 10, FUSION, 6, CHOC, 14, 11, 40, CONTRACTION, 40, FIN, 4);
        float distance = doux(t, 0, 4, 1.7F, 4.7F, 3, 4.2F, 4.7F, 4.9F, ONDE - .2F, 5, 8.4F, 8.2F, FUSION, 7.2F, CHOC, 5.4F, 11, 9, CONTRACTION, 8.6F, FIN, 3.7F);
        float hauteur = doux(t, 0, 1.1F, 1.7F, .9F, 3, 1.2F, 4.7F, 3, ONDE - .2F, 3, 8.4F, 2.9F, FUSION, 2.9F, CHOC, 1.3F, 11, .8F, CONTRACTION, .8F, FIN, 1.2F);
        return new Cadre(lacet, tangage, distance, hauteur);
    }

    /** Tête inclinée qui se relève, bras qui s'ouvrent avec ceux du souverain, paume vers le sol, puis mains dans le dos. */
    @Override
    void poser(PlayerModel<?> m, float t) {
        float ouvre = doux(t, BRAS, 0, 6, 1, ONDE - .5F, 1, ONDE - .05F, 0);
        float pese = doux(t, ONDE - .5F, 0, ONDE - .15F, -.5F, ONDE + .1F, 1, FUSION, 1, CHOC, 0);
        float recoit = doux(t, FUSION, 0, CHOC, 1, CHOC + .3F, 1, CHOC + 1, 0);
        float dos = doux(t, CHOC + .3F, 0, 11.6F, 1, DUREE - .5F, 1, DUREE, 0);
        float force = doux(t, .1F, 0, .9F, 1, DUREE - .5F, 1, DUREE, 0);
        float tete = doux(t, .1F, 0, 1.4F, .38F, POIDS, .3F, BRAS, -.1F, ONDE, -.05F, CHOC, .3F, 11.6F, -.17F, DUREE - .5F, -.17F, DUREE, 0);
        m.head.xRot = Mth.lerp(force, m.head.xRot, 0) + tete;
        m.head.yRot *= 1 - force;
        for (int cote = -1; cote <= 1; cote += 2) {
            var bras = cote < 0 ? m.rightArm : m.leftArm;
            float droite = cote < 0 ? pese : .15F * pese;
            bras.xRot = Mth.lerp(force, bras.xRot, -.35F * ouvre - 1.15F * droite - .3F * recoit + .62F * dos);
            bras.yRot = Mth.lerp(force, bras.yRot, 0);
            bras.zRot = Mth.lerp(force, bras.zRot, -cote * (.1F + .95F * ouvre + .15F * droite + .3F * recoit) + cote * .42F * dos);
            var jambe = cote < 0 ? m.rightLeg : m.leftLeg;
            jambe.xRot *= 1 - force;
            jambe.zRot = Mth.lerp(force, jambe.zRot, -cote * .05F * force);
        }
    }

    /** Assombrissement du monde, qui se lève quand le symbole se referme. */
    private static float penombre(float t) {
        return doux(t, .3F, 0, 2.6F, .72F, SOUVERAIN + 1, 1, CONTRACTION, .9F, FIN, 0);
    }

    @Override
    int brume(float t) {
        return argb(HORIZON, .8F * penombre(t));
    }

    @Override
    int voile(float t) {
        return argb(0, lin(t, ONDE - .1F, 0, ONDE + .1F, .16F, ONDE + .9F, 0, CHOC - .15F, 0, CHOC, .14F, CHOC + .6F, 0));
    }

    @Override
    float secousse(float t) {
        return lin(t, POIDS - .02F, 0, POIDS + .05F, .28F, POIDS + .6F, 0, ONDE, 0, ONDE + .1F, .3F, ONDE + 1, 0, CHOC - .02F, 0, CHOC + .06F, .42F,
            CHOC + .7F, 0);
    }

    // ------------------------------------------------------------------ créatures et alliés

    @Override
    void tick(int tick) {
        if (tick == Math.round(ONDE * 20)) {
            recenser();
        }
    }

    /** Êtres visibles les plus proches, une seule fois ; purement visuel. */
    private void recenser() {
        joueur.level().getEntitiesOfClass(LivingEntity.class, joueur.getBoundingBox().inflate(PORTEE),
                e -> e != joueur && e.isAlive() && !e.isInvisible() && !e.isSpectator() && !(e instanceof ArmorStand) && e.distanceTo(joueur) < PORTEE)
            .stream().sorted(Comparator.comparingDouble(joueur::distanceToSqr)).limit(MAX_CIBLES)
            .forEach(e -> cibles.add(new Cible(e, estAllie(e))));
    }

    private boolean estAllie(LivingEntity e) {
        return e instanceof Player || e instanceof OwnableEntity animal && joueur.getUUID().equals(animal.getOwnerUUID());
    }

    /** Suit les cibles à leur position affichée. */
    private void placerCibles() {
        cibles.removeIf(c -> c.etre.isRemoved());
        if (cibles.isEmpty()) {
            return;
        }
        float partiel = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        Vec3 origine = joueur.getPosition(partiel);
        for (Cible c : cibles) {
            d.scene(c.place.set(c.etre.getPosition(partiel).subtract(origine).toVector3f()));
        }
    }

    // ------------------------------------------------------------------ rendu

    @Override
    void dessiner(float t) {
        placerCibles();
        placerSouverain(t);
        corps.point(d, Membre.TORSE, 0, 4, -2, poitrine);

        Dessin.translucide();
        d.debutCouleur();
        ciel(t);
        solSombre(t);
        creux(t);
        assise(t);
        d.fin();
        cerclesDor(t);
        ondulationsSol(t);

        lueurSouverain(t);
        souverain(t);
        astre(t);
        murSombre(t);
        symbole(t);

        for (int passe = 0; passe < 2; passe++) {
            boolean fond = passe == 0;
            melanger(fond);
            anneauxAstre(t, fond);
            ondes(t, fond);
            poussiere(t, fond);
            filaments(t, fond);
        }

        Dessin.translucide();
        d.debutCouleur();
        cailloux(t);
        chaines(t);
        flammes(t);
        gouttes(t);
        braises(t);
        d.fin();
        symbolesFlottants(t);
        Dessin.additif();
        filetsFusion(t);
        eclatChoc(t);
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

    private static int melange(float x, int a, int b) {
        return FastColor.ARGB32.lerp(borne(x), a, b) & 0xFFFFFF;
    }

    /** Vaut 0 au contact de la caméra : rien ne doit la boucher. */
    private float recul(Vector3f point, float debut, float fin) {
        return lisse((point.distance(d.camera) - debut) / (fin - debut));
    }

    /** Couronne unie posée au sol, d'une couleur à l'autre. */
    private void couronne(float r0, int c0, float r1, int c1, float z, int cotes) {
        for (int i = 0; i < cotes; i++) {
            float a = Mth.TWO_PI * i / cotes;
            float b = Mth.TWO_PI * (i + 1) / cotes;
            d.point(r0 * cos(a), r0 * sin(a), z, c0);
            d.point(r0 * cos(b), r0 * sin(b), z, c0);
            d.point(r1 * cos(b), r1 * sin(b), z, c1);
            d.point(r1 * cos(a), r1 * sin(a), z, c1);
        }
    }

    /** Trait circulaire au sol, aux bords doux (texture « halo »). */
    private void traitSol(float r, float demi, float z, int c, int cotes) {
        for (int i = 0; i < cotes; i++) {
            float a = Mth.TWO_PI * i / cotes;
            float b = Mth.TWO_PI * (i + 1) / cotes;
            float r0 = Math.max(0, r - demi);
            d.point(r0 * cos(a), r0 * sin(a), z, 0, .5F, c);
            d.point(r0 * cos(b), r0 * sin(b), z, 0, .5F, c);
            d.point((r + demi) * cos(b), (r + demi) * sin(b), z, 1, .5F, c);
            d.point((r + demi) * cos(a), (r + demi) * sin(a), z, 1, .5F, c);
        }
    }

    // ------------------------------------------------------------------ pénombre

    /** Dôme sombre : l'horizon s'éteint, l'or peut se lire même en plein jour. */
    private void ciel(float t) {
        float force = penombre(t);
        if (force <= 0) {
            return;
        }
        for (int j = 0; j < COURONNES_CIEL; j++) {
            for (int i = 0; i < SECTEURS_CIEL; i++) {
                float a = Mth.TWO_PI * (i + .5F) / SECTEURS_CIEL;
                float b = Mth.HALF_PI * (j + .5F) / COURONNES_CIEL;
                if (vue.set(d.ecranY).cross(d.ecranX).dot(cos(b) * cos(a), cos(b) * sin(a), sin(b)) < .1F) {
                    continue;
                }
                pointCiel(i, j, force);
                pointCiel(i + 1, j, force);
                pointCiel(i + 1, j + 1, force);
                pointCiel(i, j + 1, force);
            }
        }
    }

    private void pointCiel(int i, int j, float force) {
        float a = Mth.TWO_PI * i / SECTEURS_CIEL;
        float k = (float) j / COURONNES_CIEL;
        float b = Mth.HALF_PI * k;
        d.point(RAYON_CIEL * cos(b) * cos(a), RAYON_CIEL * cos(b) * sin(a), RAYON_CIEL * sin(b), argb(melange(1.5F * k, HORIZON, ZENITH), (.7F - .16F * k) * force));
    }

    /** Position du front de l'onde. */
    private static float frontOnde(float t) {
        float k = borne((t - ONDE) / DUREE_ONDE);
        return RAYON_ONDE * (1 - puis(1 - k, 1.9F));
    }

    /** Ombre laissée au sol par l'onde ; le symbole la ramène avec lui en se contractant. */
    private void solSombre(float t) {
        float avant = .3F * lisse((t - .4F) / 2) * (1 - lisse((t - ONDE - 1) / .8F));
        if (avant > 0) {
            couronne(0, argb(NOIR, avant), 3, argb(NOIR, avant), .5F * SOL, COTES_CERCLE / 2);
            couronne(3, argb(NOIR, avant), 9, argb(NOIR, 0), .5F * SOL, COTES_CERCLE / 2);
        }
        if (t <= ONDE || t >= DISPARITION) {
            return;
        }
        float r = frontOnde(t) * (1 - lisse((t - CONTRACTION) / (DISPARITION - CONTRACTION)));
        float force = .56F * (1 - .3F * lisse((t - ONDE - 1) / 2));
        couronne(0, argb(NOIR, force), .8F * r, argb(NOIR, force), .6F * SOL, COTES_ONDE);
        couronne(.8F * r, argb(NOIR, force), r, argb(NOIR, force * (1 - .8F * lisse((t - ONDE - 1) / 1.1F))), .6F * SOL, COTES_ONDE);
        couronne(r, argb(NOIR, force * (1 - .8F * lisse((t - ONDE - 1) / 1.1F))), 1.08F * r, argb(NOIR, 0), .6F * SOL, COTES_ONDE);
    }

    // ------------------------------------------------------------------ 1. éveil du Dao

    private static float presenceCercle(float t, int i) {
        float debut = CERCLES + i * ECART_CERCLES;
        return lisse((t - debut) / .25F) * (1 - lisse((t - (i % 2 == 0 ? FUSION : ONDE) - .1F * i) / (i % 2 == 0 ? .6F : .25F)));
    }

    /** Hauteur d'un cercle : il apparaît suspendu puis s'abat ; il s'enfonce encore d'un cran sous le poids. */
    private static float hauteurCercle(float t, int i) {
        float chute = borne((t - CERCLES - i * ECART_CERCLES - .18F) / CHUTE_CERCLE);
        return .8F * (1 - chute * chute * chute) * (1 - borne((t - POIDS) / .1F));
    }

    /** Marches d'ombre en dedans de chaque cercle : le sol paraît s'enfoncer. */
    private void creux(float t) {
        for (int i = 0; i < RAYONS.length; i++) {
            float force = presenceCercle(t, i) * (1 - borne(hauteurCercle(t, i) / .5F));
            if (force > 0) {
                float r = RAYONS[i][0];
                couronne(Math.max(.05F, r - .6F), argb(NOIR, 0), r, argb(NOIR, .8F * force), SOL * (1 + .15F * i), 20 + 8 * i);
            }
        }
    }

    private static float auraStable(float t) {
        return doux(t, DISPARITION - .1F, 0, FIN, 1, DUREE - 1, .8F, DUREE - .05F, 0);
    }

    /** Flaque d'ombre sous le joueur : le poids de l'aura, une fois stabilisée. */
    private void assise(float t) {
        float force = auraStable(t);
        if (force > 0) {
            couronne(0, argb(NOIR, .75F * force), .95F, argb(NOIR, .6F * force), SOL, COTES_CERCLE);
            couronne(.95F, argb(NOIR, .6F * force), 1.6F, argb(NOIR, 0), SOL, COTES_CERCLE);
        }
    }

    private void cerclesDor(float t) {
        Dessin.additif();
        d.debut("halo");
        for (int i = 0; i < RAYONS.length; i++) {
            float force = presenceCercle(t, i);
            if (force > 0) {
                float impact = borne(1 - Math.abs(t - CERCLES - i * ECART_CERCLES - .5F) / .3F) + borne(1 - Math.abs(t - POIDS - .1F) / .35F);
                traitSol(RAYONS[i][0], RAYONS[i][1] * (1 + .6F * impact), hauteurCercle(t, i) + 2 * SOL,
                    argb(melange(.6F * impact, OR, BLANC_CHAUD), .85F * force), 20 + 8 * i);
            }
        }
        float stable = auraStable(t);
        if (stable > 0) {
            traitSol(.95F + .02F * sin(2 * t), .08F, 2 * SOL, argb(OR, .8F * stable), COTES_CERCLE);
            traitSol(.72F, .03F, 2 * SOL, argb(OR_CLAIR, .6F * stable), COTES_CERCLE);
        }
        d.fin();
    }

    /** Rides d'or lentes qui partent sous le poids de chaque cercle. */
    private void ondulationsSol(float t) {
        Dessin.additif();
        d.debut("halo");
        rideSol(t, POIDS, 9, 1.5F, .5F, OR);
        rideSol(t, CHOC, 15, 1.3F, .9F, OR_CLAIR);
        rideSol(t, CHOC + .16F, 10, 1.3F, .6F, OR);
        d.fin();
    }

    private void rideSol(float t, float debut, float portee, float duree, float force, int rgb) {
        float k = (t - debut) / duree;
        if (k > 0 && k < 1) {
            traitSol(portee * (1 - puis(1 - k, 2.2F)), .15F + .35F * k, 2.5F * SOL, argb(rgb, force * puis(1 - k, 1.5F)), COTES_CERCLE);
        }
    }

    /** Rides translucides autour du corps, une ligne sombre contre une ligne claire : l'air semble se tordre. */
    private void ondes(float t, boolean fond) {
        float force = doux(t, DISTORSION, 0, DISTORSION + .6F, 1, SOUVERAIN, 1, SOUVERAIN + .8F, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        d.debut("halo");
        for (int k = 0; k < 3; k++) {
            float vie = fract(.42F * (t - DISTORSION) + k / 3F);
            float r = .9F + 2.9F * vie;
            float vif = force * sin(Mth.PI * vie);
            for (int i = 0; i <= COTES_ANNEAU; i++) {
                float a = Mth.TWO_PI * i / COTES_ANNEAU;
                float rr = r * (1 + .03F * sin(5 * a + 2 * t + k)) + (fond ? 0 : .09F);
                cercle[i].set(0, .4F, 1.1F).fma(rr * cos(a), d.ecranX).fma(.92F * rr * sin(a), d.ecranY);
            }
            d.ruban(cercle, s -> .11F, s -> fond ? Dessin.ombre(0x100C08, .6F * vif) : argb(0xFFE9C4, .3F * vif));
        }
        d.fin();
    }

    /** Pierres soulevées par l'éveil, puis plaquées au sol d'un coup. */
    private void cailloux(float t) {
        if (t < .5F || t > SOUVERAIN + 1.6F) {
            return;
        }
        float fondu = 1 - lisse((t - SOUVERAIN - .6F) / 1);
        for (Grain g : cailloux) {
            float monte = lisse((t - .6F - g.debut) / 1.3F);
            float tombe = borne((t - POIDS + .1F - g.duree) / .14F);
            float z = g.place.z * monte * (1 - tombe * tombe) + .06F * sin(3 * t + 9 * g.debut) * monte * (1 - tombe) + .4F * g.taille;
            float a = 3 * g.debut + .8F * t * (1 - tombe);
            pierre(p.set(g.place.x, g.place.y, z), g.taille, a, fondu * monte);
        }
    }

    /** Petit cube tourné autour de la verticale : trois faces au plus. */
    private void pierre(Vector3f c, float t, float angle, float alpha) {
        if (alpha <= 0) {
            return;
        }
        u.set(cos(angle), sin(angle), 0).mul(t / 2);
        v.set(-u.y, u.x, 0);
        w.set(0, 0, .4F * t);
        vue.set(d.camera).sub(c);
        facePierre(c, u, v, w, argb(melange(.45F, PIERRE, 0), alpha));
        facePierre(c, v, w, u, argb(melange(.6F, PIERRE, 0), alpha));
        facePierre(c, w, u, v, argb(PIERRE, alpha));
    }

    private void facePierre(Vector3f c, Vector3f normale, Vector3f a, Vector3f b, int couleur) {
        float s = normale.dot(vue) > 0 ? 1 : -1;
        for (int i = 0; i < 4; i++) {
            float x = i == 0 || i == 3 ? -1 : 1;
            float y = i < 2 ? -1 : 1;
            d.point(c.x + s * normale.x + x * a.x + y * b.x, c.y + s * normale.y + x * a.y + y * b.y, c.z + s * normale.z + x * a.z + y * b.z, couleur);
        }
    }

    /** Poussière lourde : elle s'écarte au ras du sol et retombe. */
    private void poussiere(float t, boolean fond) {
        d.debut("lueur");
        souffle(t, POIDS, 1.4F, 3.2F, .36F, fond);
        souffle(t, ONDE, 1, 6, .36F, fond);
        souffle(t, CHOC, .8F, 5, .4F, fond);
        d.fin();
    }

    private void souffle(float t, float instant, float depart, float portee, float force, boolean fond) {
        for (Grain g : bouffees) {
            float k = (t - instant - g.debut) / g.duree;
            if (k <= 0 || k >= 1) {
                continue;
            }
            float r = depart + portee * (1 - puis(1 - k, 2.5F));
            float l = g.taille * (.7F + 1.3F * k);
            p.set(g.place.x * r, g.place.y * r, .5F * l + .5F * g.place.z * sin(Mth.PI * k));
            float vif = force * lisse(k * 8) * (1 - k) * recul(p, 1.5F, 3);
            d.plaque(p, u.set(d.ecranX).mul(1.5F * l), v.set(d.ecranY).mul(.7F * l), 0, 0, 1, 1, teinte(fond, POUSSIERE, vif));
        }
    }

    /** Gouttes d'encre et d'or attirées par le corps, puis par l'astre. */
    private void gouttes(float t) {
        float force = doux(t, .1F, 0, .6F, 1, 2.2F, 1, POIDS, 0) + doux(t, ASTRE, 0, ASTRE + .3F, 1, ANNEAUX - .3F, 1, ANNEAUX + .2F, 0);
        if (force <= 0) {
            return;
        }
        boolean versAstre = t > SOUVERAIN;
        if (versAstre) {
            q.set(CENTRE_ASTRE);
        } else {
            q.set(poitrine);
        }
        for (int i = 0; i < NB_GOUTTES; i++) {
            Grain g = gouttes[i];
            float k = fract(t / g.duree + g.debut);
            float reste = 1 - k * k;
            float a = 1.6F * k * k;
            p.set(g.place.x * cos(a) - g.place.y * sin(a), g.place.x * sin(a) + g.place.y * cos(a), g.place.z - (versAstre ? 0 : .6F)).mul(reste * (versAstre ? .8F : .6F))
                .add(q).setComponent(2, Math.max(.05F, p.z));
            float vif = force * lisse(k * 5) * lisse((1 - k) * 6) * recul(p, 1.6F, 3);
            boolean or = i % 3 != 0;
            d.pixel(p.x, p.y, p.z, g.taille * (or ? .8F : 1.5F), 1, argb(or ? i % 2 == 0 ? OR : OR_CLAIR : NOIR, vif));
        }
    }

    // ------------------------------------------------------------------ aura

    /** Force de l'aura : agitée d'abord, étouffée pendant que le souverain parle, puis calme et stable. */
    private static float presenceAura(float t) {
        return doux(t, .15F, 0, 1.6F, 1, SOUVERAIN, 1, SOUVERAIN + 1, .6F, FUSION, .6F, CHOC, .3F, CHOC + .4F, 1.25F, FIN, 1, DUREE - 1.2F, .85F, DUREE - .05F, 0);
    }

    /** Flammes d'encre bordées d'or, attachées au corps et cachées par lui. */
    private void flammes(float t) {
        float force = presenceAura(t);
        if (force <= 0 || premierePersonne) {
            return;
        }
        float calme = lisse((t - CHOC) / 1.2F);
        // deux paires sur trois s'effacent devant le souverain
        float reduite = doux(t, SOUVERAIN, 1, SOUVERAIN + 1, 0, CHOC, 0, CHOC + .4F, 1);
        for (int i = 0; i < NB_FLAMMES; i++) {
            Flamme f = flammes[i];
            float part = i / 2 % 3 == 0 ? 1 : reduite;
            if (part <= 0) {
                continue;
            }
            corps.point(d, f.membre, f.source.x, f.source.y, f.source.z, p);
            vue.set(d.camera).sub(p).normalize();
            p.fma(-.22F, vue).fma(.07F * f.cote, d.ecranX);
            flamme(t, f, force * part, calme);
        }
    }

    private void flamme(float t, Flamme f, float force, float calme) {
        float souffle = .82F + .18F * sin(1.7F * t + 2 * f.phase);
        float h = f.hauteur * souffle * Math.min(1.15F, force) * Mth.lerp(calme, 1, .78F);
        float remous = Mth.lerp(calme, .17F, .11F);
        for (int j = 0; j <= PAS_FLAMME; j++) {
            float s = (float) j / PAS_FLAMME;
            float x = f.cote * (.34F * s - .3F * s * s) + remous * s * sin(3.3F * s - 2 * t + f.phase);
            float l = f.largeur * (.55F + 1.5F * s) * puis(1 - s, .8F) + .004F;
            u.set(p).fma(x, d.ecranX).add(0, 0, h * s);
            u.z = Math.max(u.z, .03F);
            float vif = Math.min(1, force) * lisse(s * 4 + .15F) * (1 - .2F * s);
            for (int i = 0; i < FLAMME.length; i++) {
                float[] c = FLAMME[i];
                v.set(u).fma(c[0] * l, d.ecranX);
                boolean bord = Math.abs(c[0]) > .5F;
                int couleur = argb(bord ? melange(s, OR, OR_CLAIR) : NOIR, vif * c[1]);
                sommetFlamme(i, j, v, couleur);
            }
        }
    }

    /** Relie chaque rangée à la précédente. */
    private void sommetFlamme(int i, int j, Vector3f place, int couleur) {
        if (j > 0 && i > 0) {
            d.point(rangFlamme[i - 1], teintesFlamme[i - 1]);
            d.point(rangFlamme[i], teintesFlamme[i]);
            d.point(place, couleur);
            d.point(precedent, teintePrecedente);
        }
        if (i > 0) {
            rangFlamme[i - 1].set(precedent);
            teintesFlamme[i - 1] = teintePrecedente;
        }
        if (i == FLAMME.length - 1) {
            rangFlamme[i].set(place);
            teintesFlamme[i] = couleur;
        }
        precedent.set(place);
        teintePrecedente = couleur;
    }

    /** Caractère du Dao, trigrammes et taiji en ronde lente, chacun sur sa tache d'encre. */
    private void symbolesFlottants(float t) {
        float force = doux(t, SYMBOLES, 0, SYMBOLES + 1, 1, SOUVERAIN + .4F, 1, SOUVERAIN + 1.4F, 0);
        if (force <= 0) {
            return;
        }
        Dessin.absorbant();
        d.debut("lueur");
        for (int i = 0; i < NB_SYMBOLES; i++) {
            float vif = placerSymbole(t, i, force);
            d.lueur(p.x, p.y, p.z, .62F, Dessin.ombre(0, .95F * vif));
        }
        d.fin();
        Dessin.additif();
        String[] textures = {"dao_texte", "runes_trigrammes", "taiji"};
        for (int genre = 0; genre < textures.length; genre++) {
            d.debut(textures[genre]);
            for (int i = genre; i < NB_SYMBOLES; i += textures.length) {
                float vif = placerSymbole(t, i, force);
                float r = genre == 1 ? .17F : .21F;
                u.set(d.ecranX).mul(r);
                v.set(d.ecranY).mul(r);
                int c = argb(genre == 2 ? OR_CLAIR : 0xFFFFFF, vif);
                if (genre == 1) {
                    trigramme(i, c);
                } else if (genre == 0) {
                    d.plaque(p, u, v, .466F, .0205F, .534F, .0885F, c);
                } else {
                    d.plaque(p, u, v, 0, 0, 1, 1, c);
                }
            }
            d.fin();
        }
    }

    /** Place le symbole dans {@link #p} et renvoie son opacité : il s'efface devant le visage et contre la caméra. */
    private float placerSymbole(float t, int i, float force) {
        float a = Mth.TWO_PI * i / NB_SYMBOLES + .32F * t;
        float r = 1.55F + .25F * (i % 2) + .8F * (1 - force);
        float poids = .3F * lisse((t - POIDS) / .12F) * (1 - lisse((t - POIDS - .12F) / .9F));
        p.set(r * cos(a), r * sin(a), .75F + .62F * (i * 2 % 3) + .06F * sin(1.6F * t + 2 * i) - poids);
        float devant = lisse((-sin(a) - .5F) / .35F);
        return force * (1 - devant) * recul(p, 1.4F, 2.4F);
    }

    /** Un des huit trigrammes de l'anneau, redressé. */
    private void trigramme(int numero, int couleur) {
        float angle = Mth.TWO_PI * (numero * 3 % 8) / 8;
        for (int i = 0; i < 4; i++) {
            float x = i == 0 || i == 3 ? -1 : 1;
            float y = i < 2 ? -1 : 1;
            float r = .395F + .066F * y;
            d.point(p.x + u.x * x + v.x * y, p.y + u.y * x + v.y * y, p.z + u.z * x + v.z * y, .5F + r * sin(angle) + .08F * x * cos(angle),
                .5F - r * cos(angle) + .08F * x * sin(angle), couleur);
        }
    }

    // ------------------------------------------------------------------ 2. le souverain

    /** Repliement du souverain vers le corps du joueur, de 0 à 1. */
    private static float fusion(float t) {
        return puis(borne((t - FUSION) / (CHOC - FUSION)), 1.8F);
    }

    private static float presenceSouverain(float t) {
        return .97F * lisse((t - SOUVERAIN) / .6F) * (1 - lisse((fusion(t) - .84F) / .16F));
    }

    private void placerSouverain(float t) {
        float k = fusion(t);
        taille = Mth.lerp(k, STATURE, .13F);
        pieds.set(0, DISTANCE_SOUVERAIN * (1 - k), Mth.lerp(k, 0, 1.1F - 5 * taille));
        plan.set(-(d.camera.y - pieds.y), d.camera.x - pieds.x, 0).normalize();
    }

    /** Point du plan du souverain : abscisse, hauteur, et avancée vers la caméra. */
    private Vector3f surPlan(float x, float z, float avance, Vector3f sortie) {
        return sortie.set(pieds).fma(taille * x, plan).add(taille * avance * plan.y, -taille * avance * plan.x, taille * z);
    }

    /** L'encre monte des pieds à la coiffe ; le bas de la robe se perd en fumée. */
    private static float encre(float t, float z) {
        float front = -1 + 13 * lisse((t - SOUVERAIN) / 1.9F);
        return lisse((front - z) / 2) * lisse((z + .2F) / .6F);
    }

    /** Éclat d'or qui accompagne le front de l'encre. */
    private static float eclatEncre(float t, float z) {
        float front = -1 + 13 * lisse((t - SOUVERAIN) / 1.9F);
        return borne(1 - Math.abs(front - 1 - z) / 1.6F);
    }

    /** Contre-jour : la silhouette noire se détache aussi d'un ciel de nuit. */
    private void lueurSouverain(float t) {
        float force = presenceSouverain(t) * lisse((t - SOUVERAIN - .3F) / 1.6F);
        if (force <= 0) {
            return;
        }
        Dessin.additif();
        d.debut("lueur");
        surPlan(0, 6.3F, -1.6F, p);
        d.lueur(p.x, p.y, p.z, 13 * taille, argb(OR_SOMBRE, force));
        surPlan(0, 8, -1.2F, p);
        d.lueur(p.x, p.y, p.z, 6 * taille, argb(OR, .5F * force));
        d.fin();
    }

    private void souverain(float t) {
        float force = presenceSouverain(t);
        if (force <= 0) {
            return;
        }
        Dessin.translucide();
        imageSouverain(t, force, false);
        if (t < SOUVERAIN + 2.2F) {
            Dessin.additif();
            imageSouverain(t, force, true);
        }
    }

    private void imageSouverain(float t, float force, boolean eclat) {
        d.debut(IMAGE_CORPS);
        for (int j = 0; j < LIGNES_CORPS; j++) {
            for (int i = 0; i < 4; i++) {
                float x = i == 0 || i == 3 ? -1 : 1;
                float s = (j + (i < 2 ? 0F : 1F)) / LIGNES_CORPS;
                float z = Mth.lerp(s, BAS_CORPS, HAUT_CORPS);
                surPlan(x * DEMI_LARGEUR_CORPS, z, 0, p);
                d.point(p.x, p.y, p.z, .5F + .5F * x, 1 - s, argb(0xFFFFFF, force * encre(t, z) * (eclat ? eclatEncre(t, z) : 1)));
            }
        }
        d.fin();
        d.debut(IMAGE_MANCHE);
        for (int cote = -1; cote <= 1; cote += 2) {
            manche(t, cote, force, eclat);
        }
        d.fin();
    }

    /** Ouverture des bras, avec une pesée des deux mains au départ de l'onde et un repli à la fusion. */
    private static float ouvertureBras(float t) {
        return doux(t, BRAS, 0, BRAS + 2, 1) - .16F * doux(t, ONDE - .5F, 0, ONDE - .15F, -.5F, ONDE + .15F, 1, ONDE + 1.4F, 0) - lisse((t - FUSION) / .5F);
    }

    /** Manche et main : l'image suit la courbe du bras, l'étoffe retombe à la verticale quand il se lève. */
    private void manche(float t, int cote, float force, boolean eclat) {
        float ouvert = ouvertureBras(t);
        float x = 1.02F;
        float z = 6.42F;
        float pas = LONGUEUR_MANCHE / PAS_MANCHE;
        for (int i = 0; i <= PAS_MANCHE; i++) {
            float s = (float) i / PAS_MANCHE;
            float angle = Mth.lerp(ouvert, -1.42F + .12F * s, .16F - .98F * s) + .02F * sin(1.1F * t - 2 * s);
            float pend = .85F * borne(cos(angle)) * lisse(s / .25F) * (1 - lisse((s - .72F) / .12F));
            float chute = Mth.lerp(pend, angle, 0) + pend * .05F * sin(1.4F * t - 3 * s);
            float avance = .1F + 1.7F * ouvert * s * s;
            for (int j = 0; j <= LIGNES_MANCHE; j++) {
                float h = HAUTEUR_MANCHE * j / LIGNES_MANCHE - HAUT_MANCHE;
                surPlan(cote * (x + h * sin(chute)), z - h * cos(chute), avance, toile[1][j]);
            }
            if (i > 0) {
                bandeManche(t, i, force, eclat);
            }
            for (int j = 0; j <= LIGNES_MANCHE; j++) {
                toile[0][j].set(toile[1][j]);
            }
            x += pas * cos(angle);
            z += pas * sin(angle);
        }
    }

    private void bandeManche(float t, int i, float force, boolean eclat) {
        for (int j = 0; j < LIGNES_MANCHE; j++) {
            for (int k = 0; k < 4; k++) {
                int a = k == 0 || k == 3 ? 0 : 1;
                int b = k < 2 ? 0 : 1;
                Vector3f place = toile[a][j + b];
                float s = (i - 1F + a) / PAS_MANCHE;
                float z = (place.z - pieds.z) / taille;
                float alpha = force * encre(t, z) * lisse(s / .12F) * (eclat ? eclatEncre(t, z) : 1);
                d.point(place.x, place.y, place.z, s, (float) (j + b) / LIGNES_MANCHE, argb(0xFFFFFF, alpha));
            }
        }
    }

    // ------------------------------------------------------------------ l'astre noir

    private static float tailleAstre(float t) {
        return doux(t, ASTRE, 0, ANNEAUX - .1F, 1, ANNEAUX + .1F, 1.12F, ANNEAUX + .5F, 1, FUSION - .1F, 1, CHOC - .15F, 0);
    }

    /** Éclipse : couronne d'or irrégulière, puis disque noir cerclé de feu. */
    private void astre(float t) {
        float r = RAYON_ASTRE * tailleAstre(t);
        if (r <= .01F) {
            return;
        }
        Vector3f c = CENTRE_ASTRE;
        Dessin.additif();
        d.debut("lueur");
        d.lueur(c.x, c.y + .2F, c.z, 2.5F * r, argb(OR, .75F));
        d.fin();
        d.debut("halo");
        for (int i = 0; i < NB_RAYONS; i++) {
            float a = Mth.TWO_PI * (i + .8F * alea[i]) / NB_RAYONS + .05F * t;
            float l = r * (.22F + .75F * alea[i + 30] * (.75F + .25F * sin(1.3F * t + 9 * alea[i])));
            rayon[0].set(c).fma(.93F * r * cos(a), d.ecranX).fma(.93F * r * sin(a), d.ecranY);
            rayon[1].set(c).fma((r + l) * cos(a), d.ecranX).fma((r + l) * sin(a), d.ecranY);
            d.ruban(rayon, s -> .1F * r * (1 - .85F * s), s -> argb(OR, .8F * (1 - s)));
        }
        d.fin();
        Dessin.translucide();
        d.debutCouleur();
        couronneAstre(c, 0, argb(NOIR, .98F), .8F * r, argb(NOIR, .98F));
        couronneAstre(c, .8F * r, argb(NOIR, .98F), .955F * r, argb(0x3A1E04, .98F));
        couronneAstre(c, .955F * r, argb(OR, 1), .985F * r, argb(BLANC_CHAUD, 1));
        couronneAstre(c, .985F * r, argb(BLANC_CHAUD, 1), 1.05F * r, argb(OR, 0));
        d.fin();
    }

    private void couronneAstre(Vector3f c, float r0, int c0, float r1, int c1) {
        for (int i = 0; i < COTES_ASTRE; i++) {
            for (int k = 0; k < 4; k++) {
                float a = Mth.TWO_PI * (i + (k == 1 || k == 2 ? 1 : 0)) / COTES_ASTRE;
                float r = k < 2 ? r0 : r1;
                p.set(c).fma(r * cos(a), d.ecranX).fma(r * sin(a), d.ecranY);
                d.point(p, k < 2 ? c0 : c1);
            }
        }
    }

    /** Grands anneaux d'encre et d'or, chacun dans son plan ; deux restent en orbite autour de l'astre. */
    private void anneauxAstre(float t, boolean fond) {
        d.debut("halo");
        for (int i = 0; i < PLANS.length; i++) {
            float k = (t - ANNEAUX - PLANS[i][2]) / 1.3F;
            if (k > 0 && k < 1) {
                float r = 1.5F + 8 * (1 - puis(1 - k, 1.7F));
                anneau(i, 0, r, (.12F + .16F * k), .95F * puis(1 - k, 1.2F) * lisse(k * 8), fond);
            }
        }
        float orbite = tailleAstre(t) * lisse((t - ASTRE - .5F) / .8F);
        if (orbite > 0) {
            for (int i = 1; i < 4; i += 2) {
                anneau(i, .35F * t * (i - 2), RAYON_ASTRE * (1.3F + .1F * i) * orbite, .045F, .8F * orbite, fond);
            }
        }
        d.fin();
    }

    private void anneau(int i, float precession, float r, float largeur, float force, boolean fond) {
        float azimut = PLANS[i][1] + precession;
        u.set(cos(azimut), sin(azimut), 0);
        v.set(-sin(azimut) * cos(PLANS[i][0]), cos(azimut) * cos(PLANS[i][0]), sin(PLANS[i][0]));
        for (int j = 0; j <= COTES_ANNEAU; j++) {
            float a = Mth.TWO_PI * j / COTES_ANNEAU;
            cercle[j].set(CENTRE_ASTRE).fma(r * cos(a), u).fma(r * sin(a), v);
        }
        d.ruban(cercle, s -> fond ? 1.8F * largeur : largeur, s -> {
            vue.set(cercle[Math.round(s * COTES_ANNEAU)]);
            float vif = force * recul(vue, 1.5F, 3.5F);
            return fond ? Dessin.ombre(0, .85F * vif) : argb(OR, vif);
        });
    }

    // ------------------------------------------------------------------ 3. domaine de suppression

    /** Crête de l'onde : un muret d'ombre qui court au sol, ourlé d'or. */
    private void murSombre(float t) {
        float k = (t - ONDE) / DUREE_ONDE;
        if (k <= 0 || k >= 1) {
            return;
        }
        float r = frontOnde(t);
        float force = lisse(k * 12) * (1 - lisse((k - .55F) / .45F));
        float h = .55F + .9F * k;
        Dessin.translucide();
        d.debutCouleur();
        couronne(.8F * r, argb(NOIR, 0), r, argb(NOIR, .75F * force), 1.5F * SOL, COTES_ONDE);
        for (int i = 0; i < COTES_ONDE; i++) {
            float a = Mth.TWO_PI * i / COTES_ONDE;
            float b = Mth.TWO_PI * (i + 1) / COTES_ONDE;
            p.set(r * cos(a), r * sin(a), .3F);
            int bas = argb(NOIR, .9F * force * recul(p, .8F, 3));
            d.point(p.x, p.y, 0, bas);
            d.point(r * cos(b), r * sin(b), 0, bas);
            d.point(1.03F * r * cos(b), 1.03F * r * sin(b), h, argb(NOIR, 0));
            d.point(1.03F * r * cos(a), 1.03F * r * sin(a), h, argb(NOIR, 0));
        }
        d.fin();
        Dessin.additif();
        d.debut("halo");
        traitSol(1.01F * r, .22F, 2.5F * SOL, argb(OR, .9F * force), COTES_ONDE);
        traitSol(.87F * r, .1F, 2.5F * SOL, argb(OR, .45F * force), COTES_ONDE);
        d.fin();
    }

    /** Instant où l'onde atteint une distance donnée. */
    private static float passage(float distance) {
        return ONDE + DUREE_ONDE * (1 - puis(1 - borne(distance / RAYON_ONDE), 1 / 1.9F));
    }

    private void chaines(float t) {
        if (t <= ONDE || t >= FUSION + .8F) {
            return;
        }
        boolean creature = false;
        for (Cible c : cibles) {
            if (!c.allie) {
                creature = true;
                entraver(t - passage(c.place.length()), c, cibles.size() <= 5 ? 2 : 1);
            }
        }
        if (!creature) {
            for (int i = 0; i < NB_CHAINES; i++) {
                chaineSol(t, i);
            }
        }
    }

    /** Anneaux de maillons qui se resserrent aux pieds de la créature, et particules violettes tirées vers le bas. */
    private void entraver(float s, Cible c, int nbAnneaux) {
        if (s <= 0 || s >= DUREE_CHAINES) {
            return;
        }
        float force = lisse(s / .25F) * (1 - lisse((s - DUREE_CHAINES + .6F) / .6F));
        float serre = 1 - puis(1 - borne(s / .6F), 3);
        for (int k = 0; k < nbAnneaux; k++) {
            float r = .62F * c.largeur + .12F + (1 - serre) * (.9F + .3F * k);
            float z = c.place.z + .12F + k * .28F * c.hauteur * serre;
            float corde = Mth.TWO_PI * r / MAILLONS;
            for (int i = 0; i < MAILLONS; i++) {
                float a = Mth.TWO_PI * i / MAILLONS + (k == 0 ? 1 : -1) * (.4F + 1.4F * (1 - serre));
                p.set(c.place.x + r * cos(a), c.place.y + r * sin(a), z + .04F * sin(3 * a + k));
                u.set(-sin(a), cos(a), 0);
                v.set(i % 2 == 0 ? 0 : cos(a), i % 2 == 0 ? 0 : sin(a), i % 2 == 0 ? 1 : 0);
                maillon(.8F * corde, .42F * corde, force * recul(p, 1, 2));
            }
        }
        for (int i = 0; i < 12; i++) {
            float vie = fract(.8F * s + alea[i]);
            float a = Mth.TWO_PI * alea[i + 12] + 1.5F * s;
            float r = .62F * c.largeur + .15F + .25F * alea[i + 24];
            float vif = force * sin(Mth.PI * vie);
            d.pixel(c.place.x + r * cos(a), c.place.y + r * sin(a), c.place.z + (c.hauteur + .3F) * (1 - vie * vie), .05F + .05F * alea[i + 30], 1.6F,
                argb(i % 3 == 0 ? VIOLET_PALE : VIOLET, vif));
        }
    }

    /** Sans créature alentour : une chaîne sort du sol au passage de l'onde, se cabre, puis y retourne. */
    private void chaineSol(float t, int i) {
        float angle = Mth.TWO_PI * (i + .5F) / NB_CHAINES + .5F * alea[i] - .3F;
        float distance = 3.1F + 1.6F * alea[i + 8];
        float s = t - passage(distance);
        if (s <= 0 || s >= DUREE_CHAINES) {
            return;
        }
        float leve = lisse(s / .5F) * (1 - lisse((s - DUREE_CHAINES + .6F) / .6F));
        float travers = angle + Mth.HALF_PI + .5F * (alea[i + 16] - .5F);
        float portee = 1 + .4F * alea[i + 24];
        int n = 15;
        for (int j = 0; j < n; j++) {
            float x = 2F * (j + .5F) / n - 1;
            float z = (1.35F + .5F * alea[i + 32]) * (1 - x * x) * leve - .1F;
            if (z < -.05F) {
                continue;
            }
            p.set(distance * cos(angle) + portee * x * cos(travers), distance * sin(angle) + portee * x * sin(travers), z + .02F * sin(9 * t + j));
            u.set(portee * cos(travers), portee * sin(travers), -2 * x * 1.6F * leve).normalize();
            v.set(-sin(travers), cos(travers), 0);
            if (j % 2 == 0) {
                v.cross(u);
            }
            maillon(.19F, .1F, leve * recul(p, 1.2F, 2.4F));
        }
    }

    /** Maillon ovale centré en {@link #p}, d'axe {@link #u}, dans le plan ({@link #u}, {@link #v}). */
    private void maillon(float demiLong, float demiLarge, float alpha) {
        if (alpha <= 0) {
            return;
        }
        float e = .36F * demiLarge;
        int clair = argb(VIOLET_PALE, alpha);
        int moyen = argb(VIOLET, .95F * alpha);
        int creux = argb(VIOLET_SOMBRE, .9F * alpha);
        for (int cote = -1; cote <= 1; cote += 2) {
            sommet(-.8F * demiLong, cote * demiLarge, clair);
            sommet(.8F * demiLong, cote * demiLarge, clair);
            sommet(.7F * demiLong, cote * (demiLarge - e), creux);
            sommet(-.7F * demiLong, cote * (demiLarge - e), creux);
            sommet(cote * demiLong, -.45F * demiLarge, moyen);
            sommet(cote * demiLong, .45F * demiLarge, clair);
            sommet(cote * .7F * demiLong, demiLarge - e, creux);
            sommet(cote * .7F * demiLong, e - demiLarge, creux);
        }
    }

    private void sommet(float a, float b, int c) {
        d.point(p.x + a * u.x + b * v.x, p.y + a * u.y + b * v.y, p.z + a * u.z + b * v.z, c);
    }

    /** Fil d'or souple entre la poitrine de chaque allié et la sienne, parcouru de pulsations. */
    private void filaments(float t, boolean fond) {
        if (cibles.isEmpty() || t <= ONDE || t >= CHOC || premierePersonne) {
            return;
        }
        d.debut("halo");
        for (Cible c : cibles) {
            float s = t - passage(c.place.length());
            if (!c.allie || s <= 0) {
                continue;
            }
            float trace = lisse(s / .5F);
            float force = 1 - lisse((t - FUSION) / .7F);
            q.set(c.place).add(0, 0, .65F * c.hauteur);
            float fleche = .12F * q.distance(poitrine);
            for (int i = 0; i < ligne.length; i++) {
                float k = trace * i / (ligne.length - 1);
                float ventre = 4 * k * (1 - k);
                ligne[i].set(poitrine).lerp(q, k).add(0, 0, ventre * (-fleche + .08F * sin(2.2F * t + 5 * k)));
            }
            d.ruban(ligne, k -> fond ? .1F : .06F + .05F * pulsation(t, k),
                k -> fond ? Dessin.ombre(0, .6F * force) : argb(melange(pulsation(t, k), OR, BLANC_CHAUD), force));
        }
        d.fin();
    }

    private static float pulsation(float t, float k) {
        return puis(.5F + .5F * sin(9 * k + 5 * t), 6);
    }

    // ------------------------------------------------------------------ 4. raffinement du Dao

    /** Filets d'or qui précèdent le souverain dans le corps du joueur. */
    private void filetsFusion(float t) {
        float k = borne((t - FUSION) / (CHOC - FUSION));
        if (k <= 0 || k >= 1) {
            return;
        }
        d.debut("halo");
        for (int i = 0; i < NB_FILETS; i++) {
            float a = Mth.TWO_PI * i / NB_FILETS + .4F * alea[i];
            surPlan(3.2F * cos(a), 5 + 3.6F * sin(a), 0, q);
            for (int j = 0; j < ligne.length; j++) {
                float s = borne(1.5F * k - .5F + .5F * j / (ligne.length - 1));
                ligne[j].set(q).lerp(poitrine, lisse(s)).add(.8F * sin(Mth.PI * s) * cos(a + 1.5F), 0, .8F * sin(Mth.PI * s) * sin(a + 1.5F));
            }
            d.ruban(ligne, s -> .02F + .06F * s, s -> argb(OR_CLAIR, .8F * s * sin(Mth.PI * k)));
        }
        d.fin();
    }

    /** Bref éclat d'or autour du corps au moment du choc. */
    private void eclatChoc(float t) {
        float force = lin(t, CHOC - .25F, 0, CHOC, 1, CHOC + .7F, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        d.debut("lueur");
        d.lueur(0, .4F, 1.1F, 3.2F, argb(OR, .9F * force));
        d.lueur(0, .3F, 1.1F, 1.7F, argb(BLANC_CHAUD, .8F * force));
        d.fin();
    }

    /** Éclats d'encre et d'or chassés par le choc, qui retombent lourdement. */
    private void braises(float t) {
        if (t <= CHOC || t >= CHOC + 2) {
            return;
        }
        for (int i = 0; i < NB_BRAISES; i++) {
            Grain g = braises[i];
            float s = t - CHOC - g.debut;
            float k = s / g.duree;
            if (k <= 0 || k >= 1) {
                continue;
            }
            float f = 1 - puis(1 - k, 2);
            p.set(g.place.x * f, g.place.y * f, Math.max(.05F, 1 + g.place.z * s - 4.5F * s * s));
            d.pixel(p.x, p.y, p.z, g.taille, 1, argb(i % 3 == 0 ? NOIR : i % 3 == 1 ? OR : OR_CLAIR, (1 - k) * recul(p, 1.6F, 3)));
        }
    }

    /** Immense taiji d'encre et d'or cerclé de trigrammes, qui s'ouvre au choc puis se referme sous ses pieds. */
    private void symbole(float t) {
        if (t <= OUVERTURE || t >= DISPARITION) {
            return;
        }
        float ouvre = 1 - puis(1 - borne((t - OUVERTURE) / .55F), 3);
        float ferme = puis(borne((t - CONTRACTION) / (DISPARITION - CONTRACTION)), 1.7F);
        float r = RAYON_SYMBOLE * ouvre * (1 - ferme) + .01F;
        float angle = .35F * (t - CHOC) + 2.4F * ferme;
        float force = lisse((t - OUVERTURE) / .2F) * (1 - lisse((ferme - .8F) / .2F));
        float coeur = .6F * r;
        Dessin.translucide();
        d.debutCouleur();
        couronne(0, argb(NOIR, .88F * force), .97F * r, argb(NOIR, .88F * force), 3 * SOL, COTES_ONDE);
        couronne(.97F * r, argb(NOIR, .88F * force), 1.12F * r, argb(NOIR, 0), 3 * SOL, COTES_ONDE);
        moitieDoree(coeur, angle, force);
        disquePlat(-.5F * coeur * sin(angle), .5F * coeur * cos(angle), .15F * coeur, argb(NOIR, force));
        disquePlat(.5F * coeur * sin(angle), -.5F * coeur * cos(angle), .15F * coeur, argb(OR, force));
        d.fin();
        Dessin.additif();
        d.debut("halo");
        traitSol(coeur, .028F * r, 4.5F * SOL, argb(OR_CLAIR, force), COTES_ONDE);
        traitSol(1.02F * r, .035F * r, 4.5F * SOL, argb(OR, force), COTES_ONDE);
        d.fin();
        d.debut("runes_trigrammes");
        p.set(0, 0, 4 * SOL);
        d.plaque(p, u.set(r * cos(-angle), r * sin(-angle), 0), v.set(-r * sin(-angle), r * cos(-angle), 0), 0, 0, 1, 1, argb(0xFFFFFF, force));
        d.fin();
    }

    /** Moitié yang du taiji, en bandes : du S central au bord du cercle. */
    private void moitieDoree(float r, float angle, float force) {
        for (int i = 0; i < BANDES_TAIJI; i++) {
            float a = Mth.PI * i / BANDES_TAIJI;
            float b = Mth.PI * (i + 1) / BANDES_TAIJI;
            pointTaiji(sTaiji(a), cos(a), r, angle, argb(OR_MAT, force));
            pointTaiji(sin(a), cos(a), r, angle, argb(OR, force));
            pointTaiji(sin(b), cos(b), r, angle, argb(OR, force));
            pointTaiji(sTaiji(b), cos(b), r, angle, argb(OR_MAT, force));
        }
    }

    /** Abscisse du S central à la hauteur cos(a), pour un cercle de rayon 1. */
    private static float sTaiji(float a) {
        float y = cos(a);
        float c = y > 0 ? y - .5F : y + .5F;
        return (y > 0 ? -1 : 1) * Mth.sqrt(Math.max(0, .25F - c * c));
    }

    private void pointTaiji(float x, float y, float r, float angle, int c) {
        d.point(r * (x * cos(angle) - y * sin(angle)), r * (x * sin(angle) + y * cos(angle)), 3.5F * SOL, c);
    }

    private void disquePlat(float x, float y, float r, int c) {
        int n = 10;
        for (int i = 0; i < n; i++) {
            float a = Mth.TWO_PI * i / n;
            float m = Mth.TWO_PI * (i + .5F) / n;
            float b = Mth.TWO_PI * (i + 1) / n;
            d.point(x, y, 4 * SOL, c);
            d.point(x + r * cos(a), y + r * sin(a), 4 * SOL, c);
            d.point(x + r * cos(m), y + r * sin(m), 4 * SOL, c);
            d.point(x + r * cos(b), y + r * sin(b), 4 * SOL, c);
        }
    }
}
