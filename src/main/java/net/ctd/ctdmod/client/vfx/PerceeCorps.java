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
import net.ctd.ctdmod.client.vfx.Corps.Membre;
import net.ctd.ctdmod.tribulation.Transition;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Transition vers le royaume 2 : Body Refining. Le corps s'éveille (lignes sous la peau, sol fissuré), se trempe comme
 * un métal (anneaux d'énergie, onde de choc), puis le joueur serre les poings et sa force explose en une aura rouge.
 */
final class PerceeCorps extends Percee {

    private static final int BLANC = 0xFFF6EC;
    private static final int OR = 0xFFC04A;
    private static final int OR_PALE = 0xFFE3A0;
    private static final int ORANGE = 0xFF7A24;
    private static final int ROUGE = 0xE8301A;
    /** Teinte laissée sur le fond par les passages absorbants, sous les rouges. */
    private static final int SANG = 0x7A1006;
    private static final int BRONZE = 0x8A5204;
    private static final int TERRE = 0x5E4A38;
    private static final int CREVASSE = 0x120805;
    private static final int[] PIERRES = {0x8A8178, 0x6F665E, 0x7D6A55};

    private static final float DUREE = Transition.duree(2);
    /** Instant où part l'onde de choc. */
    private static final float ONDE = 3.5F;
    private static final float DUREE_ONDE = 1.1F;
    private static final float RAYON_ONDE = 6;
    private static final float FREIN_ONDE = 2.2F;
    /** Instant où l'énergie explose, poings serrés. */
    private static final float EXPLOSION = 4.65F;
    private static final float GRAVITE = 7;

    private static final float ECHELLE_COLOSSE = 1.6F;
    private static final int PAS_MUSCLE = 6;
    private static final int PAS_FLAMME = 5;
    private static final int PAS_COURANT = 32;
    private static final int PAS_ANNEAU = 32;
    private static final int PAS_COURONNE = 40;
    private static final Vector3f SUR_PLACE = new Vector3f();
    private static final Membre[] BRAS_ET_JAMBES = {Membre.BRAS_DROIT, Membre.BRAS_GAUCHE, Membre.JAMBE_DROITE, Membre.JAMBE_GAUCHE};

    private static final Map<Integer, Son> SONS = Map.of(
        5, new Son(SoundEvents.AMETHYST_BLOCK_CHIME, .6F, .6F),
        18, new Son(SoundEvents.WARDEN_HEARTBEAT, 1, .9F),
        22, new Son(SoundEvents.DEEPSLATE_BREAK, .8F, .6F),
        41, new Son(SoundEvents.RESPAWN_ANCHOR_CHARGE, .5F, .9F),
        59, new Son(SoundEvents.ARMOR_EQUIP_NETHERITE.value(), .8F, .7F),
        70, new Son(SoundEvents.MACE_SMASH_GROUND_HEAVY, .9F, .8F),
        79, new Son(SoundEvents.WARDEN_HEARTBEAT, 1, 1.2F),
        93, new Son(SoundEvents.GENERIC_EXPLODE.value(), .8F, .75F));

    /** Ligne de lumière le long d'un muscle, en pixels du modèle depuis l'articulation. */
    private record Muscle(Membre membre, Vector3f[] points) {
    }

    /** Ligne brisée au sol ; {@code debut} et {@code fin} donnent la part de la progression où elle s'ouvre. */
    private record Fissure(Vector3f[] points, float debut, float fin, float largeur) {
    }

    /** Particule blanche de l'éveil, qui se rapproche du joueur en tournant. */
    private record Poussiere(float debut, float vie, float angle, float rayon, float z, float taille) {
    }

    /** Langue d'énergie qui monte en boucle, autour du corps ou le long d'un membre (alors {@code z} est en pixels). */
    private record Flamme(float angle, float rayon, float z, float hauteur, float largeur, float vitesse, float phase) {
    }

    private record Pierre(float angle, float rayon, Vector3f vitesse, float taille, Vector3f axe, float rotation, int rgb) {
    }

    private record Etincelle(float debut, float vie, Vector3f direction, float portee, float taille, int rgb) {
    }

    /** Particule dorée de l'aura résiduelle. */
    private record Paillette(float debut, float vie, float angle, float rayon, float z, float taille) {
    }

    private record Jet(Vector3f direction, float portee, float largeur, float retard) {
    }

    private final List<Muscle> muscles = new ArrayList<>();
    private final List<Fissure> fissures = new ArrayList<>();
    private final List<Poussiere> poussieres = new ArrayList<>();
    private final List<Flamme> flammesMembres = new ArrayList<>();
    private final List<Flamme> flammesCorps = new ArrayList<>();
    private final List<Pierre> pierres = new ArrayList<>();
    private final List<Etincelle> etincelles = new ArrayList<>();
    private final List<Etincelle> aspirees = new ArrayList<>();
    private final List<Paillette> paillettes = new ArrayList<>();
    private final List<Jet> jets = new ArrayList<>();

    private final Vector3f[] traceMuscle = trace(PAS_MUSCLE);
    private final Vector3f[] traceFlamme = trace(PAS_FLAMME);
    private final Vector3f[] traceAnneau = trace(PAS_ANNEAU + 1);
    private final Vector3f[] traceCourant = trace(PAS_COURANT);
    private final Vector3f[] traceMembre = trace(5);
    private final Vector3f[] coins = trace(8);
    private final Vector3f p = new Vector3f();
    private final Vector3f q = new Vector3f();

    PerceeCorps(Player joueur, long graine) {
        super(joueur, graine);
        preparerMuscles();
        preparerFissures();
        preparerFlammes();
        preparerParticules();
        preparerPierres();
    }

    private static Vector3f[] trace(int n) {
        Vector3f[] points = new Vector3f[n];
        for (int i = 0; i < n; i++) {
            points[i] = new Vector3f();
        }
        return points;
    }

    @Override
    float duree() {
        return DUREE;
    }

    @Override
    Map<Integer, Son> sons() {
        return SONS;
    }

    @Override
    Cadre cadre(float t) {
        return new Cadre(
            doux(t, 0, 0, 1.4F, -24, 3.4F, 20, 4.5F, 10, 6, 0),
            doux(t, 0, 8, 1.4F, 14, 3.4F, 13, 4.4F, 6, 5.2F, 4, 6, 8),
            doux(t, 0, 4, 1.3F, 2.7F, 1.9F, 2.7F, 2.7F, 3.2F, 3.7F, 4.3F, 4.4F, 2.9F, 5.1F, 4.6F, 6, 4),
            doux(t, 0, 1.1F, 1.4F, .95F, 3.4F, 1.05F, 4.4F, 1.15F, 5.1F, 1.55F, 6, 1.1F));
    }

    @Override
    int voile(float t) {
        return argb(ROUGE, lin(t, EXPLOSION - .05F, 0, EXPLOSION + .08F, .2F, EXPLOSION + .6F, 0));
    }

    @Override
    int brume(float t) {
        return argb(0x5A1E14, doux(t, .5F, 0, 2.5F, .35F, 4.4F, .55F, 6, .3F, 7.5F, 0));
    }

    @Override
    float secousse(float t) {
        return lin(t, ONDE - .05F, 0, ONDE + .03F, .35F, ONDE + .5F, 0, 4, 0, EXPLOSION - .05F, .1F,
            EXPLOSION + .05F, .5F, EXPLOSION + .8F, 0);
    }

    // ------------------------------------------------------------------ pose

    /**
     * Regard vers les mains, garde écartée pendant la trempe, contraction ramassée, ouverture franche à l'explosion,
     * puis la pose finale : debout, bras écartés, poings serrés.
     */
    @Override
    void poser(PlayerModel<?> m, float t) {
        float poids = lisse(t / .6F) * (1 - lisse((t - 7.3F) / 1.1F));
        float effort = lin(t, 3.8F, 0, 4.5F, 1, EXPLOSION, 1, EXPLOSION + .1F, 0);
        float tremble = .025F * effort * sin(t * 62);
        float avant = doux(t, .3F, 0, 1, -.4F, 2, -.3F, 2.6F, -.1F, 3.75F, -.1F, 4.3F, -1.05F, EXPLOSION, -1.1F,
            EXPLOSION + .16F, .25F, 5.4F, .2F, 6, -.12F);
        float ecart = doux(t, .3F, .05F, 1, .16F, 2, .2F, 2.9F, .5F, 3.75F, .4F, 4.3F, .22F, EXPLOSION, .2F,
            EXPLOSION + .16F, 1, 5.4F, .85F, 6, .32F);
        m.rightArm.xRot = Mth.lerp(poids, m.rightArm.xRot, avant + tremble);
        m.leftArm.xRot = Mth.lerp(poids, m.leftArm.xRot, avant - tremble);
        m.rightArm.zRot = Mth.lerp(poids, m.rightArm.zRot, ecart + tremble);
        m.leftArm.zRot = Mth.lerp(poids, m.leftArm.zRot, -ecart + tremble);
        m.head.xRot += poids * doux(t, .3F, 0, 1, .32F, 2, .25F, 2.6F, 0, 3.8F, 0, 4.3F, .42F, EXPLOSION, .42F,
            EXPLOSION + .16F, -.32F, 5.4F, -.25F, 6, 0);
        float appui = poids * doux(t, 1.9F, 0, 2.5F, .1F, 3.8F, .1F, 4.3F, .16F, 5.4F, .17F, 6, .1F);
        m.rightLeg.zRot += appui;
        m.leftLeg.zRot -= appui;
        pencher(m, poids * doux(t, 3.75F, 0, 4.3F, .36F, EXPLOSION, .38F, EXPLOSION + .16F, -.12F, 5.4F, -.08F, 6, 0));
    }

    /** Penche le buste vers l'avant en reculant les hanches : les pieds et la tête restent à l'aplomb. */
    private static void pencher(PlayerModel<?> m, float angle) {
        float baisse = 12 * (1 - cos(angle));
        for (ModelPart jambe : new ModelPart[] {m.rightLeg, m.leftLeg}) {
            jambe.xRot -= angle;
            jambe.z += 12 * sin(angle);
            jambe.y += baisse;
        }
        for (ModelPart haut : new ModelPart[] {m.head, m.body, m.rightArm, m.leftArm}) {
            haut.y += 2 * baisse;
        }
        m.body.xRot += angle;
    }

    // ------------------------------------------------------------------ préparation

    private void preparerMuscles() {
        for (int s = -1; s <= 1; s += 2) {
            Membre bras = s < 0 ? Membre.BRAS_DROIT : Membre.BRAS_GAUCHE;
            Membre jambe = s < 0 ? Membre.JAMBE_DROITE : Membre.JAMBE_GAUCHE;
            // devant : clavicule, pectoral, abdominaux
            muscle(Membre.TORSE, s, -2.5F, .5F, 1.2F, 2, .7F, 3.8F, 1);
            muscle(Membre.TORSE, s, -2.5F, .3F, 1.6F, .3F, 4.6F, 2, 5.3F, 3.7F, 4.1F, 3.8F, 2.2F);
            muscle(Membre.TORSE, s, -2.5F, 3.2F, 5.8F, 2.5F, 8, 2.3F, 10, 1, 11.8F);
            muscle(Membre.TORSE, s, -2.5F, 0, 5.8F, .1F, 8.5F, 0, 11.5F);
            muscle(Membre.TORSE, s, -2.5F, .2F, 7.3F, 1.2F, 7.6F, 2.3F, 7.2F);
            muscle(Membre.TORSE, s, -2.5F, .2F, 9.3F, 1.2F, 9.6F, 2.1F, 9.2F);
            // dos : colonne et dorsaux
            muscle(Membre.TORSE, s, 2.5F, .2F, .8F, .3F, 6, .2F, 11.5F);
            muscle(Membre.TORSE, s, 2.5F, 3.7F, 1.5F, 3.4F, 5, 1.2F, 8.5F);
            for (int face = -1; face <= 1; face += 2) {
                float z = 2.5F * face;
                // deltoïde, biceps, avant-bras
                muscle(bras, s, z, -.8F, 1.6F, .9F, 3.6F, 2.8F, 1.2F);
                muscle(bras, s, z, .9F, 3.6F, 2.5F, 5, 1.8F, 7, 1, 9.6F);
                muscle(bras, s, z, .6F, 3.8F, -.6F, 5.4F, .1F, 7, .4F, 9.6F);
                // cuisse, genou, mollet
                muscle(jambe, s, z, 1.6F, .4F, 1.7F, 3, .4F, 5.8F);
                muscle(jambe, s, z, -1.3F, .4F, -1.6F, 3, -.3F, 5.8F);
                muscle(jambe, s, z, .2F, 6.2F, 1.5F, 8, .8F, 10, .4F, 11.8F);
                muscle(jambe, s, z, -.2F, 6.2F, -1.4F, 8, -.6F, 10, -.2F, 11.8F);
            }
        }
    }

    /** Ajoute une ligne passant par des points (x vers l'extérieur du corps, y vers le bas), du côté {@code cote}. */
    private void muscle(Membre membre, int cote, float z, float... xy) {
        int troncons = xy.length / 2 - 1;
        Vector3f[] points = new Vector3f[PAS_MUSCLE];
        for (int i = 0; i < PAS_MUSCLE; i++) {
            float u = (float) i / (PAS_MUSCLE - 1) * troncons;
            int k = Math.min((int) u, troncons - 1);
            int a = 2 * Math.max(k - 1, 0);
            int b = 2 * Math.min(k + 2, troncons);
            points[i] = new Vector3f(cote * Mth.catmullrom(u - k, xy[a], xy[2 * k], xy[2 * k + 2], xy[b]),
                Mth.catmullrom(u - k, xy[a + 1], xy[2 * k + 1], xy[2 * k + 3], xy[b + 1]), z);
        }
        muscles.add(new Muscle(membre, points));
    }

    private void preparerFissures() {
        int nb = 8;
        for (int i = 0; i < nb; i++) {
            float angle = Mth.TWO_PI * (i + entre(-.28F, .28F)) / nb;
            Vector3f[] tronc = ligneBrisee(.12F * cos(angle), .12F * sin(angle), angle, entre(1.5F, 2.5F), 9);
            fissures.add(new Fissure(tronc, 0, 1, entre(.045F, .065F)));
            for (int k = 3; k <= 5; k += 2) {
                float ecart = (k + i) % 4 < 2 ? entre(.5F, .9F) : entre(-.9F, -.5F);
                float depart = k / 8F;
                fissures.add(new Fissure(ligneBrisee(tronc[k].x, tronc[k].y, angle + ecart, entre(.4F, .85F), 4),
                    depart, Math.min(1, depart + .4F), .03F));
            }
        }
    }

    private Vector3f[] ligneBrisee(float x, float y, float angle, float longueur, int n) {
        Vector3f[] points = new Vector3f[n];
        points[0] = new Vector3f(x, y, 0);
        for (int i = 1; i < n; i++) {
            float a = angle + (i % 2 == 0 ? 1 : -1) * entre(.15F, .65F);
            float pas = longueur / (n - 1) * entre(.7F, 1.3F);
            points[i] = new Vector3f(points[i - 1]).add(pas * cos(a), pas * sin(a), 0);
        }
        return points;
    }

    private void preparerFlammes() {
        for (int i = 0; i < 28; i++) {
            flammesMembres.add(new Flamme(entre(0, Mth.TWO_PI), entre(1.8F, 2.8F), entre(0, 11), entre(.2F, .42F), entre(.05F, .085F),
                entre(.9F, 1.5F), entre(0, 1)));
        }
        for (int i = 0; i < 36; i++) {
            flammesCorps.add(new Flamme(entre(0, Mth.TWO_PI), entre(.42F, .68F), entre(0, 1.15F), entre(.75F, 1.35F), entre(.15F, .27F),
                entre(.9F, 1.5F), entre(0, 1)));
        }
    }

    private void preparerParticules() {
        for (int i = 0; i < 80; i++) {
            poussieres.add(new Poussiere(entre(-.1F, 1.5F), entre(1.1F, 1.9F), entre(0, Mth.TWO_PI), entre(.7F, 2), entre(.1F, 2),
                entre(.022F, .045F)));
        }
        for (int i = 0; i < 44; i++) {
            aspirees.add(new Etincelle(entre(3.75F, 4.3F), .35F, direction(-.6F), entre(.6F, 1.3F), entre(.02F, .035F), i % 3 == 0 ? OR : ORANGE));
        }
        for (int i = 0; i < 70; i++) {
            etincelles.add(new Etincelle(EXPLOSION + entre(0, .12F), entre(.6F, 1.4F), direction(-.25F), entre(1.6F, 4.2F), entre(.03F, .065F),
                i % 3 == 0 ? OR : i % 3 == 1 ? ORANGE : ROUGE));
        }
        for (int i = 0; i < 22; i++) {
            jets.add(new Jet(direction(-.15F), entre(1.4F, 2.7F), entre(.05F, .11F), entre(0, .1F)));
        }
        for (int i = 0; i < 36; i++) {
            float vie = entre(1.4F, 2.1F);
            paillettes.add(new Paillette(entre(5, DUREE - .1F - vie), vie, entre(0, Mth.TWO_PI), entre(.45F, .95F), entre(.05F, 1.5F),
                entre(.028F, .046F)));
        }
    }

    /** Direction au hasard, dont la composante verticale vaut au moins {@code zMin}. */
    private Vector3f direction(float zMin) {
        float z = entre(zMin, 1);
        float a = entre(0, Mth.TWO_PI);
        float r = Mth.sqrt(1 - z * z);
        return new Vector3f(r * cos(a), r * sin(a), z);
    }

    private void preparerPierres() {
        for (int i = 0; i < 28; i++) {
            float a = entre(0, Mth.TWO_PI);
            float v = entre(1.3F, 3.4F);
            pierres.add(new Pierre(a, entre(.4F, 1.1F), new Vector3f(v * cos(a), v * sin(a), entre(2.2F, 4.6F)), entre(.022F, .06F),
                direction(-1), entre(5, 12), PIERRES[i % PIERRES.length]));
        }
    }

    // ------------------------------------------------------------------ monde

    /** Éclats du bloc sous les pieds : quand le sol se fissure, au passage de l'onde, puis à l'explosion. */
    @Override
    void tick(int tick) {
        float t = tick / 20F;
        boolean fissure = t >= 1 && t < 1.5F;
        boolean onde = t >= ONDE && t < ONDE + .4F;
        boolean explosion = t >= EXPLOSION && t < EXPLOSION + .15F;
        if (!fissure && !onde && !explosion) {
            return;
        }
        BlockState sol = joueur.level().getBlockState(joueur.getOnPos());
        if (sol.getRenderShape() == RenderShape.INVISIBLE) {
            return;
        }
        BlockParticleOption eclat = new BlockParticleOption(ParticleTypes.BLOCK, sol);
        float rayon = fissure ? .5F : onde ? rayonOnde(t) : .8F;
        float force = fissure ? .03F : .16F;
        for (int i = 0; i < (fissure ? 3 : 14); i++) {
            float a = entre(0, Mth.TWO_PI);
            joueur.level().addParticle(eclat, joueur.getX() + rayon * cos(a), joueur.getY() + .1, joueur.getZ() + rayon * sin(a),
                force * cos(a), entre(.08F, .28F), force * sin(a));
        }
    }

    // ------------------------------------------------------------------ rendu

    @Override
    void dessiner(float t) {
        boolean corpsVisible = !premierePersonne;
        fissures(t);
        ombres(t);
        pierres(t);
        poussieres(t);
        if (corpsVisible) {
            colosse(t);
        }
        Dessin.additif();
        onde(t);
        lueurs(t);
        if (corpsVisible) {
            auraMembres(t, false);
            flammesMembres(t);
            flammesCorps(t);
            muscles(t);
            courants(t, false);
            anneaux(t);
            poings(t);
        }
        jets(t);
        etincelles(t);
        paillettes(t);
    }

    /** Passages absorbants : ils donnent leur couleur aux rouges en plein jour. */
    private void ombres(float t) {
        Dessin.absorbant();
        d.debut("lueur");
        nuages(t, true);
        plaqueAuSol(.04F, 2.2F, Dessin.ombre(SANG, 1.2F * forceSol(t)));
        if (!premierePersonne) {
            d.lueur(0, 0, 1.25F, 2.3F, Dessin.ombre(SANG, forceFlammes(t)));
        }
        d.fin();
        ombreOnde(t);
        if (!premierePersonne) {
            auraMembres(t, true);
            courants(t, true);
        }
    }

    private static int melange(int a, int b, float u) {
        return FastColor.ARGB32.lerp(borne(u), a, b);
    }

    /** Efface ce qui passe tout près de la caméra : de 0 (collé) à 1. */
    private float recul(float x, float y, float z) {
        return lisse((d.camera.distance(x, y, z) - 1) / .8F);
    }

    private void plaqueAuSol(float z, float rayon, int couleur) {
        d.plaque(new Vector3f(0, 0, z), new Vector3f(rayon, 0, 0), new Vector3f(0, rayon, 0), 0, 0, 1, 1, couleur);
    }

    // ------------------------------------------------------------------ sol

    private void fissures(float t) {
        float progres = lin(t, .9F, 0, 1.7F, .45F, ONDE, .5F, ONDE + .15F, .8F, EXPLOSION, .8F, EXPLOSION + .12F, 1);
        float fondu = 1 - lisse((t - 6.6F) / 1.7F);
        if (progres <= 0 || fondu <= 0) {
            return;
        }
        Dessin.translucide();
        d.debutCouleur();
        for (Fissure f : fissures) {
            fissure(f, progres, .02F, .85F, argb(CREVASSE, .88F * fondu), false);
        }
        d.fin();
        float chaleur = lin(t, .9F, .5F, 1.6F, .9F, 2.4F, .55F, ONDE, .7F, ONDE + .1F, 1, 4.2F, .6F, EXPLOSION, .8F,
            EXPLOSION + .1F, 1, 7.6F, 0);
        Dessin.additif();
        d.debut("halo");
        for (Fissure f : fissures) {
            fissure(f, progres, .03F, .9F, argb(ORANGE, .95F * chaleur), true);
        }
        d.fin();
    }

    /** Trace la part ouverte d'une fissure, à plat ; elle s'affine vers la pointe. */
    private void fissure(Fissure f, float progres, float z, float grosseur, int couleur, boolean texture) {
        float ouverte = borne((progres - f.debut) / (f.fin - f.debut)) * (f.points.length - 1);
        for (int i = 0; i < ouverte; i++) {
            Vector3f a = f.points[i];
            Vector3f b = q.set(f.points[i + 1]).sub(a).mul(Math.min(1, ouverte - i)).add(a);
            float l0 = f.largeur * grosseur * Math.min(1, (ouverte - i) / 3);
            float l1 = f.largeur * grosseur * Math.min(1, Math.max(0, ouverte - i - 1) / 3);
            float dx = b.x - a.x;
            float dy = b.y - a.y;
            float n = Math.max(1e-4F, Mth.sqrt(dx * dx + dy * dy));
            float nx = -dy / n;
            float ny = dx / n;
            coin(a.x - nx * l0, a.y - ny * l0, z, 0, couleur, texture);
            coin(b.x - nx * l1, b.y - ny * l1, z, 0, couleur, texture);
            coin(b.x + nx * l1, b.y + ny * l1, z, 1, couleur, texture);
            coin(a.x + nx * l0, a.y + ny * l0, z, 1, couleur, texture);
        }
    }

    private void coin(float x, float y, float z, float u, int couleur, boolean texture) {
        if (texture) {
            d.point(x, y, z, u, .5F, couleur);
        } else {
            d.point(x, y, z, couleur);
        }
    }

    private static float rayonOnde(float t) {
        return Mth.lerp(1 - puis(1 - borne((t - ONDE) / DUREE_ONDE), FREIN_ONDE), .3F, RAYON_ONDE);
    }

    private static float forceOnde(float t) {
        return lin(t, ONDE, 0, ONDE + .05F, 1, ONDE + .4F, .8F, ONDE + DUREE_ONDE, 0);
    }

    private void ombreOnde(float t) {
        float force = forceOnde(t);
        if (force > 0) {
            float r = rayonOnde(t);
            d.debut("halo");
            couronne(Math.max(0, r - .9F), .04F, r + .9F, .04F, 0, 2, force, true);
            d.fin();
        }
    }

    private void onde(float t) {
        float force = forceOnde(t);
        if (force <= 0) {
            return;
        }
        float r = rayonOnde(t);
        d.debut("halo");
        couronne(Math.max(0, r - .8F), .05F, r + .15F, .05F, ROUGE, 0, force, false);
        couronne(Math.max(0, r - .22F), .06F, r + .06F, .06F, BLANC, 1, .8F * force, false);
        // la moitié basse est sous le sol : la lumière est la plus vive à ras de terre
        couronne(r, -.45F, r + .12F, .45F, ORANGE, 2, .8F * force, false);
        couronne(Math.max(0, r * .6F - .3F), .05F, r * .6F + .1F, .05F, ORANGE, 3, .5F * force, false);
        d.fin();
    }

    /** Couronne autour du joueur, entre deux cercles, d'intensité variable selon l'angle. */
    private void couronne(float r0, float z0, float r1, float z1, int rgb, float phase, float force, boolean sombre) {
        float xAvant = 0;
        float yAvant = 0;
        int cAvant = 0;
        for (int i = 0; i <= PAS_COURONNE; i++) {
            float a = Mth.TWO_PI * i / PAS_COURONNE;
            float x = cos(a);
            float y = sin(a);
            float f = force * (.75F + .25F * sin(5 * a + phase) * sin(3 * a - phase * 2)) * recul(x * r1, y * r1, z1);
            int c = sombre ? Dessin.ombre(SANG, f) : argb(rgb, f);
            if (i > 0) {
                d.point(xAvant * r0, yAvant * r0, z0, 0, .5F, cAvant);
                d.point(x * r0, y * r0, z0, 0, .5F, c);
                d.point(x * r1, y * r1, z1, 1, .5F, c);
                d.point(xAvant * r1, yAvant * r1, z1, 1, .5F, cAvant);
            }
            xAvant = x;
            yAvant = y;
            cAvant = c;
        }
    }

    /** Poussière du sol soulevée par l'onde, une bouffée par pierre. */
    private void nuages(float t, boolean sombre) {
        float k = (t - ONDE) / 1.7F;
        if (k <= 0 || k >= 1) {
            return;
        }
        float force = lisse(k / .1F) * (1 - lisse((k - .3F) / .7F));
        for (Pierre s : pierres) {
            float r = s.rayon + (1 - puis(1 - k, 2.5F)) * (1.2F + 12 * s.taille);
            float x = r * cos(s.angle + .1F);
            float y = r * sin(s.angle + .1F);
            float z = .12F + .55F * k;
            float f = force * recul(x, y, z);
            d.lueur(x, y, z, .3F + .45F * k, sombre ? Dessin.ombre(TERRE, .5F * f) : argb(TERRE, .22F * f));
        }
    }

    /** Petits cubes de pierre projetés par l'onde ; ils retombent, puis rétrécissent. */
    private void pierres(float t) {
        float vol = t - ONDE;
        if (vol <= 0 || vol > 2.4F) {
            return;
        }
        Dessin.translucide();
        RenderSystem.depthMask(true);
        d.debutCouleur();
        for (Pierre s : pierres) {
            float chute = 2 * s.vitesse.z / GRAVITE;
            float v = Math.min(vol, chute);
            float x = s.rayon * cos(s.angle) + s.vitesse.x * v;
            float y = s.rayon * sin(s.angle) + s.vitesse.y * v;
            float z = s.taille + s.vitesse.z * v - GRAVITE / 2 * v * v;
            float taille = s.taille * lisse(vol / .06F) * (1 - lisse((vol - 1.5F) / .8F)) * recul(x, y, z);
            if (taille > .001F) {
                cube(x, y, z, taille, new Quaternionf().rotateAxis(s.rotation * v, s.axe), s.rgb);
            }
        }
        d.fin();
        RenderSystem.depthMask(false);
    }

    private void cube(float x, float y, float z, float demi, Quaternionf rotation, int rgb) {
        for (int i = 0; i < 8; i++) {
            coins[i].set((i & 1) == 0 ? -demi : demi, (i & 2) == 0 ? -demi : demi, (i & 4) == 0 ? -demi : demi).rotate(rotation).add(x, y, z);
        }
        face(0, 1, 3, 2, rgb, .6F);
        face(4, 5, 7, 6, rgb, 1);
        face(0, 1, 5, 4, rgb, .85F);
        face(2, 3, 7, 6, rgb, .7F);
        face(0, 2, 6, 4, rgb, .5F);
        face(1, 3, 7, 5, rgb, .9F);
    }

    private void face(int a, int b, int c, int e, int rgb, float jour) {
        int teinte = 0xFF000000 | melange(0, rgb, jour);
        d.point(coins[a], teinte);
        d.point(coins[b], teinte);
        d.point(coins[c], teinte);
        d.point(coins[e], teinte);
    }

    // ------------------------------------------------------------------ éveil

    /** Particules blanches qui tournent lentement en se rapprochant du corps. */
    private void poussieres(float t) {
        if (t > 3.5F) {
            return;
        }
        for (int passe = 0; passe < 2; passe++) {
            boolean halo = passe == 0;
            if (halo) {
                Dessin.additif();
                d.debut("lueur");
            } else {
                Dessin.translucide();
                d.debutCouleur();
            }
            for (Poussiere s : poussieres) {
                float k = (t - s.debut) / s.vie;
                if (k <= 0 || k >= 1) {
                    continue;
                }
                float a = s.angle + .9F * k;
                float r = Mth.lerp(k * k, s.rayon, .38F);
                float x = r * cos(a);
                float y = r * sin(a);
                float z = s.z + .3F * k;
                float force = lisse(k / .2F) * (1 - lisse((k - .75F) / .25F)) * recul(x, y, z);
                if (halo) {
                    d.lueur(x, y, z, s.taille * 3.5F, argb(BLANC, .35F * force));
                } else {
                    d.pixel(x, y, z, s.taille, 1, argb(0xFFFFFF, .95F * force));
                }
            }
            d.fin();
        }
    }

    private static float forceMembres(float t) {
        return doux(t, .3F, 0, 1.2F, .75F, 2, .6F, 3.6F, .65F, 4.5F, 1, 5.4F, .6F, 6.2F, .28F, 7.6F, .16F, 8.4F, 0);
    }

    /** Halo rouge autour des bras et des jambes ; le membre lui-même en cache le centre. */
    private void auraMembres(float t, boolean sombre) {
        float force = forceMembres(t);
        if (force <= 0) {
            return;
        }
        d.debut("halo");
        for (Membre membre : BRAS_ET_JAMBES) {
            boolean bras = membre == Membre.BRAS_DROIT || membre == Membre.BRAS_GAUCHE;
            float x = membre == Membre.BRAS_DROIT ? -1 : membre == Membre.BRAS_GAUCHE ? 1 : 0;
            for (int i = 0; i < traceMembre.length; i++) {
                float y = Mth.lerp(i / 4F, bras ? -3.5F : 0, bras ? 13 : 12);
                corps.point(d, membre, x, y, 0, traceMembre[i]);
            }
            d.ruban(traceMembre, u -> (sombre ? .42F : .38F) + .02F * sin(t * 7 + u * 5), u -> {
                float f = force * lisse(u * 4) * (bras ? lisse((1 - u) * 4) : 1);
                return sombre ? Dessin.ombre(SANG, .9F * f) : argb(ROUGE, .95F * f);
            });
        }
        d.fin();
    }

    /** Fines flammèches qui s'échappent des bras et des jambes. */
    private void flammesMembres(float t) {
        float force = forceMembres(t);
        if (force <= 0) {
            return;
        }
        d.debut("halo");
        for (int i = 0; i < flammesMembres.size(); i++) {
            Flamme f = flammesMembres.get(i);
            Membre membre = BRAS_ET_JAMBES[i % 4];
            float axe = membre == Membre.BRAS_DROIT ? -1 : membre == Membre.BRAS_GAUCHE ? 1 : 0;
            corps.point(d, membre, axe + f.rayon * cos(f.angle), f.z, f.rayon * sin(f.angle), p);
            flamme(f, t, p.x, p.y, p.z, 0, 1, argb(i % 3 == 0 ? ORANGE : ROUGE, .8F * force));
        }
        d.fin();
    }

    private static float forceMuscles(float t) {
        return lin(t, .9F, 0, 1.3F, 1, 1.8F, .9F, 2.3F, 0, 3.85F, 0, 4.4F, .8F, EXPLOSION, 1, 5.2F, .5F, 6.2F, 0);
    }

    /** Lignes sous la peau : la lumière parcourt chaque muscle, puis tout s'embrase de nouveau quand il se contracte. */
    private void muscles(float t) {
        float force = forceMuscles(t);
        if (force <= 0) {
            return;
        }
        float avance = t < 3 ? borne((t - .9F) / .8F) * 1.25F : 1.25F;
        Dessin.absorbant();
        d.debut("halo");
        for (Muscle m : muscles) {
            if (suivre(m, 1, SUR_PLACE)) {
                d.ruban(traceMuscle, u -> .045F, u -> Dessin.ombre(SANG, .7F * force * lisse((avance - u) / .2F)));
            }
        }
        d.fin();
        Dessin.additif();
        d.debut("halo");
        for (Muscle m : muscles) {
            if (!suivre(m, 1, SUR_PLACE)) {
                continue;
            }
            for (int passe = 0; passe < 2; passe++) {
                boolean coeur = passe == 1;
                d.ruban(traceMuscle, u -> (coeur ? .014F : .04F) * (.45F + .55F * sin(Math.PI * u)), u -> {
                    float tete = borne(1 - (avance - u) / .25F);
                    float flux = .8F + .2F * sin(u * 6 - t * 9);
                    return argb(coeur ? melange(OR, BLANC, .4F + tete) : ORANGE, (coeur ? 1 : .6F) * force * flux * lisse((avance - u) / .2F));
                });
            }
        }
        d.fin();
    }

    /** Place une ligne sur le corps ; faux si elle est sur une face que la caméra ne voit pas. */
    private boolean suivre(Muscle m, float echelle, Vector3f place) {
        for (int i = 0; i < PAS_MUSCLE; i++) {
            Vector3f o = m.points[i];
            corps.point(d, m.membre, o.x, o.y, o.z, traceMuscle[i]).mul(echelle).add(place);
        }
        Vector3f o = m.points[0];
        corps.point(d, m.membre, o.x, o.y, 0, p).mul(echelle).add(place).sub(traceMuscle[0]);
        return p.dot(q.set(d.camera).sub(traceMuscle[0])) < 0;
    }

    // ------------------------------------------------------------------ trempe

    /** Courants rouges et dorés qui s'enroulent autour du corps, en montant. */
    private void courants(float t, boolean sombre) {
        float force = lin(t, 1.9F, 0, 2.4F, 1, 3.7F, 1, 4.3F, 0);
        if (force <= 0) {
            return;
        }
        d.debut("halo");
        for (int k = 0; k < 4; k++) {
            boolean dore = k % 2 == 1;
            float sens = k < 2 ? 1 : -1;
            float cycle = fract((t - 1.9F) * .62F + k * .25F);
            for (int i = 0; i < traceCourant.length; i++) {
                float u = (float) i / (traceCourant.length - 1);
                float h = cycle * 1.55F - .55F + .55F * u;
                float a = sens * (7.5F * h + 1.6F * t) + k * Mth.HALF_PI;
                float r = Mth.lerp(lisse((t - 3.6F) / .7F), .62F + .08F * sin(h * 7 + k), .3F);
                traceCourant[i].set(r * cos(a), r * sin(a), .1F + 1.75F * h);
            }
            float vie = force * lisse(cycle / .2F) * (1 - lisse((cycle - .75F) / .25F));
            Dessin.Couleur teinte = u -> {
                float f = vie * lisse((traceCourant[Math.round(u * (PAS_COURANT - 1))].z - .05F) / .15F) * lisse(u * 1.4F) * lisse((1 - u) * 8);
                return sombre ? Dessin.ombre(dore ? BRONZE : SANG, .85F * f) : argb(dore ? OR : ROUGE, .8F * f);
            };
            d.ruban(traceCourant, u -> .15F * u * lisse((1 - u) * 4), teinte);
            if (!sombre) {
                d.ruban(traceCourant, u -> .028F * u * lisse((1 - u) * 4), u -> teinte.a(u) & 0xFF000000 | (dore ? OR_PALE : OR));
            }
        }
        d.fin();
    }

    /** Anneaux qui traversent l'un après l'autre les jambes, le torse, puis les bras. */
    private void anneaux(float t) {
        if (t < 2 || t > 3.7F) {
            return;
        }
        d.debut("halo");
        for (int k = 0; k < 2; k++) {
            float retard = .14F * k;
            float force = k == 0 ? 1 : .55F;
            float jambes = (t - 2.05F - retard) / .5F;
            anneau(Membre.TORSE, 0, 26 - 14 * jambes, .4F, force * passage(jambes));
            float torse = (t - 2.5F - retard) / .5F;
            anneau(Membre.TORSE, 0, 12 - 12.5F * torse, .42F, force * passage(torse));
            float bras = (t - 2.95F - retard) / .5F;
            anneau(Membre.BRAS_DROIT, -1, -2 + 13 * bras, .235F, force * passage(bras));
            anneau(Membre.BRAS_GAUCHE, 1, -2 + 13 * bras, .235F, force * passage(bras));
        }
        d.fin();
    }

    private static float passage(float k) {
        return lisse(k / .15F) * (1 - lisse((k - .85F) / .15F));
    }

    /** Cercle autour d'un membre, à la hauteur {@code y} de son axe, en pixels du modèle. */
    private void anneau(Membre membre, float x, float y, float rayon, float force) {
        if (force <= 0) {
            return;
        }
        float pixels = rayon * 16 / .9375F;
        for (int i = 0; i <= PAS_ANNEAU; i++) {
            float a = Mth.TWO_PI * i / PAS_ANNEAU;
            corps.point(d, membre, x + pixels * cos(a), y, pixels * sin(a), traceAnneau[i]);
        }
        d.ruban(traceAnneau, u -> .13F, u -> argb(ROUGE, .7F * force));
        d.ruban(traceAnneau, u -> .06F, u -> argb(ORANGE, .8F * force));
        d.ruban(traceAnneau, u -> .022F, u -> argb(BLANC, force));
    }

    // ------------------------------------------------------------------ ascension

    /** L'énergie se rassemble dans les poings serrés. */
    private void poings(float t) {
        float force = lin(t, 3.8F, 0, 4.4F, .8F, EXPLOSION, 1, EXPLOSION + .5F, .5F, 6, .25F, 7.4F, 0);
        if (force <= 0) {
            return;
        }
        for (int s = -1; s <= 1; s += 2) {
            corps.point(d, s < 0 ? Membre.BRAS_DROIT : Membre.BRAS_GAUCHE, s, 9.5F, 0, p);
            d.debut("lueur");
            d.lueur(p.x, p.y, p.z, .42F, argb(ROUGE, .8F * force));
            d.lueur(p.x, p.y, p.z, .26F, argb(ORANGE, .6F * force));
            d.fin();
            d.debutCouleur();
            for (int i = s < 0 ? 0 : 1; i < aspirees.size(); i += 2) {
                Etincelle e = aspirees.get(i);
                float k = (t - e.debut) / e.vie;
                if (k > 0 && k < 1) {
                    float r = .12F + e.portee * (1 - k * k);
                    d.pixel(p.x + r * e.direction.x, p.y + r * e.direction.y, p.z + r * e.direction.z, e.taille, 1, argb(e.rgb, lisse(k / .3F)));
                }
            }
            d.fin();
        }
    }

    private static float forceFlammes(float t) {
        return lin(t, EXPLOSION, 0, EXPLOSION + .1F, 1, 5.3F, .85F, 6.1F, .3F, 7.2F, .08F, 8.2F, 0);
    }

    /** Ampleur des flammes : elles jaillissent, puis se resserrent sur le corps. */
    private static float ampleurFlammes(float t) {
        return doux(t, EXPLOSION, .5F, EXPLOSION + .18F, 1.5F, 5.4F, 1.25F, 6.4F, .75F);
    }

    /** Aura de l'explosion : des langues rouges et orangées qui enveloppent tout le corps. */
    private void flammesCorps(float t) {
        float force = forceFlammes(t);
        if (force <= 0) {
            return;
        }
        d.debut("halo");
        for (int i = 0; i < flammesCorps.size(); i++) {
            flammeCorps(flammesCorps.get(i), t, argb(i % 4 == 0 ? ORANGE : ROUGE, .6F * force));
        }
        d.fin();
    }

    private void flammeCorps(Flamme f, float t, int couleur) {
        float ampleur = ampleurFlammes(t);
        float r = f.rayon * (.55F + .45F * ampleur);
        flamme(f, t, r * cos(f.angle), r * sin(f.angle), f.z, .45F, ampleur, couleur);
    }

    /**
     * Une langue d'énergie, depuis son pied.
     *
     * @param resserre part du chemin vers l'axe du corps parcourue à la pointe
     */
    private void flamme(Flamme f, float t, float x, float y, float z, float resserre, float ampleur, int couleur) {
        float k = fract(t * f.vitesse + f.phase);
        float vie = sin(Math.PI * k);
        float hauteur = f.hauteur * ampleur;
        for (int i = 0; i < PAS_FLAMME; i++) {
            float u = (float) i / (PAS_FLAMME - 1);
            float onde = .22F * hauteur * u * sin(5 * u - 6 * t + 6.28F * f.phase);
            float serre = 1 - resserre * u;
            traceFlamme[i].set(x * serre + onde * cos(f.angle + 1.6F), y * serre + onde * sin(f.angle + 1.6F),
                z + hauteur * (.45F * k + u * (.4F + .6F * k)));
        }
        d.ruban(traceFlamme, u -> f.largeur * ampleur * (1 - u) * (.35F + 2.2F * u), u -> (int) ((couleur >>> 24) * vie * lisse(u * 4)) << 24 | couleur & 0xFFFFFF);
    }

    /** Rougeoiement du sol sous le joueur. */
    private static float forceSol(float t) {
        return lin(t, .9F, 0, 1.8F, .3F, ONDE, .35F, ONDE + .1F, .7F, 4.2F, .4F, EXPLOSION, .5F, EXPLOSION + .1F, .8F, 6, .25F, 7.8F, 0);
    }

    private void lueurs(float t) {
        d.debut("lueur");
        nuages(t, false);
        plaqueAuSol(.045F, 2.2F, argb(ROUGE, forceSol(t)));
        if (!premierePersonne) {
            d.lueur(0, 0, 1, 2.1F, argb(ROUGE, lin(t, EXPLOSION, 0, EXPLOSION + .08F, .7F, 5.3F, .35F, 6.2F, .1F, 7.8F, 0)));
            d.lueur(0, 0, 1.1F, 1.2F, argb(ORANGE, lin(t, EXPLOSION, 0, EXPLOSION + .06F, .8F, EXPLOSION + .45F, 0)));
        }
        d.fin();
    }

    /** Traits de lumière qui jaillissent du corps à l'explosion. */
    private void jets(float t) {
        if (t < EXPLOSION || t > EXPLOSION + .8F) {
            return;
        }
        d.debut("halo");
        for (Jet j : jets) {
            float k = borne((t - EXPLOSION - j.retard) / .6F);
            float tete = .4F + j.portee * (1 - puis(1 - k, 3));
            float pied = Mth.lerp(lisse(k), .35F, tete);
            for (int i = 0; i < PAS_FLAMME; i++) {
                float r = Mth.lerp((float) i / (PAS_FLAMME - 1), pied, tete);
                traceFlamme[i].set(j.direction).mul(r).add(0, 0, 1);
            }
            float force = lisse(k / .1F) * (1 - lisse((k - .4F) / .6F)) * recul(traceFlamme[2].x, traceFlamme[2].y, traceFlamme[2].z);
            d.ruban(traceFlamme, u -> j.largeur * (1.1F - u), u -> argb(melange(OR, ROUGE, u * 1.6F), .8F * force * lisse(u * 5)));
        }
        d.fin();
    }

    private void etincelles(float t) {
        if (t < EXPLOSION || t > EXPLOSION + 1.6F) {
            return;
        }
        d.debutCouleur();
        for (Etincelle e : etincelles) {
            float k = (t - e.debut) / e.vie;
            if (k <= 0 || k >= 1) {
                continue;
            }
            float r = .3F + e.portee * (1 - puis(1 - k, 2.4F));
            float x = r * e.direction.x;
            float y = r * e.direction.y;
            float z = Math.max(.05F, 1 + r * e.direction.z - .8F * k * k);
            d.pixel(x, y, z, e.taille * (1 - .5F * k), 1, argb(e.rgb, lisse(k / .05F) * (1 - lisse((k - .45F) / .55F)) * recul(x, y, z)));
        }
        d.fin();
    }

    /** Quelques particules dorées, seules restantes quand l'aura s'éteint. */
    private void paillettes(float t) {
        if (t < 5) {
            return;
        }
        for (int passe = 0; passe < 2; passe++) {
            boolean halo = passe == 0;
            if (halo) {
                d.debut("lueur");
            } else {
                Dessin.translucide();
                d.debutCouleur();
            }
            for (Paillette s : paillettes) {
                float k = (t - s.debut) / s.vie;
                if (k <= 0 || k >= 1) {
                    continue;
                }
                float a = s.angle + .5F * k;
                float x = s.rayon * cos(a);
                float y = s.rayon * sin(a);
                float z = s.z + .55F * k;
                float force = lisse(k / .25F) * (1 - lisse((k - .6F) / .4F)) * recul(x, y, z);
                if (halo) {
                    d.lueur(x, y, z, s.taille * 4, argb(OR, .55F * force));
                } else {
                    d.pixel(x, y, z, s.taille, 1, argb(0xFFD873, force));
                }
            }
            d.fin();
        }
        Dessin.additif();
    }

    // ------------------------------------------------------------------ silhouette

    /** Silhouette musculeuse qui se dresse derrière le joueur, bras écartés du torse. */
    private void colosse(float t) {
        float force = lin(t, 4.75F, 0, 5.05F, 1, 5.6F, .9F, 6.5F, 0);
        if (force <= 0) {
            return;
        }
        PlayerModel<?> m = corps.modele;
        ModelPart[] pieces = {m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
        PartPose[] poses = new PartPose[pieces.length];
        for (int i = 0; i < pieces.length; i++) {
            poses[i] = pieces[i].storePose();
        }
        Vector3f place = new Vector3f(0, 1, Mth.lerp(lisse((t - 4.75F) / .6F), -.2F, .35F));

        m.rightArm.setPos(-7, m.rightArm.y, m.rightArm.z);
        m.leftArm.setPos(7, m.leftArm.y, m.leftArm.z);
        m.rightArm.zRot = .3F;
        m.leftArm.zRot = -.3F;
        etirer(m.rightLeg, 1.2F, 1, 1.25F);
        etirer(m.leftLeg, 1.2F, 1, 1.25F);
        volumes(m, 1.12F, 1, 1.35F);
        fantome(place, force);
        // seconde passe : cage thoracique et épaules plus larges que la taille et les bras
        montrer(pieces, false);
        m.body.visible = true;
        m.rightArm.visible = true;
        m.leftArm.visible = true;
        volumes(m, 1.5F, .52F, 1.75F);
        fantome(place, .7F * force);
        montrer(pieces, true);

        volumes(m, 1.3F, 1, 1.45F);
        d.debut("halo");
        for (Muscle muscle : muscles) {
            if (suivre(muscle, ECHELLE_COLOSSE, place)) {
                d.ruban(traceMuscle, u -> .05F * (.4F + .6F * sin(Math.PI * u)), u -> argb(OR, .7F * force));
            }
        }
        d.fin();
        for (int i = 0; i < pieces.length; i++) {
            pieces[i].loadPose(poses[i]);
            etirer(pieces[i], 1, 1, 1);
        }
        Corps.habiller(m);
    }

    private void fantome(Vector3f place, float force) {
        Dessin.absorbant();
        corps.silhouette(d, place, ECHELLE_COLOSSE, false, Dessin.ombre(SANG, .5F * force));
        Dessin.additif();
        corps.silhouette(d, place, ECHELLE_COLOSSE, false, argb(ROUGE, .8F * force));
    }

    /** Largeur et hauteur du torse ; les bras prennent la même hauteur. */
    private static void volumes(PlayerModel<?> m, float torse, float hauteur, float bras) {
        etirer(m.body, torse, hauteur, 1.4F);
        etirer(m.rightArm, bras, hauteur, bras);
        etirer(m.leftArm, bras, hauteur, bras);
    }

    private static void etirer(ModelPart piece, float x, float y, float z) {
        piece.xScale = x;
        piece.yScale = y;
        piece.zScale = z;
    }

    private static void montrer(ModelPart[] pieces, boolean visible) {
        for (ModelPart piece : pieces) {
            piece.visible = visible;
        }
    }
}
