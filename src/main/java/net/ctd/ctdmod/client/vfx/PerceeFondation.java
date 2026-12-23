package net.ctd.ctdmod.client.vfx;

import static net.ctd.ctdmod.client.vfx.Courbe.borne;
import static net.ctd.ctdmod.client.vfx.Courbe.cos;
import static net.ctd.ctdmod.client.vfx.Courbe.doux;
import static net.ctd.ctdmod.client.vfx.Courbe.lin;
import static net.ctd.ctdmod.client.vfx.Courbe.lisse;
import static net.ctd.ctdmod.client.vfx.Courbe.puis;
import static net.ctd.ctdmod.client.vfx.Courbe.sin;
import static net.ctd.ctdmod.client.vfx.Dessin.argb;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Transition vers le royaume 4 : Foundation Establishment. Un plan de jade se trace au sol, huit piliers en sortent,
 * puis leurs blocs glissent sous les pieds du joueur et s'emboîtent en un socle octogonal à trois degrés. Au
 * verrouillage, une colonne de lumière, des éclats de pierre et des épées de lumière s'élèvent.
 * <p>
 * Les blocs sont les mêmes du pilier au socle : chacun passe d'un pavé à un secteur d'octogone, coin par coin.
 */
final class PerceeFondation extends Percee {

    private static final int PIERRE_SOMBRE = 0x3E4642;
    private static final int PIERRE = 0x6B756E;
    private static final int PIERRE_CLAIRE = 0x9AA59C;
    private static final int JADE_SOMBRE = 0x2F7D5B;
    private static final int JADE = 0x5FC08A;
    private static final int JADE_PALE = 0xB6F2CE;
    private static final int IVOIRE = 0xF3F7E6;
    /** Fond sombre sous les lumières vues sur le ciel : sans lui, le bleu du jour les rendrait turquoise. */
    private static final int CONTRE_CIEL = 0x10301C;

    private static final float DUREE = 6.8F;
    private static final float DEBUT_PILIERS = 1;
    private static final float INTERVALLE_PILIERS = .19F;
    private static final float SORTIE_PILIER = .5F;
    private static final float RUPTURE = 3.25F;
    /** Les blocs d'un pilier partent l'un après l'autre, du bas vers le haut : le reste descend d'un cran. */
    private static final float INTERVALLE_BLOCS = .1F;
    private static final float GLISSADE = .6F;
    private static final float VERROU = 4.7F;
    private static final float DEBUT_EFFACEMENT = 5.7F;

    private static final int NB_PILIERS = 8;
    private static final float RAYON_PILIERS = 3;
    /** Un joueur qui regarde devant lui voit monter le premier et le dernier pilier, de part et d'autre du centre. */
    private static final float ANGLE_PREMIER = -Mth.HALF_PI + Mth.PI / NB_PILIERS;
    private static final float DEMI_SECTEUR = Mth.PI / NB_PILIERS;
    /** Hauteur et demi-largeur des blocs d'un pilier, du bas vers le haut. */
    private static final float[] ASSISES = {.34F, .38F, .38F, .22F, .22F, .62F, .3F};
    private static final float[] DEMI_LARGEURS = {.38F, .29F, .28F, .33F, .33F, .27F, .37F};
    private static final float HAUTEUR_PILIER = 2.46F;
    /** Degrés du socle, du centre vers le bord : rayon aux sommets de l'octogone et hauteur. */
    private static final float[] RAYONS_DEGRES = {.75F, 1.35F, 2, 2.65F};
    private static final float[] HAUTEURS_DEGRES = {.24F, .24F, .16F, .08F};
    private static final float SURVOL = .06F;
    private static final float ARETE = .03F;

    /** Coins de chaque face d'un bloc : quatre côtés, dessus, dessous. */
    private static final int[][] FACES = {{0, 1, 5, 4}, {1, 2, 6, 5}, {2, 3, 7, 6}, {3, 0, 4, 7}, {4, 5, 6, 7}, {0, 1, 2, 3}};
    private static final int NB_COTES = 4;

    private static final int NB_POUSSIERES = 5;
    private static final int COTES_POUSSIERE = 8;
    private static final int NB_DEBRIS = 32;
    private static final int NB_ECLATS = 34;
    private static final float GRAVITE = 8;
    private static final int COTES_CERCLE = 40;
    private static final float DUREE_EPEE = 1.35F;

    private static final Map<Integer, Son> SONS = Map.of(
        2, new Son(SoundEvents.AMETHYST_BLOCK_RESONATE, .7F, .7F),
        20, new Son(SoundEvents.PISTON_EXTEND, .5F, .5F),
        38, new Son(SoundEvents.GRINDSTONE_USE, .4F, .5F),
        65, new Son(SoundEvents.DECORATED_POT_SHATTER, .8F, .5F),
        94, new Son(SoundEvents.END_PORTAL_FRAME_FILL, 1, .6F),
        97, new Son(SoundEvents.BEACON_ACTIVATE, .6F, 1.3F));

    /**
     * Un bloc de pilier et sa place dans le socle ({@code cible}). Les coins 0 à 3 font le tour du dessous, les coins
     * 4 à 7 celui du dessus. {@code tons} donne l'éclat de la pierre à chaque coin.
     */
    private record Bloc(int pilier, int rang, float depart, float lacet, float ecart, float[] tons, Vector3f[] cible,
                        Vector3f[] coins) {
    }

    private record Segment(float x0, float y0, float x1, float y1, float debut, float duree) {
    }

    private record Poussiere(float x, float y, float debut, float vie, float derive, float montee, float rayon) {
    }

    /** Petit cube de pierre qui tourne sur lui-même, projeté puis attiré vers le sol selon {@code poids}. */
    private record Eclat(float debut, float vie, Vector3f depart, Vector3f vitesse, float poids, float taille,
                         float rotation, float phase, int rgb) {
    }

    private record Epee(float angle, float rayon, float debut, float hauteur) {
    }

    private final List<Bloc> blocs = new ArrayList<>();
    /** Écart latéral de la veine de chaque face de pilier, à chaque demi-bloc. */
    private final float[][] veines = new float[NB_PILIERS * NB_COTES][2 * ASSISES.length + 1];
    private final List<Segment> plan = new ArrayList<>();
    private final List<Poussiere> poussieres = new ArrayList<>();
    private final List<Eclat> eclats = new ArrayList<>();
    private final List<Epee> epees = new ArrayList<>();

    private final float[] opacites = new float[NB_PILIERS * ASSISES.length];
    private final Vector3f[] cube = points(8);
    private final Vector3f[] colonne = points(9);
    private final Vector3f milieu = new Vector3f();
    private final Vector3f milieuFace = new Vector3f();
    private final Vector3f normale = new Vector3f();
    private final Vector3f u = new Vector3f();
    private final Vector3f v = new Vector3f();
    private final Vector3f p = new Vector3f();
    /** Lumière du lieu, de 0 à 1 : la pierre n'éclaire pas la nuit, contrairement au jade. */
    private float clarte = 1;

    PerceeFondation(Player joueur, long graine) {
        super(joueur, graine);
        preparerPlan();
        preparerBlocs();
        preparerPoussieres();
        preparerEclats();
        for (int k = 0; k < NB_PILIERS; k++) {
            float cote = k % 2 == 0 ? .07F : -.07F;
            epees.add(new Epee(anglePilier(k) + cote, 1.95F, VERROU + .08F + entre(0, .28F), entre(2.3F, 2.9F)));
        }
    }

    private static Vector3f[] points(int n) {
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
    int voile(float t) {
        return argb(JADE_PALE, lin(t, VERROU - .03F, 0, VERROU + .05F, .1F, VERROU + .5F, 0));
    }

    @Override
    float secousse(float t) {
        float s = lin(t, RUPTURE - .02F, 0, RUPTURE + .05F, .2F, VERROU - .2F, .05F, VERROU - .02F, .05F, VERROU + .04F, .45F, VERROU + .5F, 0);
        for (int k = 0; k < NB_PILIERS; k++) {
            float debut = debutPilier(k);
            s = Math.max(s, lin(t, debut, 0, debut + .08F, .14F, debut + .35F, 0));
        }
        return s;
    }

    private static float anglePilier(int k) {
        return ANGLE_PREMIER + Mth.TWO_PI * k / NB_PILIERS;
    }

    private static float debutPilier(int k) {
        return DEBUT_PILIERS + INTERVALLE_PILIERS * k;
    }

    // ------------------------------------------------------------------ préparation

    /** Octogone des piliers, deux carrés croisés, octogone central et rayons. */
    private void preparerPlan() {
        for (int k = 0; k < NB_PILIERS; k++) {
            float a = anglePilier(k);
            segment(RAYON_PILIERS, a, RAYON_PILIERS, a + 2 * DEMI_SECTEUR, .25F + .06F * k, .3F);
            segment(RAYON_PILIERS, a, RAYON_PILIERS, a + 4 * DEMI_SECTEUR, .5F + .04F * k, .45F);
            segment(RAYONS_DEGRES[1], a, RAYONS_DEGRES[1], a + 2 * DEMI_SECTEUR, .05F + .03F * k, .25F);
        }
    }

    private void segment(float r0, float a0, float r1, float a1, float debut, float duree) {
        plan.add(new Segment(r0 * cos(a0), r0 * sin(a0), r1 * cos(a1), r1 * sin(a1), debut, duree));
    }

    private void preparerBlocs() {
        for (int k = 0; k < NB_PILIERS; k++) {
            float retard = entre(0, .1F);
            for (int rang = 0; rang < ASSISES.length; rang++) {
                float[] tons = new float[8];
                float ton = entre(.9F, 1.1F);
                for (int i = 0; i < tons.length; i++) {
                    tons[i] = ton * entre(.9F, 1.1F);
                }
                blocs.add(new Bloc(k, rang, RUPTURE + .15F + retard + INTERVALLE_BLOCS * rang, entre(-.16F, .16F),
                    entre(-.05F, .05F), tons, cible(k, rang), points(8)));
            }
            for (int cote = 0; cote < NB_COTES; cote++) {
                float[] veine = veines[k * NB_COTES + cote];
                for (int i = 0; i < veine.length; i++) {
                    veine[i] = (i % 2 == 0 ? .12F : -.12F) * entre(.2F, 1.3F);
                }
            }
        }
    }

    /**
     * Place d'un bloc dans le socle : le premier est un quartier du centre, les suivants forment par paires les deux
     * moitiés d'un secteur, degré après degré.
     */
    private static Vector3f[] cible(int k, int rang) {
        float a = anglePilier(k);
        int degre = (rang + 1) / 2;
        float haut = HAUTEURS_DEGRES[degre];
        Vector3f[] coins = points(8);
        if (rang == 0) {
            sommet(coins, 0, 0, a, haut);
            sommet(coins, 1, RAYONS_DEGRES[0] * cos(DEMI_SECTEUR), a + DEMI_SECTEUR, haut);
            sommet(coins, 2, RAYONS_DEGRES[0], a, haut);
            sommet(coins, 3, RAYONS_DEGRES[0] * cos(DEMI_SECTEUR), a - DEMI_SECTEUR, haut);
            return coins;
        }
        float dedans = RAYONS_DEGRES[degre - 1];
        float dehors = RAYONS_DEGRES[degre];
        float a0 = rang % 2 == 0 ? a : a - DEMI_SECTEUR;
        float a1 = a0 + DEMI_SECTEUR;
        float f0 = rang % 2 == 0 ? 1 : cos(DEMI_SECTEUR);
        float f1 = rang % 2 == 0 ? cos(DEMI_SECTEUR) : 1;
        sommet(coins, 0, dedans * f0, a0, haut);
        sommet(coins, 1, dedans * f1, a1, haut);
        sommet(coins, 2, dehors * f1, a1, haut);
        sommet(coins, 3, dehors * f0, a0, haut);
        return coins;
    }

    private static void sommet(Vector3f[] coins, int i, float r, float a, float haut) {
        coins[i].set(r * cos(a), r * sin(a), 0);
        coins[i + 4].set(r * cos(a), r * sin(a), haut);
    }

    private void preparerPoussieres() {
        for (int k = 0; k < NB_PILIERS; k++) {
            for (int i = 0; i < NB_POUSSIERES; i++) {
                float a = Mth.TWO_PI * (i + entre(0, .8F)) / NB_POUSSIERES;
                poussiere(anglePilier(k), RAYON_PILIERS, .4F * cos(a), .4F * sin(a), debutPilier(k) + entre(0, .15F));
            }
            for (int i = 0; i < 2; i++) {
                float a = anglePilier(k) + DEMI_SECTEUR * (i + entre(-.3F, .3F));
                poussiere(a, 2.75F, 0, 0, RUPTURE + entre(.1F, .6F));
                poussiere(a, 2.8F, 0, 0, VERROU + entre(0, .08F));
            }
        }
    }

    private void poussiere(float a, float r, float dx, float dy, float debut) {
        poussieres.add(new Poussiere(r * cos(a) + dx, r * sin(a) + dy, debut, entre(.7F, 1.1F), entre(.15F, .4F),
            entre(.15F, .45F), entre(.45F, .8F)));
    }

    private void preparerEclats() {
        int[] teintes = {PIERRE_SOMBRE, PIERRE, PIERRE_CLAIRE, JADE};
        for (int i = 0; i < NB_DEBRIS; i++) {
            float a = anglePilier(i);
            float fuite = a + entre(-1.2F, 1.2F);
            float vitesse = entre(.5F, 1.8F);
            eclats.add(new Eclat(RUPTURE + entre(0, .2F), entre(.6F, .9F),
                new Vector3f((RAYON_PILIERS + .3F) * cos(a), (RAYON_PILIERS + .3F) * sin(a), entre(.6F, 2.4F)),
                new Vector3f(vitesse * cos(fuite), vitesse * sin(fuite), entre(.3F, 1.8F)), GRAVITE, entre(.035F, .075F),
                entre(-9, 9), entre(0, Mth.TWO_PI), teintes[i % teintes.length]));
        }
        for (int i = 0; i < NB_ECLATS; i++) {
            float a = Mth.TWO_PI * (i + entre(-.3F, .3F)) / NB_ECLATS;
            float r = entre(2, 3.1F);
            eclats.add(new Eclat(VERROU + entre(0, .3F), entre(1.1F, 1.6F), new Vector3f(r * cos(a), r * sin(a), .02F),
                new Vector3f(0, 0, entre(2, 3.8F)), entre(1.2F, 2), entre(.03F, .075F), entre(-4, 4), entre(0, Mth.TWO_PI),
                teintes[i % teintes.length]));
        }
    }

    // ------------------------------------------------------------------ monde

    @Override
    void tick(int tick) {
        float lieu = clarteDuLieu();
        clarte = tick == 0 ? lieu : Mth.lerp(.2F, clarte, lieu);
        if (d == null) {
            return;
        }
        float t = tick / 20F;
        for (int k = 0; k < NB_PILIERS; k++) {
            if (t >= debutPilier(k) && t < debutPilier(k) + SORTIE_PILIER * .7F) {
                projeter(4, anglePilier(k), .15F, RAYON_PILIERS, .45F);
            }
        }
        if (t >= VERROU && t < VERROU + .1F) {
            projeter(20, 0, Mth.PI, RAYONS_DEGRES[3], .1F);
        }
    }

    private float clarteDuLieu() {
        if (!(joueur.level() instanceof ClientLevel monde)) {
            return 1;
        }
        BlockPos tete = BlockPos.containing(joueur.getEyePosition());
        float ciel = monde.getBrightness(LightLayer.SKY, tete) / 15F * monde.getSkyDarken(1);
        return Mth.lerp(Math.max(ciel, monde.getBrightness(LightLayer.BLOCK, tete) / 15F), .32F, 1);
    }

    /** Miettes du sol projetées vers le haut, autour de l'angle et du rayon donnés. */
    private void projeter(int nombre, float angle, float ouverture, float rayon, float epaisseur) {
        BlockState sol = joueur.level().getBlockState(joueur.getOnPos());
        if (sol.getRenderShape() == RenderShape.INVISIBLE) {
            sol = Blocks.STONE.defaultBlockState();
        }
        BlockParticleOption miettes = new BlockParticleOption(ParticleTypes.BLOCK, sol);
        for (int i = 0; i < nombre; i++) {
            float a = angle + entre(-ouverture, ouverture);
            float r = rayon + entre(-epaisseur, epaisseur);
            Vec3 lieu = d.monde(joueur.position(), r * cos(a), r * sin(a), .1F);
            joueur.level().addParticle(miettes, lieu.x, lieu.y, lieu.z, entre(-.06F, .06F), entre(.08F, .22F), entre(-.06F, .06F));
        }
    }

    // ------------------------------------------------------------------ rendu

    @Override
    void dessiner(float t) {
        for (int i = 0; i < blocs.size(); i++) {
            opacites[i] = placer(blocs.get(i), t);
        }

        Dessin.translucide();
        RenderSystem.depthMask(true);
        d.debutCouleur();
        volumes(t, false);
        volumes(t, true);
        eclats(t);
        d.fin();
        RenderSystem.depthMask(false);

        Dessin.absorbant();
        d.debut("halo");
        plan(t, true);
        linteaux(t, true);
        colonne(t, true);
        d.fin();
        Dessin.translucide();
        d.debutCouleur();
        poussieres(t);
        epees(t);
        d.fin();

        Dessin.additif();
        d.debut("halo");
        plan(t, false);
        veines(t);
        linteaux(t, false);
        joints(t);
        colonne(t, false);
        d.fin();
        lueurs(t);
    }

    private static int melange(int a, int b, float part) {
        return FastColor.ARGB32.lerp(borne(part), a, b);
    }

    private static int nuance(int rgb, float ton) {
        return Math.min(255, (int) ((rgb >> 16 & 0xFF) * ton)) << 16 | Math.min(255, (int) ((rgb >> 8 & 0xFF) * ton)) << 8
            | Math.min(255, (int) ((rgb & 0xFF) * ton));
    }

    /** Efface ce qui passe tout près de la caméra : de 0 (collé) à 1. */
    private float recul(float x, float y, float z) {
        return lisse((d.camera.distance(x, y, z) - .7F) / .6F);
    }

    // ---- blocs

    private static float glissement(Bloc b, float t) {
        return lisse((t - b.depart) / GLISSADE);
    }

    /** Présence du socle : il s'enfonce et s'efface. */
    private static float presence(float t) {
        return 1 - lisse((t - DEBUT_EFFACEMENT) / (DUREE - DEBUT_EFFACEMENT - .1F));
    }

    /**
     * Calcule les coins d'un bloc à l'instant {@code t}, entre sa place dans le pilier et celle dans le socle.
     *
     * @return l'opacité du bloc
     */
    private float placer(Bloc b, float t) {
        float e = glissement(b, t);
        float choc = lisse((t - RUPTURE) / .12F) * (1 - e);
        float sortie = 1 - puis(1 - borne((t - debutPilier(b.pilier)) / SORTIE_PILIER), 3);
        float bas = -(HAUTEUR_PILIER + .1F) * (1 - sortie);
        for (int i = 0; i < b.rang; i++) {
            bas += ASSISES[i] * (1 - lisse((t - b.depart + INTERVALLE_BLOCS * (b.rang - i) - .08F) / .25F));
        }
        float leve = SURVOL * lisse(e * 3) * (1 - lisse((t - VERROU + .06F) / .06F)) - .3F * (1 - presence(t));
        float a = anglePilier(b.pilier);
        float lacet = a + b.lacet * choc;
        float demi = DEMI_LARGEURS[b.rang];
        milieu.zero();
        for (int i = 0; i < 8; i++) {
            float radial = i % 4 < 2 ? -demi : demi;
            float lateral = i % 4 == 0 || i % 4 == 3 ? -demi : demi;
            float x = RAYON_PILIERS * cos(a) - b.ecart * choc * sin(a) + radial * cos(lacet) - lateral * sin(lacet);
            float y = RAYON_PILIERS * sin(a) + b.ecart * choc * cos(a) + radial * sin(lacet) + lateral * cos(lacet);
            Vector3f c = b.coins[i].set(x, y, i < 4 ? bas : bas + ASSISES[b.rang]).lerp(b.cible[i], e);
            c.z += leve;
            milieu.add(c);
        }
        milieu.div(8);
        return sortie <= 0 ? 0 : presence(t) * recul(milieu.x, milieu.y, milieu.z);
    }

    /**
     * Prépare une face : son milieu et sa normale vers l'extérieur.
     *
     * @return {@code false} si elle tourne le dos à la caméra
     */
    private boolean orienter(Vector3f[] coins, int[] face) {
        milieu.set(coins[0]).add(coins[6]).mul(.5F);
        Vector3f a = coins[face[0]];
        Vector3f c = coins[face[2]];
        milieuFace.set(a).add(coins[face[1]]).add(c).add(coins[face[3]]).mul(.25F);
        u.set(c).sub(a);
        v.set(coins[face[3]]).sub(coins[face[1]]);
        u.cross(v, normale);
        if (normale.lengthSquared() < 1e-12F) {
            return false;
        }
        normale.normalize();
        if (p.set(milieuFace).sub(milieu).dot(normale) < 0) {
            normale.negate();
        }
        return p.set(d.camera).sub(milieuFace).dot(normale) > 0;
    }

    /** Lumière venue de la gauche, de l'avant et du haut. */
    private float eclairage() {
        return clarte * (.8F + .32F * Math.max(-.2F, normale.x * .45F - normale.y * .5F + normale.z * .74F));
    }

    /** Point d'une face en coordonnées (0 à 1), décalé vers l'extérieur de {@code relief}. */
    private Vector3f surFace(Vector3f[] coins, int[] face, float fu, float fv, float relief) {
        u.set(coins[face[0]]).lerp(coins[face[1]], fu);
        v.set(coins[face[3]]).lerp(coins[face[2]], fu);
        return p.set(u).lerp(v, fv).add(normale.x * relief, normale.y * relief, normale.z * relief);
    }

    /** Les blocs estompés passent après les autres : ils écrivent aussi la profondeur et les masqueraient. */
    private void volumes(float t, boolean estompes) {
        float allumage = lin(t, VERROU - .04F, 0, VERROU + .04F, 1, VERROU + .6F, .75F, DUREE, .4F);
        for (int i = 0; i < blocs.size(); i++) {
            float alpha = opacites[i];
            if (alpha > .01F && alpha < .995F == estompes) {
                bloc(blocs.get(i), glissement(blocs.get(i), t), allumage, alpha);
            }
        }
    }

    private void bloc(Bloc b, float e, float allumage, float alpha) {
        boolean jade = b.rang == 3 || b.rang == 4;
        int corps = jade ? JADE_SOMBRE : b.rang == 0 || b.rang == 6 ? PIERRE_CLAIRE : PIERRE;
        int arete = jade ? JADE : PIERRE_CLAIRE;
        for (int f = 0; f < FACES.length; f++) {
            int[] face = FACES[f];
            if (!orienter(b.coins, face)) {
                continue;
            }
            float lumiere = eclairage();
            int bord = argb(melange(nuance(arete, lumiere * 1.12F), nuance(PIERRE_SOMBRE, lumiere), e), alpha);
            int cBord = argb(melange(bord, JADE_PALE, allumage), alpha);
            for (int coin : face) {
                d.point(b.coins[coin], cBord);
            }
            float mu = ARETE / Math.max(.1F, b.coins[face[0]].distance(b.coins[face[1]]));
            float mv = ARETE / Math.max(.1F, b.coins[face[1]].distance(b.coins[face[2]]));
            for (int i = 0; i < 4; i++) {
                float bas = f < NB_COTES && i < 2 ? .8F : 1;
                float fu = i == 0 || i == 3 ? Math.min(mu, .4F) : 1 - Math.min(mu, .4F);
                float fv = i < 2 ? Math.min(mv, .4F) : 1 - Math.min(mv, .4F);
                d.point(surFace(b.coins, face, fu, fv, .005F), argb(nuance(corps, lumiere * bas * b.tons[face[i]]), alpha));
            }
        }
    }

    /** Veines de jade lumineuses, continues d'un bloc à l'autre tant que le pilier est debout. */
    private void veines(float t) {
        for (int i = 0; i < blocs.size(); i++) {
            Bloc b = blocs.get(i);
            float montee = lisse((t - debutPilier(b.pilier) - .25F - .07F * b.rang) / .35F);
            float pouls = .75F + .25F * sin(5 * t - .9F * b.rang) + .5F * lin(t, RUPTURE - .3F, 0, RUPTURE, 1, RUPTURE + .3F, 0);
            float force = opacites[i] * montee * pouls * (1 - lisse(glissement(b, t) * 1.6F));
            if (force <= .01F) {
                continue;
            }
            for (int cote = 0; cote < NB_COTES; cote++) {
                if (orienter(b.coins, FACES[cote])) {
                    veine(b, cote, .13F, argb(JADE, .75F * force));
                    veine(b, cote, .045F, argb(JADE_PALE, force));
                }
            }
        }
    }

    private void veine(Bloc b, int cote, float largeur, int couleur) {
        float[] trace = veines[b.pilier * NB_COTES + cote];
        float cadre = 1 / (2 * DEMI_LARGEURS[b.rang]);
        for (int i = 0; i < 2; i++) {
            float bas = .5F + trace[2 * b.rang + i] * cadre;
            float haut = .5F + trace[2 * b.rang + i + 1] * cadre;
            float l = largeur * cadre;
            pointVeine(b, cote, bas - l, i * .5F, 0, couleur);
            pointVeine(b, cote, bas + l, i * .5F, 1, couleur);
            pointVeine(b, cote, haut + l, (i + 1) * .5F, 1, couleur);
            pointVeine(b, cote, haut - l, (i + 1) * .5F, 0, couleur);
        }
    }

    private void pointVeine(Bloc b, int cote, float fu, float fv, float texture, int couleur) {
        surFace(b.coins, FACES[cote], fu, fv, .012F);
        d.point(p.x, p.y, p.z, texture, .5F, couleur);
    }

    // ---- lignes de lumière

    /** Bande plate au sol, avec le dégradé de « halo » dans la largeur. */
    private void bande(float x0, float y0, float x1, float y1, float z, float largeur, int c) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float l = largeur / Math.max(1e-4F, Mth.sqrt(dx * dx + dy * dy));
        d.point(x0 + dy * l, y0 - dx * l, z, 0, .5F, c);
        d.point(x1 + dy * l, y1 - dx * l, z, 0, .5F, c);
        d.point(x1 - dy * l, y1 + dx * l, z, 1, .5F, c);
        d.point(x0 - dy * l, y0 + dx * l, z, 1, .5F, c);
    }

    private void bandeDuPlan(float x0, float y0, float x1, float y1, float force, boolean corps) {
        if (corps) {
            bande(x0, y0, x1, y1, .025F, .13F, Dessin.ombre(PIERRE_SOMBRE, .7F * force));
        } else {
            bande(x0, y0, x1, y1, .03F, .11F, argb(JADE, .8F * force));
            bande(x0, y0, x1, y1, .035F, .035F, argb(JADE_PALE, force));
        }
    }

    private static float forcePlan(float t) {
        return lin(t, 0, 0, .15F, 1, 1.2F, 1, 2.6F, .65F, RUPTURE, .9F, VERROU, 0);
    }

    private void plan(float t, boolean corps) {
        float force = forcePlan(t);
        if (force <= 0) {
            return;
        }
        for (Segment s : plan) {
            float progres = lisse((t - s.debut) / s.duree);
            if (progres > 0) {
                bandeDuPlan(s.x0, s.y0, Mth.lerp(progres, s.x0, s.x1), Mth.lerp(progres, s.y0, s.y1), force, corps);
            }
        }
        float tour = lisse(t / .85F) * COTES_CERCLE;
        for (int i = 0; i < tour; i++) {
            float a0 = ANGLE_PREMIER + Mth.TWO_PI * i / COTES_CERCLE;
            float a1 = ANGLE_PREMIER + Mth.TWO_PI * Math.min(i + 1, tour) / COTES_CERCLE;
            float r = RAYON_PILIERS + .55F;
            bandeDuPlan(r * cos(a0), r * sin(a0), r * cos(a1), r * sin(a1), force, corps);
        }
    }

    private void octogone(float r, float z, float largeur, int c) {
        for (int k = 0; k < NB_PILIERS; k++) {
            float a0 = anglePilier(k);
            float a1 = a0 + 2 * DEMI_SECTEUR;
            bande(r * cos(a0), r * sin(a0), r * cos(a1), r * sin(a1), z, largeur, c);
        }
    }

    /** Linteaux de lumière qui relient les chapiteaux, une fois les huit piliers debout. */
    private void linteaux(float t, boolean corps) {
        float force = lin(t, 2.75F, 0, 3.05F, .9F, RUPTURE, 1, RUPTURE + .18F, 0);
        if (force <= 0) {
            return;
        }
        float progres = lisse((t - 2.7F) / .4F);
        float z = HAUTEUR_PILIER - .15F;
        for (int k = 0; k < NB_PILIERS; k++) {
            float a0 = anglePilier(k);
            float x0 = RAYON_PILIERS * cos(a0);
            float y0 = RAYON_PILIERS * sin(a0);
            float x1 = Mth.lerp(progres, x0, RAYON_PILIERS * cos(a0 + 2 * DEMI_SECTEUR));
            float y1 = Mth.lerp(progres, y0, RAYON_PILIERS * sin(a0 + 2 * DEMI_SECTEUR));
            float f = force * recul((x0 + x1) / 2, (y0 + y1) / 2, z);
            if (corps) {
                bandeDebout(x0, y0, x1, y1, z, .1F, Dessin.ombre(CONTRE_CIEL, f));
            } else {
                bandeDebout(x0, y0, x1, y1, z, .1F, argb(JADE, .7F * f));
                bandeDebout(x0, y0, x1, y1, z, .03F, argb(JADE_PALE, .5F * f));
            }
        }
    }

    private void bandeDebout(float x0, float y0, float x1, float y1, float z, float largeur, int c) {
        d.point(x0, y0, z - largeur, 0, .5F, c);
        d.point(x1, y1, z - largeur, 0, .5F, c);
        d.point(x1, y1, z + largeur, 1, .5F, c);
        d.point(x0, y0, z + largeur, 1, .5F, c);
    }

    private static float forceJoints(float t) {
        return lin(t, VERROU - .04F, 0, VERROU + .04F, 1, VERROU + .5F, .6F, DEBUT_EFFACEMENT, .5F, DUREE - .3F, 0);
    }

    /** Joints du socle, et octogone de lumière chassé vers le cercle au moment du choc. */
    private void joints(float t) {
        float force = forceJoints(t);
        if (force <= 0) {
            return;
        }
        float enfonce = .3F * (1 - presence(t)) - .012F;
        for (int i = 1; i < RAYONS_DEGRES.length; i++) {
            octogone(RAYONS_DEGRES[i], HAUTEURS_DEGRES[i] - enfonce, .12F, argb(JADE, .8F * force));
            for (int k = 0; k < 2 * NB_PILIERS; k++) {
                float a = ANGLE_PREMIER + DEMI_SECTEUR * k;
                float f = k % 2 == 0 ? 1 : cos(DEMI_SECTEUR);
                float r0 = RAYONS_DEGRES[i - 1] * f;
                float r1 = RAYONS_DEGRES[i] * f;
                bande(r0 * cos(a), r0 * sin(a), r1 * cos(a), r1 * sin(a), HAUTEURS_DEGRES[i] - enfonce, .07F, argb(JADE, .7F * force));
            }
        }
        float fuite = borne((t - VERROU) / .45F);
        float choc = lin(t, VERROU, 0, VERROU + .04F, 1, VERROU + .45F, 0);
        octogone(Mth.lerp(1 - puis(1 - fuite, 2), RAYONS_DEGRES[3], RAYON_PILIERS + .5F), .04F, .16F, argb(JADE_PALE, choc));
    }

    /** Fine colonne de lumière, invisible pour une caméra placée dans son axe. */
    private void colonne(float t, boolean corps) {
        float ecart = lisse(Mth.sqrt(d.camera.x * d.camera.x + d.camera.y * d.camera.y) - .8F);
        float force = ecart * lin(t, VERROU, 0, VERROU + .08F, 1, VERROU + .6F, .8F, VERROU + 1.4F, 0);
        if (force <= 0) {
            return;
        }
        float bas = HAUTEURS_DEGRES[0] + 1.2F * lisse((t - VERROU - .5F) / .9F);
        float haut = .3F + 7 * (1 - puis(1 - borne((t - VERROU) / .55F), 3));
        for (int i = 0; i < colonne.length; i++) {
            colonne[i].set(0, 0, Mth.lerp(i / (colonne.length - 1F), Math.min(bas, haut), haut));
        }
        float largeur = lin(t, VERROU, .5F, VERROU + .3F, .34F, VERROU + 1.4F, .12F);
        if (corps) {
            d.ruban(colonne, k -> largeur, k -> Dessin.ombre(CONTRE_CIEL, force * (1 - k)));
            return;
        }
        d.ruban(colonne, k -> largeur, k -> argb(JADE, .75F * force * puis(1 - k, .8F)));
        d.ruban(colonne, k -> largeur * .28F, k -> argb(IVOIRE, .55F * force * (1 - k)));
    }

    // ---- éclats, poussière, épées

    private void eclats(float t) {
        for (Eclat c : eclats) {
            float s = t - c.debut;
            float k = s / c.vie;
            if (k <= 0 || k >= 1) {
                continue;
            }
            float x = c.depart.x + c.vitesse.x * s;
            float y = c.depart.y + c.vitesse.y * s;
            float z = c.depart.z + c.vitesse.z * s - c.poids * s * s / 2;
            float taille = c.taille * lisse(k * 8) * (1 - lisse((k - .55F) / .45F)) * recul(x, y, z);
            if (taille > .002F) {
                eclat(x, y, z, taille, c.phase + c.rotation * s, c.rgb);
            }
        }
    }

    private void eclat(float x, float y, float z, float taille, float a, int rgb) {
        for (int i = 0; i < 8; i++) {
            float cx = i % 4 < 2 ? -taille : taille;
            float cy = i % 4 == 0 || i % 4 == 3 ? -taille : taille;
            cube[i].set(cx, cy, i < 4 ? -taille : taille).rotateZ(a).rotateX(.7F * a).add(x, y, z);
        }
        for (int[] face : FACES) {
            if (orienter(cube, face)) {
                int c = argb(nuance(rgb, 1.1F * eclairage()), 1);
                for (int coin : face) {
                    d.point(cube[coin], c);
                }
            }
        }
    }

    /** Bouffées en disques à bord fondu, tracées sans texture : elles gardent la couleur de la pierre sur fond clair. */
    private void poussieres(float t) {
        int rgb = nuance(PIERRE_CLAIRE, clarte);
        for (Poussiere g : poussieres) {
            float k = (t - g.debut) / g.vie;
            if (k <= 0 || k >= 1) {
                continue;
            }
            float elan = 1 - puis(1 - k, 2);
            float fuite = 1 + g.derive * elan / Mth.sqrt(g.x * g.x + g.y * g.y);
            float x = g.x * fuite;
            float y = g.y * fuite;
            float z = .12F + g.montee * elan;
            float rayon = g.rayon * (.4F + .6F * elan);
            int coeur = argb(rgb, .8F * lisse(k * 6) * puis(1 - k, 1.4F) * recul(x, y, z));
            for (int i = 0; i < COTES_POUSSIERE; i += 2) {
                d.point(x, y, z, coeur);
                for (int j = 0; j <= 2; j++) {
                    float a = Mth.TWO_PI * (i + j) / COTES_POUSSIERE;
                    p.set(d.ecranX).mul(rayon * cos(a)).add(u.set(d.ecranY).mul(rayon * .7F * sin(a))).add(x, y, z);
                    d.point(p, rgb);
                }
            }
        }
    }

    private static float forceEpee(float k) {
        return lisse(k / .2F) * (1 - lisse((k - .5F) / .5F));
    }

    private static float hauteurEpee(Epee e, float k) {
        return .3F + e.hauteur * (1 - puis(1 - k, 1.7F));
    }

    /** Silhouettes d'épées pointées vers le ciel, tournées vers la caméra autour de la verticale. */
    private void epees(float t) {
        for (Epee e : epees) {
            float k = (t - e.debut) / DUREE_EPEE;
            if (k <= 0 || k >= 1) {
                continue;
            }
            float x = e.rayon * cos(e.angle);
            float y = e.rayon * sin(e.angle);
            float z = hauteurEpee(e, k);
            float force = forceEpee(k) * recul(x, y, z);
            milieu.set(x, y, 0);
            u.set(y - d.camera.y, d.camera.x - x, 0).normalize();
            int clair = argb(JADE_PALE, .95F * force);
            int vif = argb(JADE, .8F * force);
            lame(z - .3F, z + .62F, -.055F, 0, vif);
            lame(z - .3F, z + .62F, 0, .055F, clair);
            pointe(z + .62F, z + .8F, .055F, clair);
            lame(z - .345F, z - .3F, -.15F, .15F, clair);
            lame(z - .56F, z - .345F, -.022F, .022F, vif);
        }
    }

    private void lame(float z0, float z1, float l0, float l1, int c) {
        pointEpee(l0, z0, c);
        pointEpee(l1, z0, c);
        pointEpee(l1, z1, c);
        pointEpee(l0, z1, c);
    }

    private void pointe(float z0, float z1, float l, int c) {
        pointEpee(-l, z0, c);
        pointEpee(l, z0, c);
        pointEpee(0, z1, c);
        pointEpee(0, z1, c);
    }

    private void pointEpee(float l, float z, int c) {
        d.point(milieu.x + u.x * l, milieu.y + u.y * l, z, c);
    }

    private void lueurs(float t) {
        d.debut("lueur");
        float sol = lin(t, .1F, 0, .8F, .22F, 2.6F, .16F, RUPTURE, .3F, VERROU - .05F, .15F, VERROU + .05F, .65F, VERROU + .6F, .3F, DUREE - .2F, 0);
        d.plaque(milieu.set(0, 0, .02F), u.set(4.6F, 0, 0), v.set(0, 4.6F, 0), 0, 0, 1, 1, argb(JADE, sol));
        for (int k = 0; k < NB_PILIERS; k++) {
            float debut = debutPilier(k);
            float force = lin(t, debut - .15F, 0, debut + .05F, .8F, debut + .6F, .25F, RUPTURE, .3F, RUPTURE + .8F, 0);
            float a = anglePilier(k);
            d.plaque(milieu.set(RAYON_PILIERS * cos(a), RAYON_PILIERS * sin(a), .04F), u.set(1, 0, 0), v.set(0, 1, 0), 0, 0, 1, 1, argb(JADE, force));
        }
        for (Epee e : epees) {
            float k = (t - e.debut) / DUREE_EPEE;
            if (k > 0 && k < 1) {
                float x = e.rayon * cos(e.angle);
                float y = e.rayon * sin(e.angle);
                float z = hauteurEpee(e, k);
                d.plaque(milieu.set(x, y, z), u.set(d.ecranX).mul(.3F), v.set(0, 0, 1), 0, 0, 1, 1, argb(JADE, .3F * forceEpee(k) * recul(x, y, z)));
            }
        }
        d.fin();
    }
}
