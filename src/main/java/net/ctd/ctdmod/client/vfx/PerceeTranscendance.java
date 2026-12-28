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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.vfx.Corps.Membre;
import net.ctd.ctdmod.tribulation.Transition;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector3f;

/**
 * Transition vers le royaume 10 : Tribulation Transcendence. Un orage noir, lourd et bas, écrase le joueur ; un sceau
 * céleste s'y trace, un juge s'y devine, puis une colonne de foudre dorée le frappe. Il plie, se relève et la fait
 * sienne : ses yeux s'ouvrent, dorés, et le ciel s'ouvre à son tour.
 */
final class PerceeTranscendance extends Percee {

    private static final int BLANC = 0xFFF6DC;
    private static final int OR = 0xFFB020;
    private static final int OR_CLAIR = 0xFFD978;
    private static final int OR_SOMBRE = 0x7A4300;
    private static final int VIOLET = 0x9A4BFF;
    private static final int VIOLET_PALE = 0xD8B8FF;
    private static final int VIOLET_SOMBRE = 0x2A0F55;
    /** Lueur blafarde derrière le juge, presque sans couleur. */
    private static final int CONTRE_JOUR = 0xB9B4C8;
    private static final int NUEE = 0x4B2C86;
    private static final int NOIR = 0x07040E;
    private static final int HORIZON = 0x1C1030;

    private static final float DUREE = Transition.duree(10);
    /** Fin de la mise en scène, avant l'aura résiduelle. */
    private static final float FIN = DUREE - AURA;
    private static final float NUIT = .2F;
    private static final float SCEAU = 2.3F;
    private static final float[] INSTANTS_VIOLETS = {2.7F, 3.2F, 3.65F, 4.2F, 4.7F, 5.45F};
    private static final float[][] LIEUX_VIOLETS = {{-3.6F, 1.6F}, {3.9F, 2.2F}, {-2.3F, 4.6F}, {4.3F, -.6F}, {-4.6F, -.4F}, {2.2F, 4.4F}};
    private static final float JUGE = 4.7F;
    private static final float FIN_JUGE = 5.6F;
    /** L'orage se tait, un point d'or grandit dans le sceau. */
    private static final float SILENCE = 5.9F;
    private static final float FOUDRE = 6.8F;
    private static final float FIN_FOUDRE = 7.6F;
    private static final float RELEVE = 7.75F;
    private static final float DEBOUT = 8.8F;
    private static final float YEUX = 9.4F;
    private static final float YEUX_OUVERTS = 10.2F;
    private static final float BATTEMENT = 10.45F;
    private static final float DERNIER = 11.05F;
    private static final float ECLAIRCIE = 11.3F;
    private static final float FIN_ECLAIRCIE = FIN + .3F;

    private static final float SOL = .025F;
    private static final float POITRINE = 1.15F;
    private static final float HAUTEUR_YEUX = 1.62F;
    private static final Vector3f CENTRE_SCEAU = new Vector3f(0, 10, 15);
    private static final float RAYON_SCEAU = 9;
    private static final float PENTE_SCEAU = .8F;
    /** Cercles entre le joueur et le sceau : texture, position sur l'axe (0 : joueur), rayon, vitesse. */
    private static final String[] RUNES = {"runes_trigrammes", "runes_branches", "runes_mille"};
    private static final float[][] CERCLES = {{.7F, 4.6F, .2F}, {.5F, 3.2F, -.3F}, {.31F, 2, .42F}};

    private static final float RAYON_CIEL = 88;
    private static final int SECTEURS = 18;
    private static final float[] COURONNES = {0, 6, 13, 22, 36, 58, 88};
    /** Voiles de nuages : hauteur, échelle de la texture, dérive en x et en y, ombre, lumière. */
    private static final float[][] NAPPES = {{5, .019F, .006F, .003F, .5F, .5F}, {-2.2F, .031F, .014F, -.007F, .55F, .16F}};
    /** Rangs de bourgeons, du plus lointain au plus proche : distance, nombre, taille. */
    private static final float[][] RANGS = {{66, 26, 15}, {54, 24, 15}, {42, 22, 13}, {31, 20, 11}, {22, 16, 9}, {14, 12, 7.5F}, {6, 6, 6.5F}};
    /** Rang devant lequel passe le juge. */
    private static final int RANG_JUGE = 6;
    private static final int NB_ECLAIRS_NUEE = 13;

    /** Images du juge, tirées de PierresEsprit/scripts/transcendance_juge.py. */
    private static final ResourceLocation JUGE_CORPS = image("juge");
    private static final ResourceLocation PENDELOQUE = image("pendeloque");
    private static final Vector3f LIEU_JUGE = new Vector3f(0, 34, 25.5F);
    /** Blocs par unité du modèle, puis cadre de ses images dans ces unités. */
    private static final float ECHELLE_JUGE = 1.7F;
    private static final float DEMI_JUGE = 13;
    private static final float BAS_JUGE = -9;
    private static final float HAUT_JUGE = 12.5F;
    /** Part de l'image, depuis le haut, où l'ombre commence à s'effacer. */
    private static final float DEBUT_FONDU_JUGE = .45F;
    private static final int BANDES_JUGE = 24;
    /** Hauteur des deux rangs de pendeloques, au bord avant et au bord arrière de la couronne. */
    private static final float DEVANT = 11.15F;
    private static final float DERRIERE = 10;
    private static final float DEMI_COURONNE = 4.5F;
    private static final int NB_PENDELOQUES = 12;
    private static final int SEGMENTS_PENDELOQUE = 5;
    private static final float LONGUEUR_PENDELOQUE = 4.9F;
    private static final float DEMI_PERLE = .25F;

    private static final int NB_SEGMENTS = 26;
    private static final int NB_GERBES = 13;
    private static final int NB_ETINCELLES = 90;
    private static final int NB_ALEAS = 257;
    private static final float DUREE_FORME = .08F;

    private static final Membre[] MEMBRES = {Membre.BRAS_DROIT, Membre.BRAS_GAUCHE, Membre.JAMBE_DROITE, Membre.JAMBE_GAUCHE};

    private static final Map<Integer, Son> SONS = Map.ofEntries(
        son(NUIT, SoundEvents.LIGHTNING_BOLT_THUNDER, .7F, .5F),
        son(1.3F, SoundEvents.TRIDENT_THUNDER.value(), .5F, .6F),
        son(SCEAU, SoundEvents.BEACON_ACTIVATE, .9F, .5F),
        son(INSTANTS_VIOLETS[0], SoundEvents.LIGHTNING_BOLT_IMPACT, .7F, 1.2F),
        son(INSTANTS_VIOLETS[2], SoundEvents.LIGHTNING_BOLT_IMPACT, .6F, .85F),
        son(JUGE, SoundEvents.BELL_RESONATE, 1, .5F),
        son(INSTANTS_VIOLETS[5], SoundEvents.LIGHTNING_BOLT_IMPACT, .7F, 1.05F),
        son(SILENCE + .1F, SoundEvents.CONDUIT_ACTIVATE, .7F, .6F),
        son(FOUDRE, SoundEvents.LIGHTNING_BOLT_IMPACT, 1, .6F),
        son(FOUDRE + .05F, SoundEvents.LIGHTNING_BOLT_THUNDER, 1, .8F),
        son(YEUX, SoundEvents.AMETHYST_BLOCK_RESONATE, .9F, .6F),
        son(DERNIER, SoundEvents.LIGHTNING_BOLT_IMPACT, .9F, .75F),
        son(ECLAIRCIE + .1F, SoundEvents.BEACON_DEACTIVATE, .6F, 1.3F));

    /**
     * Un éclair ramifié et sa vie.
     *
     * @param vie     couples (secondes depuis {@code debut}, intensité)
     * @param montee  temps mis pour parcourir tout son trajet
     */
    private record Eclair(List<Foudre.Trace> traces, float debut, float montee, float coeur, float halo, int rgb, float... vie) {
        float force(float t) {
            float x = t - debut;
            return x <= 0 || x >= vie[vie.length - 2] ? 0 : lin(x, vie);
        }
    }

    /** Lueur dans la nuée, qui éclaire les nuages voisins. */
    private record Lueur(float x, float y, float rayon, Eclair source, int rgb, float force) {
    }

    /** Éclat projeté depuis {@code origine}. */
    private record Etincelle(Vector3f vitesse, float duree, float taille, int rgb) {
    }

    private final List<Eclair> eclairsNuee = new ArrayList<>();
    private final List<Eclair> eclairsViolets = new ArrayList<>();
    private final Eclair dernier;
    private final Vector3f lieuDernier = new Vector3f(.75F, 2.5F, 0);
    private final List<Lueur> lueurs = new ArrayList<>();
    /** Bourgeons de la nuée, par rang : x, y, z, taille. */
    private final float[][][] bourgeons = new float[RANGS.length][][];
    private final Vector3f[] gerbes = new Vector3f[NB_GERBES];
    private final Etincelle[] etincelles = new Etincelle[NB_ETINCELLES];
    private final Vector3f[] aleas = new Vector3f[NB_ALEAS];

    /** Intensité de chaque lueur à l'image en cours. */
    private final float[] forceLueurs;
    private final Vector3f avant = new Vector3f();
    private final Vector3f[] colonne = vecteurs(NB_SEGMENTS + 1);
    private final Vector3f[] arc = vecteurs(8);
    private final Vector3f[] court = vecteurs(5);
    private final Vector3f p = new Vector3f();
    private final Vector3f q = new Vector3f();
    private final Vector3f u = new Vector3f();
    private final Vector3f v = new Vector3f();
    private final Vector3f paume = new Vector3f();

    PerceeTranscendance(Player joueur, long graine) {
        super(joueur, graine);
        if (joueur != null) {
            // chargement anticipé : ces images bloqueraient celle où le juge apparaît
            for (ResourceLocation image : new ResourceLocation[] {JUGE_CORPS, PENDELOQUE}) {
                Minecraft.getInstance().getTextureManager().preload(image, Util.backgroundExecutor());
            }
        }
        for (int i = 0; i < NB_ALEAS; i++) {
            aleas[i] = new Vector3f(entre(-1, 1), entre(-1, 1), entre(-1, 1));
        }
        for (int g = 0; g < RANGS.length; g++) {
            int n = (int) RANGS[g][1];
            bourgeons[g] = new float[n][];
            for (int i = 0; i < n; i++) {
                float a = Mth.TWO_PI * (i + .5F * (g % 2) + entre(-.3F, .3F)) / n;
                float r = RANGS[g][0] + entre(-.12F, .12F) * RANGS[g][0];
                bourgeons[g][i] = new float[] {r * cos(a), r * sin(a), hauteurNuee(r) + entre(-1.5F, 1.8F), RANGS[g][2] * entre(.75F, 1.25F)};
            }
        }
        for (int i = 0; i < NB_ECLAIRS_NUEE; i++) {
            preparerEclairNuee(i);
        }
        for (int i = 0; i < INSTANTS_VIOLETS.length; i++) {
            float[] lieu = LIEUX_VIOLETS[i];
            Vector3f ciel = new Vector3f(lieu[0] * 1.7F + entre(-1.5F, 1.5F), lieu[1] + entre(1, 4), 14.5F);
            Eclair e = eclair(ciel, new Vector3f(lieu[0], lieu[1], 0), INSTANTS_VIOLETS[i], .07F, .05F, .55F, VIOLET,
                0, .6F, .06F, 1, .14F, .75F, .2F, .9F, .55F, 0);
            eclairsViolets.add(e);
            lueurs.add(new Lueur(ciel.x, ciel.y, 13, e, VIOLET, .8F));
        }
        dernier = eclair(new Vector3f(3, 7, 14.5F), lieuDernier, DERNIER, .07F, .13F, 1.1F, OR, 0, .7F, .07F, 1, .25F, .85F, .4F, .95F, .85F, 0);
        lueurs.add(new Lueur(3, 7, 22, dernier, OR, 1.1F));
        forceLueurs = new float[lueurs.size()];
        for (int i = 0; i < NB_GERBES; i++) {
            float a = Mth.TWO_PI * (i + entre(.1F, .9F)) / NB_GERBES;
            float z = entre(-.1F, .95F);
            float r = Mth.sqrt(1 - z * z);
            gerbes[i] = new Vector3f(r * cos(a), r * sin(a), z).mul(entre(1.8F, 3.4F));
        }
        for (int i = 0; i < NB_ETINCELLES; i++) {
            float a = entre(0, Mth.TWO_PI);
            float r = entre(1.5F, 6.5F);
            etincelles[i] = new Etincelle(new Vector3f(r * cos(a), r * sin(a), entre(1.5F, 6.5F)), entre(.6F, 1.5F), entre(.035F, .085F),
                i % 5 == 0 ? BLANC : i % 5 < 3 ? OR : VIOLET);
        }
    }

    /** Un éclair doré qui court à l'horizontale dans la nuée, avec la lueur qu'il y laisse. */
    private void preparerEclairNuee(int i) {
        // les derniers grondent encore pendant que le joueur se relève
        float debut = i < 9 ? .75F + .56F * i + entre(-.1F, .1F) : 7.9F + .8F * (i - 9);
        float a = entre(-.35F, Mth.PI + .35F);
        float r = entre(9, 24);
        float cap = entre(0, Mth.TWO_PI);
        float portee = entre(6, 11);
        Vector3f milieu = new Vector3f(r * cos(a), r * sin(a), 15.2F - .0011F * r * r);
        Vector3f elan = new Vector3f(portee * cos(cap), .6F * portee * sin(cap), entre(-1, 1));
        Eclair e = eclair(new Vector3f(milieu).sub(elan), new Vector3f(milieu).add(elan), debut, .22F, .06F, .8F, OR,
            0, .5F, .12F, 1, .3F, .6F, .4F, .85F, .85F, 0);
        eclairsNuee.add(e);
        lueurs.add(new Lueur(milieu.x, milieu.y, 15, e, OR, 1));
    }

    /** Éclair tracé par {@link Foudre}, allégé : une fraction de ses points suffit pour ses branches. */
    private Eclair eclair(Vector3f a, Vector3f b, float debut, float montee, float coeur, float halo, int rgb, float... vie) {
        List<Foudre.Trace> traces = new ArrayList<>();
        for (Foudre.Trace r : new Foudre(hasard, a, b, coeur, halo, 5, .11F, 5).traces) {
            boolean tronc = traces.isEmpty();
            if (!tronc && r.k0() < .22F) {
                continue;
            }
            traces.add(new Foudre.Trace(alleger(r.pts(), tronc ? 1 : 4), alleger(r.pts(), tronc ? 2 : 8), r.s0(), r.s1(), r.k0(), r.k1()));
        }
        return new Eclair(traces, debut, montee, coeur, halo, rgb, vie);
    }

    private static Vector3f[] alleger(Vector3f[] points, int pas) {
        Vector3f[] sortie = new Vector3f[(points.length - 1) / pas + 1];
        for (int i = 0; i < sortie.length; i++) {
            sortie[i] = points[i * pas];
        }
        return sortie;
    }

    private static ResourceLocation image(String nom) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/vfx/transition/transcendance_" + nom + ".png");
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

    // ------------------------------------------------------------------ mise en scène

    @Override
    float duree() {
        return DUREE;
    }

    @Override
    Map<Integer, Son> sons() {
        return SONS;
    }

    /** La caméra lève les yeux vers la nuée, encaisse la foudre, s'approche des yeux, puis recule pour l'éclaircie. */
    @Override
    Cadre cadre(float t) {
        float lacet = doux(t, 0, 0, 2.3F, -14, 5.6F, 10, FOUDRE, 22, FOUDRE + .7F, 38, RELEVE + .2F, 38, YEUX, 9, YEUX_OUVERTS + .3F, 5, DERNIER, -12, FIN, 0);
        float tangage = doux(t, 0, 8, 1.6F, -15, 2.5F, -26, FOUDRE - .1F, -26, FOUDRE + .4F, -17, RELEVE, -4, DEBOUT, 1, YEUX, 0,
            YEUX_OUVERTS + .3F, 0, DERNIER, -8, ECLAIRCIE + .6F, -19, ECLAIRCIE + .9F, -17, FIN, 6);
        float distance = doux(t, 0, 4, 1.6F, 5.4F, 2.5F, 6.2F, SILENCE, 6, FOUDRE - .1F, 5.4F, FOUDRE + .4F, 6.4F, RELEVE, 4.8F, DEBOUT, 3.9F,
            YEUX, 1.45F, YEUX_OUVERTS + .3F, 1.35F, DERNIER, 4.8F, ECLAIRCIE + .5F, 5.4F, FIN, 3.8F);
        float hauteur = doux(t, 0, 1.1F, 1.6F, 2.2F, 2.5F, 3.15F, FOUDRE - .1F, 2.9F, FOUDRE + .4F, 2.4F, RELEVE, 1.25F, DEBOUT, 1.2F,
            YEUX, HAUTEUR_YEUX, YEUX_OUVERTS + .3F, HAUTEUR_YEUX, DERNIER, 1.55F, ECLAIRCIE + .6F, 2.2F, ECLAIRCIE + .9F, 2.1F, FIN, 1.15F);
        return new Cadre(lacet, tangage, distance, hauteur);
    }

    /** Fléchissement sous la foudre, de 0 à 1. */
    private static float pli(float t) {
        return doux(t, FOUDRE - .02F, 0, FOUDRE + .16F, 1, FIN_FOUDRE, .92F, RELEVE, .9F, DEBOUT, 0);
    }

    /** Angle des jambes en fente. */
    private static float fente(float t) {
        return .92F * pli(t);
    }

    /** Le bassin descend quand les jambes s'écartent en fente. */
    @Override
    float elevation(float t) {
        return -12 / 16F * .9375F * (1 - cos(fente(t)));
    }

    /** Tête levée vers le ciel, corps courbé un genou fléchi, bras ouverts en se relevant, enfin la foudre au creux d'une main. */
    @Override
    void poser(PlayerModel<?> m, float t) {
        float ciel = doux(t, .5F, 0, 1.6F, 1, FOUDRE - .02F, 1, FOUDRE + .1F, 0);
        float pli = pli(t);
        float ouvert = doux(t, RELEVE, 0, DEBOUT, 1, YEUX_OUVERTS, .75F, DERNIER + .5F, 0);
        float port = doux(t, ECLAIRCIE - .1F, 0, ECLAIRCIE + .9F, 1, DUREE - .7F, 1, DUREE, 0);
        float force = Math.min(1, ciel + pli + ouvert + port);
        float penche = .62F * pli;
        float baisse = 12 * (1 - cos(penche));
        m.body.xRot = penche;
        m.body.y += baisse;
        m.head.y += baisse;
        m.head.xRot = Mth.lerp(force, m.head.xRot, -.5F * ciel + .5F * pli - .3F * ouvert * lin(t, DEBOUT, 1, YEUX, 0) - .08F * port);
        m.head.yRot *= 1 - force;
        for (int cote = -1; cote <= 1; cote += 2) {
            var bras = cote < 0 ? m.rightArm : m.leftArm;
            float leve = cote < 0 ? port : 0;
            bras.y += baisse;
            bras.xRot = Mth.lerp(force, bras.xRot, .12F * ciel - .55F * pli - .15F * ouvert - 1.12F * leve);
            bras.yRot = Mth.lerp(force, bras.yRot, .25F * leve);
            bras.zRot = Mth.lerp(force, bras.zRot, -cote * (.22F * ciel + .25F * pli + 1.05F * ouvert * (1 - .5F * pli) + .12F * port));
            var jambe = cote < 0 ? m.rightLeg : m.leftLeg;
            jambe.z += 12 * sin(penche);
            jambe.xRot = Mth.lerp(force, jambe.xRot, cote * fente(t));
            jambe.zRot = Mth.lerp(force, jambe.zRot, -cote * .08F * (1 - pli));
        }
    }

    /** Présence de l'orage à l'horizon, de 0 à 1. */
    private static float orage(float t) {
        return doux(t, NUIT, 0, NUIT + .5F, 1, ECLAIRCIE + .5F, 1, FIN_ECLAIRCIE, 0);
    }

    @Override
    int brume(float t) {
        return argb(HORIZON, .97F * Math.min(orage(t), doux(t, ECLAIRCIE + .15F, 1, FIN - .1F, 0)));
    }

    @Override
    int voile(float t) {
        return argb(OR_CLAIR, lin(t, FOUDRE - .02F, 0, FOUDRE + .06F, .3F, FOUDRE + .5F, 0, DERNIER, 0, DERNIER + .08F, .07F, DERNIER + .45F, 0));
    }

    @Override
    float secousse(float t) {
        float s = lin(t, FOUDRE - .02F, 0, FOUDRE + .05F, .5F, FIN_FOUDRE, .3F, FIN_FOUDRE + .5F, 0, DERNIER, 0, DERNIER + .06F, .25F, DERNIER + .5F, 0);
        for (Eclair e : eclairsViolets) {
            s += .12F * e.force(t);
        }
        return s;
    }

    // ------------------------------------------------------------------ rendu

    @Override
    float paupieres(float t) {
        return fermeture(t);
    }

    @Override
    void dessiner(float t) {
        if (joueur != null && !premierePersonne) {
            corps.paupieres(d, (AbstractClientPlayer) joueur, fermeture(t));
        }
        avant.set(d.ecranY).cross(d.ecranX).normalize();
        for (int i = 0; i < forceLueurs.length; i++) {
            forceLueurs[i] = lueurs.get(i).force * lueurs.get(i).source.force(t);
        }

        assombrir(t);
        voute(t);
        nappe(t, 0);
        lueursNuee(t);
        for (int g = 0; g < RANGS.length; g++) {
            if (g == RANG_JUGE) {
                nappe(t, 1);
                juge(t);
            }
            bourgeons(t, g);
            if (g == RANGS.length - 3) {
                eclairs(eclairsNuee, t);
            }
        }
        sceau(t);
        eclairer(t);

        Dessin.absorbant();
        d.debut("lueur");
        brulures(t);
        auraOmbre(t);
        d.fin();

        Dessin.additif();
        d.debut("lueur");
        halosSol(t);
        aura(t);
        prelude(t);
        explosion(t);
        d.fin();
        onde(t);
        eclairs(eclairsViolets, t);
        eclairs(List.of(dernier), t);
        d.debut("halo");
        fissures(t);
        foudreGeante(t);
        gerbes(t);
        if (!premierePersonne) {
            arcsAura(t);
            arcsMembres(t);
            mains(t);
        }
        d.fin();
        if (!premierePersonne) {
            yeux(t);
        }
        Dessin.translucide();
        d.debutCouleur();
        etincelles(t);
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

    /**
     * Ligne brisée entre les points déjà placés : chacun, sauf les bouts, s'écarte au hasard. La forme change toutes les
     * {@link #DUREE_FORME} secondes, avec un court fondu entre deux formes.
     */
    private void briser(Vector3f[] ligne, float amplitude, int graine, float t) {
        float x = t / DUREE_FORME + graine * .37F;
        int forme = (int) Math.floor(x);
        float fondu = lisse((x - forme - .5F) * 2);
        for (int i = 1; i < ligne.length - 1; i++) {
            Vector3f a = aleas[Math.floorMod(graine * 31 + i * 7 + forme * 53, NB_ALEAS)];
            Vector3f b = aleas[Math.floorMod(graine * 31 + i * 7 + (forme + 1) * 53, NB_ALEAS)];
            ligne[i].add(amplitude * Mth.lerp(fondu, a.x, b.x), amplitude * Mth.lerp(fondu, a.y, b.y), amplitude * Mth.lerp(fondu, a.z, b.z));
        }
    }

    /** Arc électrique : gaine colorée et cœur presque blanc, effilé aux deux bouts. */
    private void arc(Vector3f[] ligne, float largeur, int rgb, float force) {
        d.ruban(ligne, x -> largeur * 4 * (.3F + .7F * sin(Math.PI * x)), x -> argb(rgb, .6F * force));
        d.ruban(ligne, x -> largeur * (.3F + .7F * sin(Math.PI * x)), x -> argb(rgb == VIOLET ? VIOLET_PALE : BLANC, force));
    }

    // ------------------------------------------------------------------ ciel d'orage

    /** Baisse la lumière du monde autour de la caméra, sans toucher au ciel dessiné ensuite. */
    private void assombrir(float t) {
        float force = doux(t, NUIT, 0, NUIT + .5F, .5F, YEUX_OUVERTS, .42F, ECLAIRCIE, .42F, FIN - .2F, 0) * lisse((60 - d.camera.length()) / 25) * jour();
        if (force <= 0) {
            return;
        }
        Dessin.absorbant();
        RenderSystem.disableDepthTest();
        d.debutCouleur();
        int c = Dessin.ombre(0x2A2040, force);
        for (int i = 0; i < 4; i++) {
            float x = i == 0 || i == 3 ? -4 : 4;
            float y = i < 2 ? -3 : 3;
            d.point(p.set(d.camera).fma(1.2F, avant).fma(x, d.ecranX).fma(y, d.ecranY), c);
        }
        d.fin();
        RenderSystem.enableDepthTest();
    }

    /** Clarté du monde, de 0 (nuit) à 1 (plein jour) : la nuit, le joueur doit rester lisible. */
    private float jour() {
        return joueur != null && joueur.level() instanceof ClientLevel monde ? lisse(1.25F * monde.getSkyDarken(1) - .25F) : 1;
    }

    /** Rayon jusqu'où le ciel est dégagé : l'orage déferle de l'horizon vers le centre, puis s'ouvre depuis le centre. */
    private static float trouee(float t) {
        return t < ECLAIRCIE ? doux(t, NUIT, 95, 1.5F, -16) : -16 + 111 * puis((t - ECLAIRCIE) / (FIN_ECLAIRCIE - ECLAIRCIE), .85F);
    }

    private static float couverture(float t, float rayon) {
        return lisse((rayon - trouee(t)) / 16);
    }

    /** Vrai si cette direction peut se trouver à l'écran. */
    private boolean visible(float x, float y, float z, float marge) {
        p.set(x, y, z).sub(d.camera);
        return p.dot(avant) > -marge;
    }

    /** Fond du ciel, presque noir : il cache le bleu du jour. */
    private void voute(float t) {
        float tombe = t < ECLAIRCIE ? orage(t) : 1;
        if (tombe <= 0) {
            return;
        }
        Dessin.translucide();
        d.debutCouleur();
        for (int j = 0; j < 6; j++) {
            for (int i = 0; i < SECTEURS; i++) {
                float a = Mth.TWO_PI * (i + .5F) / SECTEURS;
                float e = elevationVoute(j + .5F);
                if (!visible(RAYON_CIEL * cos(e) * cos(a), RAYON_CIEL * cos(e) * sin(a), RAYON_CIEL * sin(e), 0)) {
                    continue;
                }
                pointVoute(t, i, j, tombe);
                pointVoute(t, i + 1, j, tombe);
                pointVoute(t, i + 1, j + 1, tombe);
                pointVoute(t, i, j + 1, tombe);
            }
        }
        d.fin();
        Dessin.additif();
    }

    private static float elevationVoute(float j) {
        return Mth.lerp(puis(j / 6, 1.5F), -.04F, Mth.HALF_PI);
    }

    private void pointVoute(float t, int i, int j, float tombe) {
        float a = Mth.TWO_PI * i / SECTEURS;
        float e = elevationVoute(j);
        float rayon = 15 / Math.max(.17F, (float) Math.tan(Math.min(e, 1.55F)));
        float couvert = t < ECLAIRCIE ? tombe : couverture(t, rayon);
        // un reste de lueur à l'horizon détache les nuages du sol
        d.point(RAYON_CIEL * cos(e) * cos(a), RAYON_CIEL * cos(e) * sin(a), RAYON_CIEL * sin(e),
            argb(melange(e / .5F, HORIZON, NOIR), .985F * couvert * (j == 0 ? orage(t) : 1)));
    }

    /** Hauteur de la nuée à cette distance du joueur : elle descend vers l'horizon. */
    private static float hauteurNuee(float r) {
        return 16 - .0021F * r * r;
    }

    /** Voile de nuages effilochés, au-dessus (0) ou au-dessous (1) des bourgeons : il assombrit, puis reçoit la lumière. */
    private void nappe(float t, int k) {
        if (t <= NUIT || t >= FIN_ECLAIRCIE) {
            return;
        }
        for (int passe = 0; passe < 2; passe++) {
            if (passe == 0) {
                Dessin.absorbant();
            } else {
                Dessin.additif();
            }
            d.debut("energie");
            for (int j = 0; j < COURONNES.length - 1; j++) {
                for (int i = 0; i < SECTEURS; i++) {
                    float a = Mth.TWO_PI * (i + .5F) / SECTEURS;
                    float r = (COURONNES[j] + COURONNES[j + 1]) / 2;
                    if (!visible(r * cos(a), r * sin(a), hauteurNuee(r), 3)) {
                        continue;
                    }
                    pointNappe(t, k, i, j, passe);
                    pointNappe(t, k, i + 1, j, passe);
                    pointNappe(t, k, i + 1, j + 1, passe);
                    pointNappe(t, k, i, j + 1, passe);
                }
            }
            d.fin();
        }
        Dessin.additif();
    }

    private void pointNappe(float t, int k, int i, int j, int passe) {
        float[] n = NAPPES[k];
        float r = COURONNES[j];
        float a = Mth.TWO_PI * i / SECTEURS;
        float x = r * cos(a);
        float y = r * sin(a);
        float couvert = couverture(t, r) * (1 - lisse((r - 45) / 43));
        // décalage entre l'ombre et la lumière : il donne du relief
        float relief = .012F * passe;
        d.point(x, y, hauteurNuee(r) + n[0], n[1] * x + n[2] * t + relief, n[1] * y + n[3] * t + relief,
            passe == 0 ? Dessin.ombre(NOIR, n[4] * couvert) : lumiereNuee(x, y, n[5] * couvert, .5F));
    }

    /** Lumière reçue par la nuée en ce point : violet sourd de l'orage, et lueur de chaque éclair proche. */
    private int lumiereNuee(float x, float y, float fond, float reflet) {
        float r = 0;
        float v = 0;
        float b = 0;
        float eclaire = 0;
        for (int i = 0; i < forceLueurs.length; i++) {
            if (forceLueurs[i] <= 0) {
                continue;
            }
            Lueur l = lueurs.get(i);
            float ecart = ((x - l.x) * (x - l.x) + (y - l.y) * (y - l.y)) / (l.rayon * l.rayon);
            float f = fond > 0 ? .55F * reflet * forceLueurs[i] / (1 + 5 * ecart * ecart + 2 * ecart) * Math.min(1, 6 * fond) : 0;
            eclaire += f;
            r += f * (l.rgb >> 16 & 0xFF);
            v += f * (l.rgb >> 8 & 0xFF);
            b += f * (l.rgb & 0xFF);
        }
        // l'éclair l'emporte sur le violet de l'orage, sinon l'or vire au rose
        float sourd = fond / (1 + 4 * eclaire);
        r += sourd * (NUEE >> 16 & 0xFF);
        v += sourd * (NUEE >> 8 & 0xFF);
        b += sourd * (NUEE & 0xFF);
        return 0xFF000000 | Math.min(255, (int) r) << 16 | Math.min(255, (int) v) << 8 | Math.min(255, (int) b);
    }

    /** Lueurs dans l'épaisseur des nuages, entre deux couches. */
    private void lueursNuee(float t) {
        Dessin.additif();
        d.debut("lueur");
        for (int i = 0; i < forceLueurs.length; i++) {
            Lueur l = lueurs.get(i);
            if (forceLueurs[i] > 0) {
                float r2 = l.x * l.x + l.y * l.y;
                d.lueur(l.x, l.y, 17.5F - .0012F * r2, .8F * l.rayon, argb(l.rgb, .5F * forceLueurs[i]));
            }
        }
        d.fin();
    }

    /**
     * Un rang de bourgeons : une crête éclairée, puis un ventre sombre un peu plus bas qui la recouvre en partie et cache
     * les rangs derrière.
     */
    private void bourgeons(float t, int rang) {
        if (t <= NUIT || t >= FIN_ECLAIRCIE) {
            return;
        }
        for (int passe = 0; passe < 2; passe++) {
            if (passe == 0) {
                Dessin.additif();
            } else {
                Dessin.absorbant();
            }
            d.debut("lueur");
            for (float[] b : bourgeons[rang]) {
                if (!visible(b[0], b[1], b[2], 0)) {
                    continue;
                }
                float couvert = couverture(t, Mth.sqrt(b[0] * b[0] + b[1] * b[1]));
                float gonfle = b[3] * (1 + .05F * sin(.8F * t + b[0]));
                float x = b[0] + .35F * t;
                p.set(x, b[1], b[2]);
                if (passe == 0) {
                    p.fma(.3F * gonfle, d.ecranY).fma(-.1F * gonfle, d.ecranX);
                    d.lueur(p.x, p.y, p.z, 1.15F * gonfle, lumiereNuee(b[0], b[1], .8F * couvert, 1));
                } else {
                    p.fma(-.12F * gonfle, d.ecranY);
                    d.lueur(p.x, p.y, p.z, 1.3F * gonfle, Dessin.ombre(NOIR, .74F * couvert));
                }
            }
            d.fin();
        }
        Dessin.additif();
    }

    // ------------------------------------------------------------------ éclairs

    private void eclairs(List<Eclair> liste, float t) {
        Dessin.additif();
        d.debut("halo");
        for (Eclair e : liste) {
            float force = e.force(t);
            if (force <= 0) {
                continue;
            }
            float avance = 1.05F * (t - e.debut) / e.montee;
            for (Foudre.Trace r : e.traces) {
                d.ruban(r.lisse(), x -> e.halo * (.3F + .7F * Mth.lerp(x, r.k0(), r.k1())),
                    x -> argb(e.rgb, .55F * force * trace(r, x, avance)));
                d.ruban(r.pts(), x -> e.coeur * 2 * (.25F + .75F * Mth.lerp(x, r.k0(), r.k1())),
                    x -> argb(e.rgb == VIOLET ? VIOLET_PALE : BLANC, force * trace(r, x, avance)));
            }
        }
        d.fin();
    }

    /** Éclat d'un tronçon en ce point : nul au-delà du front de l'éclair. */
    private static float trace(Foudre.Trace r, float x, float avance) {
        return borne((avance - Mth.lerp(x, r.s0(), r.s1())) * 12) * (.35F + .65F * Mth.lerp(x, r.k0(), r.k1()));
    }

    /** Marques noires laissées par chaque impact. */
    private void brulures(float t) {
        for (int i = 0; i < INSTANTS_VIOLETS.length; i++) {
            brulure(LIEUX_VIOLETS[i][0], LIEUX_VIOLETS[i][1], .95F, t - INSTANTS_VIOLETS[i]);
        }
        brulure(lieuDernier.x, lieuDernier.y, 1.3F, t - DERNIER);
        brulure(0, 0, 3.2F, t - FOUDRE);
    }

    private void brulure(float x, float y, float rayon, float age) {
        float force = lin(age, 0, 0, .06F, 1, 1.2F, .8F, 3, 0);
        if (force > 0) {
            plat(x, y, SOL, rayon * 1.6F, Dessin.ombre(0x0A0606, force));
            plat(x, y, SOL, rayon, Dessin.ombre(0x0A0606, .9F * force));
        }
    }

    private void plat(float x, float y, float z, float rayon, int c) {
        d.plaque(p.set(x, y, z), u.set(rayon, 0, 0), v.set(0, rayon, 0), 0, 0, 1, 1, c);
    }

    private void halosSol(float t) {
        for (int i = 0; i < INSTANTS_VIOLETS.length; i++) {
            impact(LIEUX_VIOLETS[i][0], LIEUX_VIOLETS[i][1], 2, VIOLET, eclairsViolets.get(i).force(t));
        }
        impact(lieuDernier.x, lieuDernier.y, 3.8F, OR, dernier.force(t));
        d.lueur(lieuDernier.x, lieuDernier.y, 1.4F, 3.6F, argb(OR, .6F * dernier.force(t)));
    }

    private void impact(float x, float y, float rayon, int rgb, float force) {
        if (force > 0) {
            plat(x, y, .05F, rayon * (1.5F - .4F * force), argb(rgb, .75F * force));
            d.lueur(x, y, .35F, .5F * rayon, argb(rgb, .7F * force));
            d.lueur(x, y, .2F, .2F * rayon, argb(BLANC, .8F * force));
        }
    }

    /** Fissures incandescentes autour de chaque impact, qui refroidissent. */
    private void fissures(float t) {
        for (int i = 0; i < INSTANTS_VIOLETS.length; i++) {
            fissure(LIEUX_VIOLETS[i][0], LIEUX_VIOLETS[i][1], 1.1F, 5, i, VIOLET, t - INSTANTS_VIOLETS[i]);
        }
        fissure(lieuDernier.x, lieuDernier.y, 1.7F, 6, 7, OR, t - DERNIER);
        fissure(0, 0, 3.6F, 9, 8, OR, t - FOUDRE);
    }

    private void fissure(float x, float y, float rayon, int branches, int graine, int rgb, float age) {
        float force = lin(age, 0, 0, .05F, 1, .4F, .7F, 1.9F, 0);
        for (int i = 0; i < branches && force > 0; i++) {
            float a = Mth.TWO_PI * (i + .35F * aleas[graine * 9 + i].x) / branches;
            float r = rayon * (.75F + .25F * aleas[graine * 9 + i].y) * borne(age / .12F);
            for (int k = 0; k < court.length; k++) {
                float s = k / (court.length - 1F);
                Vector3f ecart = aleas[graine * 17 + i * 5 + k];
                court[k].set(x + r * s * cos(a) + .16F * r * s * ecart.x, y + r * s * sin(a) + .16F * r * s * ecart.y, SOL + .015F);
            }
            d.ruban(court, s -> .13F * (1 - .8F * s), s -> argb(rgb, .7F * force * (1 - s)));
            d.ruban(court, s -> .04F * (1 - .8F * s), s -> argb(rgb == VIOLET ? VIOLET_PALE : OR_CLAIR, .9F * force * (1 - s)));
        }
    }

    // ------------------------------------------------------------------ condamnation céleste

    private static float presenceSceau(float t) {
        return doux(t, SCEAU, 0, SCEAU + .5F, 1, FOUDRE + .1F, 1, FIN_FOUDRE + .2F, 0);
    }

    /** Grand sceau dans la nuée et cercles de runes alignés entre lui et le joueur, tracés trait par trait. */
    private void sceau(float t) {
        float force = presenceSceau(t);
        if (force <= 0) {
            return;
        }
        // il pâlit derrière le juge, puis s'embrase
        float eclat = doux(t, JUGE, .9F, JUGE + .25F, 0, FIN_JUGE - .4F, 0, FOUDRE - .1F, 1);
        Dessin.additif();
        d.debut("lueur");
        incliner(RAYON_SCEAU * 1.5F, 0, PENTE_SCEAU);
        d.plaque(CENTRE_SCEAU, u, v, 0, 0, 1, 1, argb(OR, .2F * force * eclat));
        d.fin();
        disque("runes_etoile", CENTRE_SCEAU, RAYON_SCEAU * .74F, .06F * t, PENTE_SCEAU, lin(t, SCEAU, 0, SCEAU + 1.1F, 1), force * eclat);
        disque("dao_texte", CENTRE_SCEAU, RAYON_SCEAU, -.04F * t, PENTE_SCEAU, lin(t, SCEAU + .35F, 0, SCEAU + 1.5F, 1), force * eclat);
        for (int k = 0; k < CERCLES.length; k++) {
            float[] c = CERCLES[k];
            float debut = SCEAU + 1.2F + .45F * k;
            Vector3f centre = new Vector3f(0, 0, POITRINE).lerp(CENTRE_SCEAU, c[0]);
            // chaque cercle s'élargit au passage de la foudre
            float passage = lisse((t - FOUDRE) / .35F);
            disque(RUNES[k], centre, c[1] * (1 + .35F * passage), c[2] * t, .12F, lin(t, debut, 0, debut + .9F, 1),
                force * (.85F - .85F * lisse((t - JUGE) / .3F) * (1 - lisse((t - FIN_JUGE) / .3F))));
        }
    }

    /** Axes d'un disque basculé de {@code pente} vers le joueur (0 : à plat). */
    private void incliner(float rayon, float tour, float pente) {
        u.set(cos(tour), sin(tour) * cos(pente), -sin(tour) * sin(pente)).mul(rayon);
        v.set(-sin(tour), cos(tour) * cos(pente), -cos(tour) * sin(pente)).mul(rayon);
    }

    private void disque(String texture, Vector3f centre, float rayon, float tour, float pente, float progres, float force) {
        if (progres <= 0) {
            return;
        }
        incliner(rayon, tour, pente);
        d.debut(texture);
        if (progres < 1) {
            d.disque(centre, u, v, 0, progres, OR_CLAIR, force);
        } else {
            d.plaque(centre, u, v, 0, 0, 1, 1, argb(OR_CLAIR, force));
        }
        d.fin();
    }

    /**
     * Juge céleste, coiffé de la couronne impériale, sa tablette à la main : une ombre pure, sans détail ni couleur, dressée
     * devant une lueur blafarde que chaque éclair ravive. Sa robe se fond peu à peu dans la nuée.
     */
    private void juge(float t) {
        float force = lin(t, JUGE, 0, JUGE + .2F, 1, FIN_JUGE - .4F, 1, FIN_JUGE, 0);
        if (force <= 0) {
            return;
        }
        float eclat = 0;
        for (Eclair e : eclairsViolets) {
            eclat += e.force(t);
        }
        float lueur = (.55F + .45F * Math.min(1, eclat)) * force;
        Dessin.additif();
        d.debut("lueur");
        d.lueur(LIEU_JUGE.x, LIEU_JUGE.y + 1, LIEU_JUGE.z + 10, 44, argb(CONTRE_JOUR, .8F * lueur));
        d.lueur(LIEU_JUGE.x, LIEU_JUGE.y + 6, LIEU_JUGE.z + 11, 26, argb(CONTRE_JOUR, .6F * lueur));
        d.fin();
        Dessin.translucide();
        pendeloques(t, DERRIERE, force);
        corpsJuge(force);
        pendeloques(t, DEVANT, force);
        Dessin.additif();
    }

    /** L'ombre, dense jusqu'à la poitrine, s'efface en dégradé vers le bas. */
    private void corpsJuge(float force) {
        d.debut(JUGE_CORPS);
        for (int i = 0; i < BANDES_JUGE; i++) {
            float v0 = (float) i / BANDES_JUGE;
            float v1 = (i + 1F) / BANDES_JUGE;
            int haut = argb(0, force * densiteJuge(v0));
            int bas = argb(0, force * densiteJuge(v1));
            float z0 = Mth.lerp(v0, HAUT_JUGE, BAS_JUGE);
            float z1 = Mth.lerp(v1, HAUT_JUGE, BAS_JUGE);
            pointJuge(-DEMI_JUGE, z1, 0, v1, bas);
            pointJuge(DEMI_JUGE, z1, 1, v1, bas);
            pointJuge(DEMI_JUGE, z0, 1, v0, haut);
            pointJuge(-DEMI_JUGE, z0, 0, v0, haut);
        }
        d.fin();
    }

    /** @param v 0 en haut de l'image, 1 en bas */
    private static float densiteJuge(float v) {
        return 1 - lisse((v - DEBUT_FONDU_JUGE) / (.97F - DEBUT_FONDU_JUGE));
    }

    /** Point du plan du juge, tourné vers la caméra : écart et hauteur dans ses propres unités. */
    private void pointJuge(float x, float z, float u, float v, int couleur) {
        p.set(LIEU_JUGE).fma(ECHELLE_JUGE * x, d.ecranX).add(0, 0, ECHELLE_JUGE * z);
        d.point(p.x, p.y, p.z, u, v, couleur);
    }

    /** Rang de fils de perles sous le bord de la couronne : ils se balancent. */
    private void pendeloques(float t, float haut, float force) {
        int couleur = argb(0, force);
        d.debut(PENDELOQUE);
        for (int i = 0; i < NB_PENDELOQUES; i++) {
            float x = DEMI_COURONNE * (2F * i / (NB_PENDELOQUES - 1) - 1);
            float balance = .32F * sin(2.1F * t + .35F * i + haut) + .16F * sin(5.3F * t + 1.9F * i);
            for (int k = 0; k < SEGMENTS_PENDELOQUE; k++) {
                float a = (float) k / SEGMENTS_PENDELOQUE;
                float b = (k + 1F) / SEGMENTS_PENDELOQUE;
                float xa = x + balance * puis(a, 1.4F);
                float xb = x + balance * puis(b, 1.4F);
                pointJuge(xa - DEMI_PERLE, haut - LONGUEUR_PENDELOQUE * a, 0, a, couleur);
                pointJuge(xa + DEMI_PERLE, haut - LONGUEUR_PENDELOQUE * a, 1, a, couleur);
                pointJuge(xb + DEMI_PERLE, haut - LONGUEUR_PENDELOQUE * b, 1, b, couleur);
                pointJuge(xb - DEMI_PERLE, haut - LONGUEUR_PENDELOQUE * b, 0, b, couleur);
            }
        }
        d.fin();
    }

    // ------------------------------------------------------------------ baptême de foudre

    /** Le point d'or qui grandit au centre du sceau, dans le silence. */
    private void prelude(float t) {
        float force = doux(t, SILENCE, 0, FOUDRE, 1, FIN_FOUDRE, .8F, FIN_FOUDRE + .3F, 0);
        if (force > 0) {
            Vector3f c = CENTRE_SCEAU;
            d.lueur(c.x, c.y, c.z, 1 + 5.5F * force, argb(OR, .8F * force));
            d.lueur(c.x, c.y, c.z, .4F + 1.8F * force, argb(BLANC, force));
        }
    }

    private static float forceFoudre(float t) {
        return lin(t, FOUDRE - .06F, 0, FOUDRE, 1, FOUDRE + .25F, .9F, FOUDRE + .4F, 1, FIN_FOUDRE, .85F, FIN_FOUDRE + .28F, 0);
    }

    /** Colonne de foudre du sceau au joueur : gaine d'or, cœur blanc, et branches d'or et violette qui s'enroulent autour. */
    private void foudreGeante(float t) {
        float force = forceFoudre(t);
        if (force <= 0) {
            return;
        }
        float avance = lin(t, FOUDRE - .06F, 0, FOUDRE + .02F, 1.1F);
        float corps = .55F + .45F * force;
        tordre(t, 0, .42F);
        colonne(2.8F * corps, OR_SOMBRE, .9F * force, avance);
        colonne(1.4F * corps, OR, .7F * force, avance);
        colonne(.62F * corps, OR, .8F * force, avance);
        colonne(.24F * corps, BLANC, .8F * force, avance);
        for (int i = 1; i <= 4; i++) {
            boolean violet = i == 4;
            tordre(t, i, .5F);
            colonne(.24F, violet ? VIOLET : OR, .75F * force, avance);
            colonne(.06F, violet ? VIOLET_PALE : BLANC, .8F * force, avance);
        }
    }

    /** Place {@link #colonne} : le tronc (brin 0), ou un brin enroulé autour de lui. */
    private void tordre(float t, int brin, float ampleur) {
        for (int i = 0; i <= NB_SEGMENTS; i++) {
            float x = (float) i / NB_SEGMENTS;
            float r = brin == 0 ? 0 : (.8F + .25F * brin) * sin(Math.PI * Math.min(1, .12F + x));
            float a = brin * 1.7F + 9 * x + 5 * t;
            float onde = .55F * sin(Math.PI * x);
            colonne[i].set(CENTRE_SCEAU).mul(1.12F).lerp(p.set(0, 0, POITRINE + elevation(t)), x)
                .add(r * cos(a) + onde * sin(5 * x + 7 * t), .7F * r * sin(a), .7F * r * sin(a) + .3F * onde * cos(6 * x - 5 * t));
        }
        briser(colonne, ampleur, 40 + brin, t);
    }

    private void colonne(float largeur, int rgb, float force, float avance) {
        d.ruban(colonne, x -> largeur * (1 - .35F * x),
            x -> argb(rgb, force * borne((avance - x) * 12) * recul(colonne[Math.round(x * NB_SEGMENTS)], 1, 3)));
    }

    private void explosion(float t) {
        float force = lin(t, FOUDRE - .02F, 0, FOUDRE + .06F, 1, FIN_FOUDRE, .6F, FIN_FOUDRE + .7F, 0);
        if (force <= 0) {
            return;
        }
        float r = 1 + .9F * lisse((t - FOUDRE) / .3F);
        plat(0, 0, .06F, 5.5F * r, argb(VIOLET, .32F * force));
        plat(0, 0, .07F, 2.6F * r, argb(OR, .6F * force));
        if (!premierePersonne) {
            d.lueur(0, .3F, .9F, 2.6F * r, argb(VIOLET, .3F * force));
            d.lueur(0, .3F, .9F, 1.5F * r, argb(OR, .6F * force));
        }
    }

    /** Onde électrique qui court sur le sol. */
    private void onde(float t) {
        for (int k = 0; k < 2; k++) {
            float x = (t - FOUDRE - .16F * k) / 1.1F;
            if (x <= 0 || x >= 1) {
                continue;
            }
            float r = .6F + 13 * (1 - puis(1 - x, 2));
            float force = (1 - x) * borne(x * 12);
            int rgb = k == 0 ? OR : VIOLET;
            d.debut("energie");
            int n = 36;
            for (int i = 0; i < n; i++) {
                for (int c = 0; c < 4; c++) {
                    int j = c == 1 || c == 2 ? i + 1 : i;
                    float a = Mth.TWO_PI * j / n;
                    float haut = c >= 2 ? 1.1F * (1 - .5F * x) : SOL;
                    d.point(r * cos(a), r * sin(a), haut, 4F * j / n, c >= 2 ? .1F + t : .45F + t, argb(rgb, c >= 2 ? 0 : force));
                }
            }
            d.fin();
        }
    }

    /** Arcs violets et or qui jaillissent du corps en tous sens. */
    private void gerbes(float t) {
        float force = lin(t, FOUDRE - .01F, 0, FOUDRE + .05F, 1, FIN_FOUDRE, .75F, FIN_FOUDRE + .45F, 0);
        if (force <= 0) {
            return;
        }
        float portee = lisse((t - FOUDRE + .02F) / .14F) * (1 - .35F * lisse((t - FIN_FOUDRE) / .45F));
        for (int i = 0; i < NB_GERBES; i++) {
            for (int k = 0; k < arc.length; k++) {
                float x = .1F + .9F * k / (arc.length - 1F);
                arc[k].set(gerbes[i]).mul(portee * x).add(0, 0, .95F + elevation(t) - .25F * x * x);
                arc[k].z = Math.max(SOL, arc[k].z);
            }
            briser(arc, .3F * portee, i, t);
            arc(arc, .045F, i % 3 == 0 ? OR : VIOLET, force * recul(arc[7], 1, 2.5F) * (premierePersonne ? 0 : 1));
        }
    }

    private void etincelles(float t) {
        for (int i = 0; i < NB_ETINCELLES; i++) {
            Etincelle e = etincelles[i];
            // une part jaillit de plus loin, au pied du dernier éclair
            boolean tardive = i % 4 == 0;
            float x = (t - (tardive ? DERNIER + .05F : FOUDRE)) / e.duree;
            if (x <= 0 || x >= 1) {
                continue;
            }
            float g = x * e.duree;
            float frein = tardive ? .45F : 1;
            p.set(e.vitesse).mul(frein * g * (1 - .3F * x)).add(tardive ? lieuDernier.x : 0, tardive ? lieuDernier.y : 0, .3F - 3.2F * g * g);
            p.z = Math.max(p.z, .04F);
            d.pixel(p.x, p.y, p.z, e.taille * borne(x * 7) * (1 - .6F * x), 1, argb(e.rgb, (1 - x * x) * recul(p, 1, 2)));
        }
    }

    // ------------------------------------------------------------------ foudre du corps

    /** Force de l'aura de foudre : elle s'éveille avec l'orage, se tait avant la foudre, puis devient sienne. */
    private static float forceAura(float t) {
        return doux(t, .9F, 0, 1.7F, .6F, SILENCE, .6F, SILENCE + .4F, .15F, FOUDRE, .15F, FOUDRE + .2F, 1, YEUX, .9F, FIN, .75F,
            DUREE - .4F, .4F, DUREE - .02F, 0);
    }

    /** Part d'or dans l'aura : violette tant qu'il subit l'orage. */
    private static float maitrise(float t) {
        return lisse((t - FOUDRE) / 1.2F);
    }

    private void halo(float z, float recule, float rayon, int c) {
        q.set(d.camera).sub(0, 0, z).normalize(-recule).add(0, 0, z);
        d.lueur(q.x, q.y, q.z, rayon, c);
    }

    private void auraOmbre(float t) {
        float force = forceAura(t);
        if (force > 0 && !premierePersonne) {
            halo(1.1F, .6F, 1.9F, Dessin.ombre(melange(maitrise(t), VIOLET_SOMBRE, OR_SOMBRE), .7F * force));
        }
    }

    private void aura(float t) {
        float force = forceAura(t);
        if (force <= 0) {
            return;
        }
        float bat = 1 + .06F * sin(6 * t) + .04F * sin(17 * t);
        plat(0, 0, SOL + .02F, 1.7F * bat, argb(melange(maitrise(t), VIOLET, OR), .4F * force));
        if (!premierePersonne) {
            halo(1.1F, .7F, 2.1F * bat, argb(VIOLET, .55F * force));
            halo(1.1F, .55F, 1.35F * bat, argb(melange(maitrise(t), VIOLET, OR), .55F * force));
        }
    }

    /** Lumière de l'orage, puis de sa propre foudre, sur le corps du joueur. */
    private void eclairer(float t) {
        if (premierePersonne) {
            return;
        }
        float force = .5F * forceAura(t) + .4F * forceFoudre(t);
        for (Eclair e : eclairsViolets) {
            force += .25F * e.force(t);
        }
        Dessin.additif();
        // un peu en avant du corps, qui le cacherait, mais derrière les paupières
        q.set(d.camera).sub(0, 0, 1).normalize(.028F);
        int lueur = argb(melange(maitrise(t), VIOLET_PALE, OR_CLAIR), Math.min(.9F, force));
        corps.silhouette(d, q, 1, true, lueur);
        corps.eclairerPaupieres(d, fermeture(t), lueur);
    }

    /** Arcs qui claquent autour du corps, du sol à la tête, chacun à son tour. */
    private void arcsAura(float t) {
        float force = forceAura(t);
        int n = t > FIN ? 6 : 9;
        for (int i = 0; i < 9 && force > 0; i++) {
            float cycle = t / (.5F + .07F * i) + i * .43F;
            int tour = (int) Math.floor(cycle);
            float vie = sin(Math.PI * (cycle - tour)) * (i < n ? 1 : 1 - lisse((t - FIN) / .4F));
            Vector3f alea = aleas[Math.floorMod(i * 41 + tour * 17, NB_ALEAS)];
            float a0 = Mth.PI * alea.x;
            float z0 = 1 + .9F * alea.y;
            float haut = .5F + .3F * alea.z;
            for (int k = 0; k < arc.length; k++) {
                float x = k / (arc.length - 1F);
                float a = a0 + 1.1F * x * Math.signum(alea.z);
                float r = .62F + .22F * sin(Math.PI * x);
                arc[k].set(r * cos(a), r * sin(a), Math.max(.05F, z0 + haut * (x - .5F) * 2));
            }
            briser(arc, .11F, 60 + i, t);
            // aucun ne passe devant le visage
            p.set(d.camera).sub(0, 0, d.camera.z).normalize();
            vie *= 1 - lisse((arc[4].dot(p) - .1F) / .3F) * lisse((Math.max(arc[0].z, arc[7].z) - 1.1F) / .3F);
            arc(arc, .016F, i % 3 == 0 || i % 3 == 1 && maitrise(t) > .5F ? OR : VIOLET, force * vie * recul(arc[4], .5F, 1.1F));
        }
    }

    private static float forceMembres(float t) {
        return doux(t, FOUDRE, 0, FOUDRE + .2F, 1, YEUX, .8F, DERNIER, .55F, FIN, .3F, DUREE - .5F, .2F, DUREE - .02F, 0);
    }

    /** Arcs brisés qui s'enroulent sur les bras et les jambes. */
    private void arcsMembres(float t) {
        float force = forceMembres(t);
        for (int m = 0; m < MEMBRES.length && force > 0; m++) {
            for (int j = 0; j < 2; j++) {
                float glisse = fract(.7F * t + .5F * j + .23F * m);
                float axe = m == 0 ? -1 : m == 1 ? 1 : 0;
                for (int k = 0; k < arc.length; k++) {
                    float x = k / (arc.length - 1F);
                    float a = 2.6F * j + 1.3F * m + 5 * x + 2.2F * t;
                    corps.point(d, MEMBRES[m], axe + 3 * cos(a), -1 + 8 * glisse + 6 * x, 3 * sin(a), arc[k]);
                }
                briser(arc, .06F, 80 + 2 * m + j, t);
                arc(arc, .017F, j == 0 ? OR : VIOLET, force * sin(Math.PI * glisse) * recul(arc[4], .4F, .9F));
            }
        }
    }

    /** Boules de foudre : dans chaque main quand il se relève, puis une seule qui danse au-dessus de la paume. */
    private void mains(float t) {
        float deux = doux(t, RELEVE + .2F, 0, DEBOUT, 1, YEUX, .8F, YEUX_OUVERTS + .4F, 0);
        float une = doux(t, ECLAIRCIE + .3F, 0, ECLAIRCIE + 1, 1, DUREE - .8F, .9F, DUREE - .05F, 0);
        if (deux > 0) {
            boule(t, Membre.BRAS_DROIT, -1, 0, deux);
            boule(t, Membre.BRAS_GAUCHE, 1, 0, deux);
        }
        if (une > 0) {
            boule(t, Membre.BRAS_DROIT, -1, .2F + .03F * sin(3 * t), une);
        }
    }

    private void boule(float t, Membre bras, float x, float monte, float force) {
        corps.point(d, bras, x, 11, 0, paume).add(0, 0, monte);
        for (int i = 0; i < 6; i++) {
            float a = 2.1F * i + (i % 2 == 0 ? 3 : -2.4F) * t;
            float e = 1.3F * sin(1.7F * i + 1.3F * t);
            for (int k = 0; k < court.length; k++) {
                float b = a + 2.4F * k / (court.length - 1F);
                float r = .17F * force;
                u.set(cos(a) * sin(e), sin(a) * sin(e), cos(e));
                court[k].set(cos(b) * cos(e), sin(b) * cos(e), -sin(e) * cos(b - a)).fma(.3F, u).mul(r).add(paume);
            }
            briser(court, .03F, 100 + i, t);
            arc(court, .009F, i % 2 == 0 ? OR : VIOLET, force);
        }
        // un point presque blanc au centre, tracé comme un ruban très court
        court[0].set(paume).fma(-.07F, d.ecranY);
        court[4].set(paume).fma(.07F, d.ecranY);
        for (int k = 1; k < 4; k++) {
            court[k].set(court[0]).lerp(court[4], k / 4F);
        }
        d.ruban(court, s -> .3F * sin(Math.PI * s) * force, s -> argb(OR, .7F * force));
        d.ruban(court, s -> .12F * sin(Math.PI * s) * force, s -> argb(BLANC, force));
    }

    // ------------------------------------------------------------------ yeux

    private Vector3f oeil(int cote, float x, float y, float z, Vector3f sortie) {
        return corps.point(d, Membre.TETE, cote * x, y, z, sortie);
    }

    private void plaqueOeil(int cote, float x0, float x1, float y0, float y1, float z, int c) {
        d.point(oeil(cote, x0, y0, z, p), c);
        d.point(oeil(cote, x1, y0, z, p), c);
        d.point(oeil(cote, x1, y1, z, p), c);
        d.point(oeil(cote, x0, y1, z, p), c);
    }

    /**
     * Fermeture des paupières : elles tombent sous le choc, s'entrouvrent, hésitent, puis s'ouvrent ; un battement bref suit.
     */
    private static float fermeture(float t) {
        return doux(t, RELEVE, 0, RELEVE + .25F, 1, YEUX, 1, YEUX + .35F, .62F, YEUX + .5F, .7F, YEUX_OUVERTS, 0,
            BATTEMENT, 0, BATTEMENT + .09F, 1, BATTEMENT + .13F, 1, BATTEMENT + .28F, 0);
    }

    /** Pupilles d'or derrière les paupières, d'où s'échappent de fins arcs. */
    private void yeux(float t) {
        float leve = 1 - fermeture(t);
        float or = doux(t, YEUX, 0, YEUX + .15F, 1, FIN, .9F, DUREE - .02F, 0);
        if (or <= 0) {
            return;
        }
        Dessin.translucide();
        d.debutCouleur();
        for (int cote = -1; cote <= 1; cote += 2) {
            plaqueOeil(cote, 1, 3, -4, -3, -4.55F, argb(0xFFE7A8, or));
            plaqueOeil(cote, 1, 2.1F, -4, -3, -4.57F, argb(0xFF9500, or));
            plaqueOeil(cote, 1.35F, 1.75F, -3.7F, -3.3F, -4.59F, argb(BLANC, or));
        }
        d.fin();
        Dessin.additif();
        float eclat = or * leve;
        d.debut("lueur");
        for (int cote = -1; cote <= 1; cote += 2) {
            oeil(cote, 2, -3.5F, -4.7F, p);
            d.lueur(p.x, p.y, p.z, .17F, argb(OR, .55F * eclat));
        }
        d.fin();
        d.debut("halo");
        for (int cote = -1; cote <= 1; cote += 2) {
            for (int i = 0; i < 3 && eclat > 0; i++) {
                float pente = 1.6F * (i - 1) - .7F;
                for (int k = 0; k < court.length; k++) {
                    float x = k / (court.length - 1F);
                    oeil(cote, 2.4F + (3.4F - .5F * i) * x, -3.5F + pente * x, -4.75F, court[k]);
                }
                briser(court, .026F, 120 + 3 * cote + i, t);
                float vie = .45F + .55F * sin(5 * t + 2.1F * i + cote);
                arc(court, .0055F, i == 1 ? OR : i == 0 ? VIOLET : OR_CLAIR, eclat * borne(vie));
            }
        }
        d.fin();
    }
}
