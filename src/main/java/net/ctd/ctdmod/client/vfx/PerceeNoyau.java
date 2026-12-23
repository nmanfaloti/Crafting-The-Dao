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
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.joml.Vector3f;

/**
 * Transition vers le royaume 5 : Golden Core. Le Qi se condense en une sphère d'or dans le dantian, neuf anneaux s'y
 * gravent et un mandala s'ouvre au sol. Une onde révèle les veines de la pierre et les minerais, puis une sphère géante
 * se contracte dans le corps et éclate en pluie d'or.
 */
final class PerceeNoyau extends Percee {

    private static final int OMBRE = 0x2A1804;
    private static final int OR_SOMBRE = 0x8A5A12;
    private static final int OR = 0xE0A526;
    private static final int OR_CLAIR = 0xFFD766;
    private static final int BLANC = 0xFFF6D8;
    /** Dégradé du métal, de l'ombre au reflet. */
    private static final int[] METAL = {OMBRE, OR_SOMBRE, OR, OR_CLAIR, BLANC};
    private static final int BRUME = 0xC9943A;
    private static final int ROCHE_SOMBRE = 0x3A3630;
    private static final int ROCHE_CLAIRE = 0xA8A296;

    private static final float DUREE = 12.8F;
    private static final float NAISSANCE = .35F;
    private static final float FORMATION = 2.4F;
    private static final float MANDALA = 3.7F;
    private static final float LEVITATION = 4.1F;
    private static final float ONDE = 5.6F;
    private static final float DUREE_ONDE = 1.3F;
    private static final float YEUX = 7.1F;
    private static final float GEANTE = 8;
    private static final float CONTRACTION = 9.1F;
    private static final float EXPLOSION = 9.36F;

    private static final int TICK_ONDE = Math.round(ONDE * 20);
    private static final int TICK_FIN_POUSSIERE = 50;

    private static final float DANTIAN = .95F;
    private static final float RAYON_NOYAU = .165F;
    private static final float RAYON_CEINTURE = .66F;
    private static final float RAYON_GEANTE = 3;
    private static final float GEANTE_Y = 4;
    private static final float GEANTE_Z = 2.35F;
    private static final float RAYON_ONDE = 8;
    private static final float RAYON_EXPLOSION = 9;
    private static final int PORTEE_BLOCS = 6;
    private static final float SOL = .02F;

    private static final int NB_FILAMENTS = 40;
    private static final int NB_POUSSIERES = 90;
    private static final int NB_ANNEAUX = 9;
    /** Les premiers anneaux tournent autour du ventre avant de se graver. */
    private static final int NB_CEINTURES = 3;
    private static final int NB_ROCHES = 22;
    private static final int NB_VEINES = 11;
    private static final int NB_PLUIE = 260;
    private static final int NB_RAYONS = 40;
    private static final int NB_MINERAIS = 22;
    private static final int NB_FACES = 24;
    private static final int COTES_ANNEAU = 44;
    /** Côtés d'un anneau une fois gravé sur le noyau. */
    private static final int COTES_GRAVURE = 28;
    private static final int SECTEURS_ONDE = 20;
    private static final int COURONNES_ONDE = 8;
    private static final int COTES_CONTOUR = 40;

    /** Rectangle du caractère « dao » dans la texture dao_texte. */
    private static final float[] CARACTERE = {.46F, .018F, .54F, .098F};

    private static final Map<Integer, Son> SONS = Map.of(
        7, new Son(SoundEvents.AMETHYST_BLOCK_RESONATE, .8F, .6F),
        48, new Son(SoundEvents.TRIDENT_RETURN, .6F, 1.2F),
        62, new Son(SoundEvents.ENCHANTMENT_TABLE_USE, .6F, 1.3F),
        74, new Son(SoundEvents.BELL_BLOCK, .8F, .7F),
        TICK_ONDE, new Son(SoundEvents.BEACON_ACTIVATE, .9F, 1.15F),
        144, new Son(SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.5F),
        161, new Son(SoundEvents.BELL_RESONATE, .8F, .8F),
        187, new Son(SoundEvents.TOTEM_USE, .6F, .8F));

    /** Filament ou poussière de Qi : part à {@code rayon} du joueur et s'enroule jusqu'au noyau. */
    private record Grain(float angle, float rayon, float hauteur, float depart, float duree, float tours, float taille, int rgb) {
    }

    /** Révolution du noyau : cercle porté par deux axes perpendiculaires, gravé sur la sphère à {@code gravure}. */
    private record Anneau(Vector3f u, Vector3f v, float debut, float gravure, float phase) {
    }

    /** Couche du mandala, tracée en une seconde à partir de {@code debut}. */
    private record Couche(String texture, float rayon, float vitesse, float debut) {
    }

    private static final Couche[] COUCHES = {
        new Couche("runes_trigrammes", 1.55F, .16F, MANDALA),
        new Couche("dao_trigrammes", 2.35F, -.12F, MANDALA + .15F),
        new Couche("runes_etoile", 3.6F, .08F, MANDALA + .3F),
        new Couche("runes_mille", 4.45F, -.07F, MANDALA + .45F),
        new Couche("dao_rayons", 5.15F, .1F, MANDALA + .6F),
        new Couche("runes_branches", 6.7F, -.05F, MANDALA + .75F)};

    /** Fragment de roche : huit coins irréguliers autour de son centre. */
    private record Roche(Vector3f[] coins, float x, float y, float hauteur, float depart, float chute, Vector3f axe,
                         float vitesse, float phase) {
    }

    /** Ligne brisée au sol, de points (x, y). */
    private record Veine(float[] points, float largeur) {
    }

    private record Goutte(float angle, float rayon, float hauteur, float duree, float phase, float taille) {
    }

    private record Minerai(Vec3 centre, float distance) {
    }

    /** Face de pierre visible, parcourue de lignes brisées ({@code points} : abscisse, ordonnée sur la face). */
    private record Pierre(Vec3 centre, Direction face, float distance, float[][] lignes) {
    }

    /** Faces d'une roche, coins numérotés par leurs bits x, y, z. */
    private static final int[][] FACES = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};

    private final Grain[] filaments = new Grain[NB_FILAMENTS];
    private final Grain[] poussieres = new Grain[NB_POUSSIERES];
    private final Anneau[] anneaux = new Anneau[NB_ANNEAUX];
    private final Roche[] roches = new Roche[NB_ROCHES];
    private final List<Veine> veines = new ArrayList<>();
    private final Goutte[] pluie = new Goutte[NB_PLUIE];
    private final float[] rayons = new float[NB_RAYONS];
    private final List<Minerai> minerais = new ArrayList<>();
    private final List<Pierre> pierres = new ArrayList<>();
    /** Lumière ambiante sur les roches, de 0 à 1. */
    private float clarte = 1;

    private final Vector3f[] sillage = new Vector3f[11];
    private final Vector3f[] coins = new Vector3f[8];
    private final Vector3f noyau = new Vector3f();
    private final Vector3f ventre = new Vector3f();
    private final Vector3f geante = new Vector3f();
    private final Vector3f regard = new Vector3f();
    /** Repère d'une sphère tournée vers la caméra ; {@code vue} pointe vers elle. */
    private final Vector3f cote = new Vector3f();
    private final Vector3f haut = new Vector3f();
    private final Vector3f vue = new Vector3f();
    private final Vector3f lumiere = new Vector3f();
    private final Vector3f normale = new Vector3f();
    private final Vector3f p = new Vector3f();
    private final Vector3f q = new Vector3f();
    private final Vector3f axe = new Vector3f();
    private final Vector3f axeU = new Vector3f();
    private final Vector3f axeV = new Vector3f();
    /** Axes de la scène dans le monde. */
    private Vec3 droite = Vec3.ZERO;
    private Vec3 arriere = Vec3.ZERO;

    PerceeNoyau(Player joueur, long graine) {
        super(joueur, graine);
        for (int i = 0; i < sillage.length; i++) {
            sillage[i] = new Vector3f();
        }
        for (int i = 0; i < coins.length; i++) {
            coins[i] = new Vector3f();
        }
        for (int i = 0; i < NB_FILAMENTS; i++) {
            filaments[i] = grain(i * 2.39996F, .1F + 2.9F * i / NB_FILAMENTS, entre(1.1F, 1.5F), entre(.045F, .075F), OR);
        }
        for (int i = 0; i < NB_POUSSIERES; i++) {
            poussieres[i] = grain(entre(0, Mth.TWO_PI), entre(0, 3), entre(1.1F, 1.8F), entre(.02F, .04F),
                i % 3 == 0 ? BLANC : OR_CLAIR);
        }
        for (int i = 0; i < NB_ANNEAUX; i++) {
            anneaux[i] = anneau(i);
        }
        for (int i = 0; i < NB_ROCHES; i++) {
            roches[i] = roche(i);
        }
        for (int i = 0; i < NB_VEINES; i++) {
            tracerVeine(Mth.TWO_PI * (i + entre(-.3F, .3F)) / NB_VEINES, entre(.5F, .9F), 9, entre(.085F, .125F), true);
        }
        for (int i = 0; i < NB_PLUIE; i++) {
            pluie[i] = new Goutte(entre(0, Mth.TWO_PI), 6.5F * Mth.sqrt(entre(.01F, 1)), entre(.6F, 3.6F), entre(1.9F, 3.3F),
                entre(0, Mth.TWO_PI), entre(.025F, .05F));
        }
        for (int i = 0; i < NB_RAYONS; i++) {
            rayons[i] = Mth.TWO_PI * (i + entre(-.4F, .4F)) / NB_RAYONS;
        }
    }

    private Grain grain(float angle, float depart, float duree, float taille, int rgb) {
        return new Grain(angle, entre(2, 3.8F), entre(.1F, 2.6F), depart, duree, entre(.9F, 1.9F), taille, rgb);
    }

    /** Les ceintures sont presque horizontales ; les autres normales suivent l'angle d'or sur la sphère. */
    private Anneau anneau(int i) {
        boolean ceinture = i < NB_CEINTURES;
        float z = ceinture ? cos(.16F + .16F * i) : 1 - (i + .5F) / NB_ANNEAUX;
        float r = Mth.sqrt(1 - z * z);
        float a = i * 2.39996F + entre(-.2F, .2F);
        Vector3f n = new Vector3f(r * cos(a), r * sin(a), z);
        Vector3f u = new Vector3f(n).cross(1, 0, .01F).normalize();
        float debut = ceinture ? .85F + .25F * i : FORMATION - .1F + .1F * i;
        return new Anneau(u, new Vector3f(n).cross(u), debut, FORMATION + .15F + .12F * i, entre(0, Mth.TWO_PI));
    }

    /** Hors du secteur avant, pour ne jamais cacher le joueur à la caméra. */
    private Roche roche(int i) {
        float angle = -Mth.HALF_PI + Mth.lerp((i + entre(.2F, .8F)) / NB_ROCHES, .85F, Mth.TWO_PI - .85F);
        float rayon = entre(1.5F, 4.4F);
        float taille = entre(.09F, .23F);
        Vector3f[] c = new Vector3f[8];
        for (int k = 0; k < 8; k++) {
            c[k] = new Vector3f((k & 1) * 2 - 1, (k >> 1 & 1) * 2 - 1, (k >> 2) * 2 - 1)
                .mul(entre(.6F, 1.1F), entre(.6F, 1.1F), entre(.45F, .9F)).mul(taille);
        }
        Vector3f axeRotation = new Vector3f(entre(-1, 1), entre(-1, 1), entre(.2F, 1)).normalize();
        return new Roche(c, rayon * cos(angle), rayon * sin(angle), entre(.4F, 2.5F), LEVITATION + entre(0, .7F),
            EXPLOSION + .08F * rayon, axeRotation, entre(.3F, .8F), entre(0, Mth.TWO_PI));
    }

    private void tracerVeine(float angle, float rayon, int segments, float largeur, boolean ramifier) {
        float[] pts = new float[2 * segments + 2];
        float x = rayon * cos(angle);
        float y = rayon * sin(angle);
        for (int i = 0; i <= segments; i++) {
            pts[2 * i] = x;
            pts[2 * i + 1] = y;
            float a = angle + entre(-.65F, .65F);
            float pas = entre(.4F, .68F);
            x += pas * cos(a);
            y += pas * sin(a);
            if (ramifier && i % 3 == 2) {
                float cap = (float) Mth.atan2(y, x) + (i % 2 == 0 ? .5F : -.5F) / (1 + .3F * i);
                tracerVeine(cap, Mth.sqrt(x * x + y * y), 3, largeur * .6F, false);
            }
        }
        veines.add(new Veine(pts, largeur));
    }

    @Override
    float duree() {
        return DUREE;
    }

    @Override
    Map<Integer, Son> sons() {
        return SONS;
    }

    /** Ventre, puis recul au-dessus du mandala, yeux, recul devant la sphère géante, retour. */
    @Override
    Cadre cadre(float t) {
        float fin = finScene();
        return new Cadre(
            doux(t, 0, 0, 2.6F, -20, 5, 14, 6.5F, 24, YEUX + .2F, 8, YEUX + .8F, 5, 8.7F, -9, EXPLOSION, -5, fin, 0),
            doux(t, 0, 8, 2.6F, 5, 3.6F, 6, 4.9F, 27, 6.4F, 24, YEUX + .2F, 3, YEUX + .8F, 3, 8.7F, -2, EXPLOSION, 4, fin, 8),
            doux(t, 0, 4, 1.1F, 3.3F, 2.6F, 1.7F, 3.5F, 1.55F, 4.9F, 6.3F, 6.4F, 6.6F, YEUX + .2F, 1.3F, YEUX + .8F, 1.2F,
                8.7F, 5.2F, EXPLOSION, 6, fin, 4),
            doux(t, 0, 1.1F, 2.6F, .92F, 3.6F, .92F, 4.9F, .9F, 6.4F, .9F, YEUX + .2F, 1.6F, YEUX + .8F, 1.6F, 8.7F, 1.8F,
                EXPLOSION, 1.5F, fin, 1.1F));
    }

    /** Mains autour du ventre, bras qui soulèvent la roche, bras au ciel, contraction, éclat, puis mains jointes au dantian. */
    @Override
    void poser(PlayerModel<?> m, float t) {
        float k = doux(t, .1F, 0, .9F, 1, 11.2F, 1, 12.5F, 0);
        float avant = doux(t, 3.6F, -.85F, 4.8F, -.35F, GEANTE, -.2F, 8.7F, -.15F, CONTRACTION, -.15F, EXPLOSION, -1.25F,
            EXPLOSION + .2F, -.1F, EXPLOSION + .45F, -.1F, 10.2F, -.8F);
        float dedans = doux(t, 3.6F, -.02F, 4.8F, 0, CONTRACTION, 0, EXPLOSION, -.7F, EXPLOSION + .2F, 0, EXPLOSION + .45F, 0,
            10.2F, -.5F);
        float ecart = doux(t, 3.6F, 0, 4.8F, .75F, ONDE, .6F, ONDE + .3F, 1.15F, YEUX, .35F, GEANTE, .35F, 8.7F, 2.1F,
            CONTRACTION, 2.2F, EXPLOSION, 0, EXPLOSION + .2F, 1.35F, EXPLOSION + .45F, 1.35F, 10.2F, 0);
        bras(m.rightArm, k, avant, dedans, ecart);
        bras(m.leftArm, k, avant, -dedans, -ecart);
        float tete = doux(t, .3F, 0, 1.2F, .28F, 3.6F, .28F, 4.8F, 0, GEANTE, 0, 8.7F, -.25F, CONTRACTION, -.25F, EXPLOSION, .3F,
            EXPLOSION + .3F, -.1F, 10.2F, 0);
        m.head.xRot = Mth.lerp(k, m.head.xRot, tete);
        m.head.yRot = Mth.lerp(k, m.head.yRot, 0);
    }

    private static void bras(ModelPart bras, float k, float x, float y, float z) {
        bras.xRot = Mth.lerp(k, bras.xRot, x);
        bras.yRot = Mth.lerp(k, bras.yRot, y);
        bras.zRot = Mth.lerp(k, bras.zRot, z);
    }

    @Override
    int brume(float t) {
        return argb(BRUME, .42F * doux(t, 7.7F, 0, 8.6F, 1, EXPLOSION, 1, 10.2F, 0));
    }

    @Override
    int voile(float t) {
        if (t < ONDE) {
            return argb(OMBRE, .14F * doux(t, .3F, 0, 1.6F, 1, 3.8F, 1, 4.8F, 0));
        }
        return argb(OR_CLAIR, lin(t, ONDE, 0, ONDE + .1F, .08F, ONDE + .6F, 0, EXPLOSION - .04F, 0, EXPLOSION + .05F, .26F,
            EXPLOSION + .5F, 0));
    }

    @Override
    float secousse(float t) {
        return lin(t, LEVITATION, 0, LEVITATION + .3F, .1F, LEVITATION + 1, 0, ONDE, 0, ONDE + .06F, .35F, ONDE + .7F, 0,
            EXPLOSION, 0, EXPLOSION + .05F, .45F, EXPLOSION + .7F, 0);
    }

    @Override
    void tick(int tick) {
        if (tick % 10 == 0) {
            clarte = clarteAmbiante((ClientLevel) joueur.level(), joueur.blockPosition().above());
        }
        if (tick < TICK_FIN_POUSSIERE && tick % 2 == 0) {
            float a = entre(0, Mth.TWO_PI);
            float r = entre(1.5F, PORTEE_BLOCS);
            joueur.level().addParticle(new DustParticleOptions(new Vector3f(.88F, .65F, .15F), .5F),
                joueur.getX() + r * cos(a), joueur.getY() + .1, joueur.getZ() + r * sin(a), 0, .05, 0);
        } else if (tick == TICK_ONDE) {
            sonderTerrain();
        }
    }

    private static float clarteAmbiante(ClientLevel monde, BlockPos pos) {
        float ciel = monde.getBrightness(LightLayer.SKY, pos) / 15F * monde.getSkyDarken(1);
        return Math.max(.3F, Math.max(ciel, monde.getBrightness(LightLayer.BLOCK, pos) / 15F));
    }

    /** Une seule recherche, au départ de l'onde : minerais proches et faces de pierre à l'air libre. */
    private void sonderTerrain() {
        Level monde = joueur.level();
        Vec3 centre = joueur.position().add(0, DANTIAN, 0);
        BlockPos origine = BlockPos.containing(centre);
        List<Pierre> visibles = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(origine.offset(-PORTEE_BLOCS, -PORTEE_BLOCS, -PORTEE_BLOCS),
            origine.offset(PORTEE_BLOCS, PORTEE_BLOCS, PORTEE_BLOCS))) {
            float distance = (float) pos.getCenter().distanceTo(centre);
            if (distance > PORTEE_BLOCS) {
                continue;
            }
            BlockState etat = monde.getBlockState(pos);
            if (etat.is(Tags.Blocks.ORES)) {
                minerais.add(new Minerai(pos.getCenter(), distance));
            } else if (etat.is(BlockTags.BASE_STONE_OVERWORLD)) {
                for (Direction face : Direction.values()) {
                    if (monde.getBlockState(pos.relative(face)).isAir()) {
                        visibles.add(new Pierre(pos.getCenter(), face, distance, null));
                    }
                }
            }
        }
        minerais.sort(Comparator.comparingDouble(Minerai::distance));
        if (minerais.size() > NB_MINERAIS) {
            minerais.subList(NB_MINERAIS, minerais.size()).clear();
        }
        Collections.shuffle(visibles, hasard);
        for (Pierre v : visibles.subList(0, Math.min(NB_FACES, visibles.size()))) {
            pierres.add(new Pierre(v.centre, v.face, v.distance, lignesDeFace()));
        }
    }

    /** Une ligne brisée d'un bord à l'autre de la face, et une branche. */
    private float[][] lignesDeFace() {
        float[] tronc = new float[10];
        for (int i = 0; i < 5; i++) {
            tronc[2 * i] = -.5F + .25F * i;
            tronc[2 * i + 1] = entre(-.3F, .3F);
        }
        float sens = hasard.nextBoolean() ? 1 : -1;
        float[] branche = {tronc[4], tronc[5], tronc[4] + entre(-.12F, .12F), Mth.lerp(.5F, tronc[5], .5F * sens),
            tronc[4] + entre(-.25F, .25F), .5F * sens};
        return new float[][] {tronc, branche};
    }

    // ------------------------------------------------------------------ rendu

    @Override
    void dessiner(float t) {
        placer(t);

        Dessin.absorbant();
        solDore(t, true);
        mandala(t, true);
        veinesSol(t, true);
        veinesPierre(t, true);

        Dessin.additif();
        solDore(t, false);
        mandala(t, false);
        veinesSol(t, false);
        veinesPierre(t, false);

        Dessin.translucide();
        roches(t);
        sphereGeante(t);
        minerais(t);
        d.debutCouleur();
        poussieres(t);
        pluie(t);
        d.fin();

        Dessin.absorbant();
        filaments(t, true);
        Dessin.additif();
        filaments(t, false);
        if (!premierePersonne) {
            surLeCorps(t);
        }

        Dessin.absorbant();
        onde(t, true);
        contourOnde(t, true);
        explosion(t, true);
        Dessin.additif();
        onde(t, false);
        contourOnde(t, false);
        explosion(t, false);
    }

    private void placer(float t) {
        corps.point(d, Corps.Membre.TORSE, 0, 10, -3, noyau);
        corps.point(d, Corps.Membre.TORSE, 0, 10, 0, ventre);
        float u = contraction(t);
        geante.set(0, GEANTE_Y, GEANTE_Z).lerp(ventre, u * u);
        droite = d.monde(Vec3.ZERO, 1, 0, 0);
        arriere = d.monde(Vec3.ZERO, 0, 1, 0);
    }

    /** Lumière du corps, noyau, anneaux et yeux : rien de tout cela à la première personne. */
    private void surLeCorps(float t) {
        auraDuCorps(t);
        Dessin.absorbant();
        lueurNoyau(t, true);
        Dessin.additif();
        lueurNoyau(t, false);
        Dessin.translucide();
        noyau(t);
        anneaux(t, true);
        Dessin.additif();
        anneaux(t, false);
        yeux(t);
    }

    /** Vaut 0 au contact de la caméra : rien ne doit la boucher ni l'éblouir. */
    private float recul(Vector3f point, float debut, float fin) {
        return lisse((point.distance(d.camera) - debut) / (fin - debut));
    }

    /** Taille d'un éclat placé en {@link #p}, réduite près de la caméra pour rester de la poussière. */
    private float tailleVue(float taille) {
        return taille * Math.min(1, p.distance(d.camera) / 3);
    }

    private static int metal(float eclat) {
        float x = borne(eclat) * (METAL.length - 1);
        int i = Math.min((int) x, METAL.length - 2);
        return FastColor.ARGB32.lerp(x - i, METAL[i], METAL[i + 1]);
    }
    /** Le sol se dore avec le mandala, puis à l'explosion. */
    private void solDore(float t, boolean dessous) {
        float or = lin(t, .4F, 0, 1.6F, .3F, 3.6F, .3F, 5, .6F, 7, .35F, EXPLOSION, .35F, EXPLOSION + .15F, .9F, DUREE - .1F, 0);
        d.debut("lueur");
        d.plaque(p.set(0, 0, SOL), axeU.set(6.5F, 0, 0), axeV.set(0, 6.5F, 0), 0, 0, 1, 1,
            dessous ? Dessin.ombre(OR_SOMBRE, .6F * or) : argb(OR, .35F * or));
        d.fin();
    }

    // ------------------------------------------------------------------ mandala

    /** Couches de runes concentriques qui se tracent du centre vers le bord et tournent en sens opposés. */
    private void mandala(float t, boolean dessous) {
        float force = doux(t, MANDALA, 1, ONDE + .2F, 1, ONDE + .8F, .28F, GEANTE, .28F, EXPLOSION, .8F, EXPLOSION + .1F, 1,
            EXPLOSION + 1.6F, 0);
        if (t < MANDALA || force <= 0) {
            return;
        }
        for (int i = 0; i < COUCHES.length; i++) {
            Couche c = COUCHES[i];
            float progres = lisse(t - c.debut);
            if (progres <= 0) {
                continue;
            }
            float rotation = c.vitesse * (t - MANDALA) + i;
            p.set(0, 0, SOL + .005F * (i + 1));
            d.debut(c.texture);
            if (progres < 1 && !dessous) {
                d.disque(p, axeU.set(c.rayon, 0, 0), axeV.set(0, c.rayon, 0), rotation, progres, BLANC, .85F * force);
            } else {
                axeU.set(c.rayon * cos(rotation), c.rayon * sin(rotation), 0);
                axeV.set(-axeU.y, axeU.x, 0);
                d.plaque(p, axeU, axeV, 0, 0, 1, 1, dessous
                    ? Dessin.ombre(OMBRE, .75F * force * lisse((t - c.debut - .9F) / .4F)) : argb(BLANC, .8F * force));
            }
            d.fin();
        }
    }

    // ------------------------------------------------------------------ filaments

    private void suivre(Grain g, float t, Vector3f sortie) {
        float u = borne((t - g.depart) / g.duree);
        float chute = u * u * (1.6F - .6F * u);
        float r = g.rayon * (1 - chute);
        float a = g.angle + g.tours * u * (1 + u);
        sortie.set(r * cos(a), r * sin(a), Mth.lerp(chute, g.hauteur, noyau.z));
        sortie.y += noyau.y * chute;
    }

    private static float presence(Grain g, float t) {
        float u = (t - g.depart) / g.duree;
        return lisse(u / .3F) * (1 - lisse((u - 1) / .25F));
    }

    private void filaments(float t, boolean dessous) {
        d.debut("halo");
        for (Grain g : filaments) {
            float force = presence(g, t);
            if (force <= 0) {
                continue;
            }
            for (int k = 0; k < sillage.length; k++) {
                suivre(g, t - .45F * k / (sillage.length - 1), sillage[k]);
            }
            float vif = force * recul(sillage[0], .7F, 1.6F);
            if (dessous) {
                d.ruban(sillage, u -> 1.5F * g.taille * fuseau(u), u -> Dessin.ombre(OR_SOMBRE, vif * (1 - u)));
            } else {
                d.ruban(sillage, u -> g.taille * fuseau(u), u -> argb(u < .12F ? OR_CLAIR : OR, .85F * vif * (1 - u)));
            }
        }
        d.fin();
    }

    /** Largeur d'un filament : tête effilée, longue traîne. */
    private static float fuseau(float u) {
        return (.15F + .85F * lisse(u / .15F)) * (1 - .85F * u);
    }

    private void poussieres(float t) {
        for (Grain g : poussieres) {
            float force = presence(g, t);
            if (force > 0 && t < g.depart + g.duree) {
                suivre(g, t, p);
                float scintille = .8F + .2F * sin(9 * t + g.angle * 7);
                d.pixel(p.x, p.y, p.z, tailleVue(g.taille), 1, argb(g.rgb, scintille * force * recul(p, .7F, 1.4F)));
            }
        }
    }

    // ------------------------------------------------------------------ corps

    /** Enveloppe dorée à peine plus grande que le corps et ses vêtements, plus vive sur les contours. */
    private void auraDuCorps(float t) {
        float force = doux(t, .8F, 0, 2.2F, .25F, 3.6F, .22F, 4.6F, .4F, 6.6F, .4F, YEUX + .2F, .1F, YEUX + .8F, .1F,
            8.7F, .35F, CONTRACTION, .35F, EXPLOSION, .9F, 10.2F, .45F, DUREE - .1F, 0);
        PlayerModel<?> m = corps.modele;
        ModelPart[] membres = {m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
        for (ModelPart membre : membres) {
            gonfler(membre, membre == m.head ? 1.14F : 1.12F, membre == m.head ? 1.14F : 1.2F);
        }
        Dessin.translucide();
        corps.silhouette(d, p.set(0, 0, 0), 1, false, argb(OR, .9F * force));
        Dessin.additif();
        corps.silhouette(d, p.set(0, 0, 0), 1, false, argb(OR, .45F * force));
        for (ModelPart membre : membres) {
            gonfler(membre, 1, 1);
        }
    }

    private static void gonfler(ModelPart membre, float largeur, float profondeur) {
        membre.xScale = largeur;
        membre.yScale = 1 + (largeur - 1) / 4;
        membre.zScale = profondeur;
    }

    /** Un caractère d'or dans chaque œil, le temps du gros plan. */
    private void yeux(float t) {
        float force = doux(t, YEUX, 0, YEUX + .25F, 1, YEUX + .75F, 1, YEUX + 1.1F, 0);
        if (force <= 0) {
            return;
        }
        for (int cote = -1; cote <= 1; cote += 2) {
            corps.point(d, Corps.Membre.TETE, 2 * cote, -4, -4.7F, regard);
            corps.point(d, Corps.Membre.TETE, 2 * cote + 1, -4, -4.7F, axeU).sub(regard);
            corps.point(d, Corps.Membre.TETE, 2 * cote, -5, -4.7F, axeV).sub(regard);
            float taille = 1.55F + .25F * (1 - force);
            Dessin.absorbant();
            d.debut("lueur");
            d.plaque(regard, q.set(axeU).mul(2.4F), axe.set(axeV).mul(2.4F), 0, 0, 1, 1, Dessin.ombre(OMBRE, .95F * force));
            d.fin();
            Dessin.additif();
            d.debut("lueur");
            d.plaque(regard, q.set(axeU).mul(3), axe.set(axeV).mul(2.4F), 0, 0, 1, 1, argb(OR, .45F * force));
            d.fin();
            d.debut("dao_texte");
            axeU.mul(taille);
            axeV.mul(taille);
            d.plaque(regard, axeU, axeV, CARACTERE[0], CARACTERE[1], CARACTERE[2], CARACTERE[3], argb(BLANC, force));
            d.plaque(regard, axeU, axeV, CARACTERE[0], CARACTERE[1], CARACTERE[2], CARACTERE[3], argb(OR_CLAIR, .7F * force));
            d.fin();
        }
    }

    // ------------------------------------------------------------------ noyau

    private static float presenceNoyau(float t) {
        return lisse((t - NAISSANCE) / .4F) * (1 - lisse((t - EXPLOSION - .1F) / .4F));
    }

    /** Densité du noyau, de la bille pâle au métal gravé. */
    private static float densite(float t) {
        return doux(t, NAISSANCE, 0, FORMATION + 1.4F, 1);
    }

    /** Battement : une contraction, puis la libération de l'onde. */
    private static float pulsation(float t) {
        return lin(t, ONDE - .3F, 0, ONDE - .06F, -.6F, ONDE + .06F, 1, ONDE + .55F, 0);
    }

    private static float rayonNoyau(float t) {
        return RAYON_NOYAU * doux(t, NAISSANCE, 0, NAISSANCE + .6F, .42F, FORMATION, .6F, FORMATION + 1.2F, 1)
            * (1 + .28F * pulsation(t));
    }

    /** Lueur au ventre : elle suit le noyau, puis reste comme aura. */
    private void lueurNoyau(float t, boolean dessous) {
        float presence = lisse((t - .1F) / .5F) * (1 - lisse((t - 11) / (DUREE - 11.1F)));
        float vif = presence * (.4F + .35F * densite(t) + .3F * Math.max(0, pulsation(t)) + .04F * sin(3 * t))
            * recul(noyau, .6F, 1.4F);
        float r = .3F + .3F * densite(t);
        vue.set(d.camera).sub(noyau).normalize();
        p.set(noyau).fma(.1F, vue);
        d.debut("lueur");
        d.lueur(p.x, p.y, p.z, r * 1.25F, dessous ? Dessin.ombre(OR_SOMBRE, .7F * vif) : argb(OR, .7F * vif));
        if (!dessous) {
            d.lueur(p.x, p.y, p.z, r * .45F, argb(OR_CLAIR, .5F * vif));
        }
        d.fin();
    }

    private void noyau(float t) {
        float force = presenceNoyau(t) * recul(noyau, .75F, 1.1F);
        if (force <= 0) {
            return;
        }
        float dense = densite(t);
        float r = rayonNoyau(t);
        orienterSphere(noyau);
        float eclat = .25F * (1 - dense) + .1F * dense + .16F * Math.max(0, pulsation(t));
        RenderSystem.depthMask(true);
        metal(noyau, r, .7F * t, force * (.55F + .45F * dense), eclat, 24, 6);
        RenderSystem.depthMask(false);
        gravures(noyau, r, t, force * lisse((t - FORMATION - .3F) / 1.1F) * (1 - lisse((noyau.distance(d.camera) - 3) / 1.5F)));
        Dessin.additif();
        reflet(noyau, r, force);
        Dessin.translucide();
    }

    private void orienterSphere(Vector3f centre) {
        vue.set(d.camera).sub(centre).normalize();
        cote.set(d.ecranY).cross(vue).normalize();
        haut.set(vue).cross(cote);
        lumiere.set(vue).mul(.55F).fma(.75F, haut).fma(-.5F, cote).normalize();
    }

    /** Sphère d'or : corps ombré, puis veines sombres qui coulent à sa surface. À appeler et quitter en translucide. */
    private void metal(Vector3f centre, float r, float tour, float force, float eclat, int secteurs, int couronnes) {
        d.debutCouleur();
        calotte(centre, r, tour, force, eclat, secteurs, couronnes, false);
        d.fin();
        Dessin.absorbant();
        d.debut("energie");
        calotte(centre, r * 1.004F, tour, force, eclat, secteurs, couronnes, true);
        d.fin();
        Dessin.translucide();
    }

    /** Demi-sphère tournée vers la caméra : la moitié cachée n'est pas tracée et le contour reste rond. */
    private void calotte(Vector3f centre, float r, float tour, float force, float eclat, int secteurs, int couronnes,
                         boolean veinee) {
        for (int j = 0; j < couronnes; j++) {
            float b0 = Mth.HALF_PI * j / couronnes;
            float b1 = Mth.HALF_PI * (j + 1) / couronnes;
            for (int i = 0; i < secteurs; i++) {
                float a0 = Mth.TWO_PI * i / secteurs;
                float a1 = Mth.TWO_PI * (i + 1) / secteurs;
                pointMetal(centre, r, a0, b0, tour, force, eclat, veinee);
                pointMetal(centre, r, a1, b0, tour, force, eclat, veinee);
                pointMetal(centre, r, a1, b1, tour, force, eclat, veinee);
                pointMetal(centre, r, a0, b1, tour, force, eclat, veinee);
            }
        }
    }

    /** Place {@link #p} sur la sphère, à l'angle {@code b} de l'axe de vue. */
    private void surSphere(Vector3f centre, float r, float a, float b) {
        normale.set(vue).mul(cos(b)).fma(sin(b) * cos(a), cote).fma(sin(b) * sin(a), haut);
        p.set(centre).fma(r, normale);
    }

    private void pointMetal(Vector3f centre, float r, float a, float b, float tour, float force, float eclat, boolean veinee) {
        surSphere(centre, r, a, b);
        if (veinee) {
            float x = normale.x * cos(tour) - normale.y * sin(tour);
            float y = normale.x * sin(tour) + normale.y * cos(tour);
            float veine = normale.z + .18F * sin(4 * x + 2 * tour) + .3F * y;
            d.point(p.x, p.y, p.z, .12F * x + .07F * tour, .55F * veine, Dessin.ombre(OR_SOMBRE, .5F * force));
        } else {
            float jour = Math.max(0, normale.dot(lumiere));
            d.point(p, argb(metal(.2F + .58F * jour + .16F * puis(sin(b), 5) + eclat), force));
        }
    }

    /** Couronne de trigrammes et étoile à huit branches, creusées dans l'or et éclairées de l'intérieur. */
    private void gravures(Vector3f centre, float r, float t, float force) {
        if (force <= 0) {
            return;
        }
        Dessin.absorbant();
        motif("runes_trigrammes", centre, r, .93F, .25F * t, Dessin.ombre(OMBRE, .8F * force));
        motif("runes_etoile", centre, r, .56F, -.35F * t, Dessin.ombre(OMBRE, .8F * force));
        Dessin.additif();
        motif("runes_trigrammes", centre, r * 1.01F, .93F, .25F * t, argb(OR_CLAIR, .4F * force));
        motif("runes_etoile", centre, r * 1.01F, .56F, -.35F * t, argb(OR_CLAIR, .4F * force));
    }

    /** Texture ronde plaquée sur la sphère, jusqu'à la fraction {@code etendue} de son rayon apparent. */
    private void motif(String texture, Vector3f centre, float r, float etendue, float rotation, int c) {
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
    private void reflet(Vector3f centre, float r, float force) {
        p.set(lumiere).add(vue).normalize().mul(r).add(centre).fma(.15F * r, vue);
        d.debut("lueur");
        d.lueur(p.x, p.y, p.z, r * .55F, argb(OR_CLAIR, .45F * force));
        d.lueur(p.x, p.y, p.z, r * .22F, argb(BLANC, .8F * force));
        d.fin();
    }

    // ------------------------------------------------------------------ anneaux

    /**
     * Les neuf anneaux, fil de métal ombré ou sa lueur : ils tournent autour du ventre, puis se resserrent et restent
     * gravés sur le noyau. Le premier reparaît autour du corps après l'explosion.
     */
    private void anneaux(float t, boolean metallique) {
        if (metallique) {
            d.debutCouleur();
        } else {
            d.debut("halo");
        }
        for (Anneau n : anneaux) {
            float ferme = puis(borne((t - n.gravure) / .5F), 2.2F);
            float force = lisse((t - n.debut) / .5F) * presenceNoyau(t);
            float scelle = lin(t - n.gravure, .4F, 0, .5F, 1, .9F, 0);
            anneau(n, t, ferme, force, scelle, metallique);
        }
        float residu = doux(t, EXPLOSION + .5F, 0, 10.3F, .8F, 11.4F, .8F, DUREE - .1F, 0);
        anneau(anneaux[0], t, 0, residu, 0, metallique);
        anneau(anneaux[1], t, 0, residu, 0, metallique);
        d.fin();
    }

    private void anneau(Anneau n, float t, float ferme, float force, float scelle, boolean metallique) {
        if (force <= 0 || !metallique && ferme >= 1 && scelle <= 0) {
            return;
        }
        float r = Mth.lerp(ferme, RAYON_CEINTURE, rayonNoyau(t) * 1.015F);
        float largeur = metallique ? Mth.lerp(ferme, .012F, .004F) : Mth.lerp(ferme, .06F, .03F);
        float tour = .7F * t + 1.6F * (1 - ferme) + (1 - ferme) * t;
        axeU.set(n.u).rotateZ(tour);
        axeV.set(n.v).rotateZ(tour);
        regard.set(ventre).lerp(noyau, ferme);
        int cotes = ferme < 1 ? COTES_ANNEAU : COTES_GRAVURE;
        for (int i = 0; i < cotes; i++) {
            if (ferme < 1 || faceCamera((i + .5F) / cotes)) {
                bordAnneau(n, t, r, (float) i / cotes, largeur, force, scelle, metallique, false);
                bordAnneau(n, t, r, (i + 1F) / cotes, largeur, force, scelle, metallique, true);
            }
        }
    }

    /** Vrai si ce point d'un anneau gravé ({@code tour} de 0 à 1) est du côté visible du noyau. */
    private boolean faceCamera(float tour) {
        float a = Mth.TWO_PI * tour;
        return cos(a) * axeU.dot(vue) + sin(a) * axeV.dot(vue) > -.05F;
    }

    private void bordAnneau(Anneau n, float t, float r, float tour, float largeur, float force, float scelle, boolean metallique,
                            boolean retour) {
        float a = Mth.TWO_PI * tour;
        normale.set(axeU).mul(cos(a)).fma(sin(a), axeV);
        p.set(regard).fma(r, normale);
        axe.set(axeU).mul(-sin(a)).fma(cos(a), axeV).cross(q.set(d.camera).sub(p));
        axe.normalize(largeur);
        float opacite = force * recul(p, .6F, 1);
        float brillance = .6F + .24F * sin(2 * a + 5 * t + n.phase) + .4F * scelle;
        int c = metallique ? argb(metal(brillance), opacite) : argb(OR, opacite * (.5F + .5F * scelle));
        float sens = retour ? 1 : -1;
        bande(sens, retour ? 1 : 0, c, metallique);
        bande(-sens, retour ? 0 : 1, c, metallique);
    }

    /** Un bord de bande, à {@code sens} fois {@link #axe} du point {@link #p}. */
    private void bande(float sens, float u, int c, boolean uni) {
        if (uni) {
            d.point(p.x + sens * axe.x, p.y + sens * axe.y, p.z + sens * axe.z, c);
        } else {
            d.point(p.x + sens * axe.x, p.y + sens * axe.y, p.z + sens * axe.z, u, .5F, c);
        }
    }
    // ------------------------------------------------------------------ roches

    /** Fragments arrachés au sol, éclairés par le mandala ; l'explosion les laisse retomber. */
    private void roches(float t) {
        if (t < LEVITATION || t > EXPLOSION + 1.6F) {
            return;
        }
        RenderSystem.depthMask(true);
        d.debutCouleur();
        for (Roche r : roches) {
            float montee = lisse((t - r.depart) / 1.3F);
            float chute = Math.max(0, t - r.chute);
            float z = Mth.lerp(montee, -.35F, r.hauteur + .07F * sin(1.7F * t + r.phase)) - 5 * chute * chute;
            p.set(r.x, r.y, z);
            float echelle = recul(p, 1, 2);
            if (montee > 0 && z > -.4F && echelle > 0) {
                roche(r, r.vitesse * (t - r.depart) + 2 * chute, echelle);
            }
        }
        d.fin();
        RenderSystem.depthMask(false);
    }

    private void roche(Roche r, float angle, float echelle) {
        for (int k = 0; k < 8; k++) {
            r.coins[k].rotateAxis(angle, r.axe.x, r.axe.y, r.axe.z, coins[k]).mul(echelle).add(p);
        }
        for (int[] f : FACES) {
            Vector3f a = coins[f[0]];
            normale.set(coins[f[1]]).sub(a).cross(q.set(coins[f[3]]).sub(a)).normalize();
            q.set(a).add(coins[f[2]]).mul(.5F).sub(p);
            if (normale.dot(q) < 0) {
                normale.negate();
            }
            float jour = .5F + .35F * normale.z + .2F * normale.x;
            int pierre = FastColor.ARGB32.lerp(borne(jour * clarte), ROCHE_SOMBRE, ROCHE_CLAIRE);
            int c = 0xFF000000 | FastColor.ARGB32.lerp(.12F + .55F * Math.max(0, -normale.z), pierre, OR);
            for (int k : f) {
                d.point(coins[k], c);
            }
        }
    }

    // ------------------------------------------------------------------ onde

    private static float rayonOnde(float t) {
        return RAYON_ONDE * (1 - puis(1 - borne((t - ONDE) / DUREE_ONDE), 2));
    }

    /** Temps mis par l'onde pour atteindre une distance ; inverse de {@link #rayonOnde}. */
    private static float passageOnde(float distance) {
        return DUREE_ONDE * (1 - Mth.sqrt(1 - Math.min(1, distance / RAYON_ONDE)));
    }

    /** Éclat de ce que l'onde vient de toucher : il s'allume à son passage puis s'éteint. */
    private static float revelation(float t, float distance) {
        return lin(t - ONDE - passageOnde(distance), 0, 0, .12F, 1, .8F, .85F, 1.7F, 0);
    }

    private static float forceOnde(float t) {
        return lin(t, ONDE, 0, ONDE + .06F, 1, ONDE + .7F, .8F, ONDE + DUREE_ONDE, 0);
    }

    /** Coque presque transparente de face, dorée sur les bords. */
    private void onde(float t, boolean dessous) {
        float force = forceOnde(t);
        if (force <= 0) {
            return;
        }
        d.debut("energie");
        for (int j = 0; j < COURONNES_ONDE; j++) {
            for (int i = 0; i < SECTEURS_ONDE; i++) {
                pointOnde(t, i, j, force, dessous);
                pointOnde(t, i + 1, j, force, dessous);
                pointOnde(t, i + 1, j + 1, force, dessous);
                pointOnde(t, i, j + 1, force, dessous);
            }
        }
        d.fin();
    }

    private void pointOnde(float t, int i, int j, float force, boolean dessous) {
        float a = Mth.TWO_PI * i / SECTEURS_ONDE;
        float b = Mth.PI * j / COURONNES_ONDE;
        normale.set(sin(b) * cos(a), sin(b) * sin(a), cos(b));
        p.set(0, 0, DANTIAN).fma(rayonOnde(t), normale);
        float face = Math.abs(normale.dot(q.set(d.camera).sub(p).normalize()));
        float alpha = force * (.12F + .4F * puis(1 - face, 2)) * sin(b) * recul(p, .8F, 2.6F);
        d.point(p.x, p.y, p.z, 3F * i / SECTEURS_ONDE, 1.5F * j / COURONNES_ONDE - .4F * t,
            dessous ? Dessin.ombre(OR_SOMBRE, 1.3F * alpha) : argb(OR, alpha));
    }

    /** Contour net de la sphère vue de l'extérieur, et front lumineux où elle coupe le sol. */
    private void contourOnde(float t, boolean dessous) {
        float force = forceOnde(t);
        if (force <= 0) {
            return;
        }
        float r = rayonOnde(t);
        d.debut("halo");
        regard.set(d.camera).sub(0, 0, DANTIAN);
        float distance = regard.length();
        float dehors = lisse((distance - r) / .8F);
        if (dehors > 0) {
            float rapport = r / distance;
            regard.normalize();
            axeU.set(d.ecranY).cross(regard).normalize();
            axeV.set(regard).cross(axeU);
            regard.mul(r * rapport);
            cercle(regard.x, regard.y, DANTIAN + regard.z, r * Mth.sqrt(1 - rapport * rapport), .02F + .02F * r,
                force * dehors, dessous);
        }
        float sol = r * r - DANTIAN * DANTIAN;
        if (sol > 0) {
            float rayonSol = Mth.sqrt(sol);
            nappe(rayonSol, 1.6F, SOL + .04F, .8F * force * lisse(sol), dessous);
            axeU.set(1, 0, 0);
            axeV.set(0, 1, 0);
            cercle(0, 0, SOL + .05F, rayonSol, .1F, force * lisse(sol), dessous);
        }
        d.fin();
    }

    /** Traîne horizontale derrière un front circulaire, avec la texture « halo » déjà choisie. */
    private void nappe(float r, float largeur, float z, float force, boolean dessous) {
        float interieur = Math.max(0, r - largeur);
        for (int i = 0; i < COTES_CONTOUR; i++) {
            float a0 = Mth.TWO_PI * i / COTES_CONTOUR;
            float a1 = Mth.TWO_PI * (i + 1) / COTES_CONTOUR;
            pointNappe(interieur, a0, z, 0, dessous);
            pointNappe(interieur, a1, z, 0, dessous);
            pointNappe(r, a1, z, force, dessous);
            pointNappe(r, a0, z, force, dessous);
        }
    }

    private void pointNappe(float r, float a, float z, float force, boolean dessous) {
        p.set(r * cos(a), r * sin(a), z);
        float vif = force * recul(p, 1, 2.4F);
        d.point(p.x, p.y, p.z, .5F, .5F, dessous ? Dessin.ombre(OR_SOMBRE, .7F * vif) : argb(OR, .5F * vif));
    }

    private void cercle(float x, float y, float z, float r, float largeur, float force, boolean dessous) {
        for (int i = 0; i < COTES_CONTOUR; i++) {
            bordCercle(x, y, z, r, i, largeur, force, dessous, false);
            bordCercle(x, y, z, r, i + 1, largeur, force, dessous, true);
        }
    }

    private void bordCercle(float x, float y, float z, float r, int i, float largeur, float force, boolean dessous,
                            boolean retour) {
        float a = Mth.TWO_PI * i / COTES_CONTOUR;
        p.set(x, y, z).fma(r * cos(a), axeU).fma(r * sin(a), axeV);
        axe.set(axeU).mul(-sin(a)).fma(cos(a), axeV).cross(normale.set(d.camera).sub(p));
        axe.normalize(largeur);
        float vif = force * recul(p, 1, 2.4F);
        int c = dessous ? Dessin.ombre(OR_SOMBRE, .8F * vif) : argb(OR, .7F * vif);
        float sens = retour ? 1 : -1;
        bande(sens, retour ? 1 : 0, c, false);
        bande(-sens, retour ? 0 : 1, c, false);
    }
    // ------------------------------------------------------------------ veines et minerais

    /** Fissures d'or au sol, allumées par le passage de l'onde. */
    private void veinesSol(float t, boolean dessous) {
        if (t < ONDE || t > GEANTE + .1F) {
            return;
        }
        d.debut("halo");
        for (Veine v : veines) {
            int n = v.points.length / 2;
            float largeurMax = v.largeur * (dessous ? 1.8F : 1);
            for (int i = 0; i + 1 < n; i++) {
                float x0 = v.points[2 * i];
                float y0 = v.points[2 * i + 1];
                float x1 = v.points[2 * i + 2];
                float y1 = v.points[2 * i + 3];
                axe.set(y0 - y1, x1 - x0, 0).normalize();
                float l0 = largeurMax * (1 - .8F * i / (n - 1));
                float l1 = largeurMax * (1 - .8F * (i + 1) / (n - 1));
                float force0 = revelation(t, Mth.sqrt(x0 * x0 + y0 * y0));
                float force1 = revelation(t, Mth.sqrt(x1 * x1 + y1 * y1));
                if (force0 + force1 <= 0) {
                    continue;
                }
                int c0 = couleurVeine(force0, dessous);
                int c1 = couleurVeine(force1, dessous);
                float z = SOL + .04F;
                d.point(x0 - l0 * axe.x, y0 - l0 * axe.y, z, 0, .5F, c0);
                d.point(x1 - l1 * axe.x, y1 - l1 * axe.y, z, 0, .5F, c1);
                d.point(x1 + l1 * axe.x, y1 + l1 * axe.y, z, 1, .5F, c1);
                d.point(x0 + l0 * axe.x, y0 + l0 * axe.y, z, 1, .5F, c0);
            }
        }
        d.fin();
    }

    private static int couleurVeine(float force, boolean dessous) {
        return dessous ? Dessin.ombre(OMBRE, .9F * force) : argb(OR_CLAIR, force);
    }

    /** Lignes d'or dans les vraies faces de pierre autour du joueur. */
    private void veinesPierre(float t, boolean dessous) {
        if (pierres.isEmpty()) {
            return;
        }
        d.debut("halo");
        for (Pierre b : pierres) {
            float force = revelation(t, b.distance);
            if (force <= 0) {
                continue;
            }
            placerBloc(b.centre);
            versScene(b.face, normale);
            q.set(p).fma(.512F, normale);
            axesDeFace(b.face);
            int c = dessous ? Dessin.ombre(OMBRE, .9F * force) : argb(OR_CLAIR, force * recul(p, 1, 2));
            for (float[] ligne : b.lignes) {
                for (int i = 0; i + 3 < ligne.length; i += 2) {
                    segmentDeFace(ligne[i], ligne[i + 1], ligne[i + 2], ligne[i + 3], dessous ? .075F : .045F, c);
                }
            }
        }
        d.fin();
    }

    private void segmentDeFace(float u0, float v0, float u1, float v1, float largeur, int c) {
        float longueur = Mth.sqrt((u1 - u0) * (u1 - u0) + (v1 - v0) * (v1 - v0));
        float lu = largeur * (v0 - v1) / longueur;
        float lv = largeur * (u1 - u0) / longueur;
        pointDeFace(u0 - lu, v0 - lv, 0, c);
        pointDeFace(u1 - lu, v1 - lv, 0, c);
        pointDeFace(u1 + lu, v1 + lv, 1, c);
        pointDeFace(u0 + lu, v0 + lv, 1, c);
    }

    private void pointDeFace(float u, float v, float texture, int c) {
        axe.set(q).fma(Mth.clamp(u, -.5F, .5F), axeU).fma(Mth.clamp(v, -.5F, .5F), axeV);
        d.point(axe.x, axe.y, axe.z, texture, .5F, c);
    }

    /** Place {@link #p} au centre d'un bloc du monde. */
    private void placerBloc(Vec3 centre) {
        Vec3 ecart = centre.subtract(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
        p.set((float) ecart.dot(droite), (float) ecart.dot(arriere), (float) ecart.y).add(d.camera);
    }

    /** Axes d'une face de normale {@link #normale}. */
    private void axesDeFace(Direction face) {
        versScene(face.getAxis().isVertical() ? Direction.EAST : Direction.UP, axeU);
        axeV.set(normale).cross(axeU);
    }

    /** Les minerais touchés par l'onde brillent à travers le sol : pas de test de profondeur pour eux. */
    private void minerais(float t) {
        if (minerais.isEmpty()) {
            return;
        }
        RenderSystem.disableDepthTest();
        d.debutCouleur();
        for (Minerai m : minerais) {
            float force = revelation(t, m.distance);
            if (force > 0) {
                placerBloc(m.centre);
                float vif = force * recul(p, .8F, 1.8F);
                for (Direction face : Direction.values()) {
                    faceMinerai(face, vif);
                }
            }
        }
        d.fin();
        RenderSystem.enableDepthTest();
    }

    /** Face d'un bloc centré en {@link #p} : un cadre clair et un fond d'or léger, si elle est tournée vers la caméra. */
    private void faceMinerai(Direction face, float force) {
        versScene(face, normale);
        q.set(p).fma(.505F, normale);
        if (axe.set(d.camera).sub(q).dot(normale) <= 0) {
            return;
        }
        axesDeFace(face);
        int bord = argb(OR_CLAIR, .95F * force);
        int fondu = argb(OR, .25F * force);
        for (int i = 0; i < 4; i++) {
            coin(i, .505F, bord);
            coin(i + 1, .505F, bord);
            coin(i + 1, .4F, fondu);
            coin(i, .4F, fondu);
        }
        for (int i = 0; i < 4; i++) {
            coin(i, .4F, fondu);
        }
    }

    private void coin(int i, float demi, int c) {
        float u = (i & 3) == 0 || (i & 3) == 3 ? -demi : demi;
        float v = (i & 3) < 2 ? -demi : demi;
        d.point(axe.set(q).fma(u, axeU).fma(v, axeV), c);
    }

    private void versScene(Direction dir, Vector3f sortie) {
        sortie.set((float) (droite.x * dir.getStepX() + droite.z * dir.getStepZ()),
            (float) (arriere.x * dir.getStepX() + arriere.z * dir.getStepZ()), dir.getStepY());
    }
    // ------------------------------------------------------------------ ascension

    private static float contraction(float t) {
        return borne((t - CONTRACTION) / (EXPLOSION - CONTRACTION));
    }

    /** Le noyau agrandi derrière le joueur ; il retient son souffle, puis s'engouffre dans le corps. */
    private void sphereGeante(float t) {
        if (t <= GEANTE || t >= EXPLOSION || premierePersonne) {
            return;
        }
        float u = contraction(t);
        float souffle = doux(t, GEANTE, .55F, GEANTE + .75F, 1, CONTRACTION - .25F, 1, CONTRACTION, 1.07F);
        float r = RAYON_GEANTE * souffle * (1 - .96F * puis(u, .8F));
        float force = lisse((t - GEANTE) / .6F) * recul(geante, r + .5F, r + 1.5F);
        halosGeante(r, force);
        orienterSphere(geante);
        metal(geante, r, .5F * t, .86F * force, .14F + .2F * u, 36, 7);
        gravures(geante, r, t, .8F * force);
        Dessin.additif();
        reflet(geante, r, .7F * force);
        Dessin.translucide();
    }

    private void halosGeante(float r, float force) {
        Dessin.absorbant();
        d.debut("lueur");
        d.lueur(geante.x, geante.y, geante.z, 1.9F * r, Dessin.ombre(OR_SOMBRE, .6F * force));
        d.fin();
        Dessin.additif();
        d.debut("lueur");
        d.lueur(geante.x, geante.y, geante.z, 1.9F * r, argb(OR, .7F * force));
        d.fin();
        Dessin.translucide();
    }

    /** Éclair au ventre, puis anneau horizontal et rayons qui balaient le terrain. */
    private void explosion(float t, boolean dessous) {
        float u = (t - EXPLOSION) / .95F;
        if (u <= 0 || u >= 1) {
            return;
        }
        float r = RAYON_EXPLOSION * (1 - puis(1 - u, 2.4F));
        float force = lisse(u / .06F) * (1 - lisse((u - .35F) / .65F));
        d.debut("halo");
        nappe(r, 2.6F, DANTIAN, force, dessous);
        axeU.set(1, 0, 0);
        axeV.set(0, 1, 0);
        cercle(0, 0, DANTIAN, r, .07F + .015F * r, force, dessous);
        cercle(0, 0, SOL + .06F, .93F * r, .12F, .8F * force, dessous);
        for (int i = 0; i < NB_RAYONS; i++) {
            rayon(rayons[i], r, force * (.5F + .5F * sin(i * 2.4F)), dessous);
        }
        d.fin();
        float eclair = premierePersonne ? 0 : 1 - lisse(u / .55F);
        d.debut("lueur");
        vue.set(d.camera).sub(ventre).normalize();
        p.set(ventre).fma(.6F, vue);
        d.lueur(p.x, p.y, p.z, .8F + 2.2F * lisse(u / .3F),
            dessous ? Dessin.ombre(OR_SOMBRE, .6F * eclair) : argb(OR, .75F * eclair));
        d.fin();
    }

    /** Trait de lumière horizontal, du milieu de l'onde à son front. */
    private void rayon(float a, float r, float force, boolean dessous) {
        float l = .012F * r;
        p.set(r * cos(a), r * sin(a), DANTIAN);
        float vif = Math.max(0, force) * recul(p, 1.2F, 3);
        int c = dessous ? Dessin.ombre(OR_SOMBRE, .6F * vif) : argb(OR_CLAIR, .7F * vif);
        int nul = dessous ? 0xFF000000 : argb(OR_CLAIR, 0);
        axe.set(p.x - d.camera.x, p.y - d.camera.y, p.z - d.camera.z).cross(cos(a), sin(a), 0).normalize(l);
        float x = .45F * p.x;
        float y = .45F * p.y;
        d.point(x - axe.x, y - axe.y, DANTIAN - axe.z, 0, .5F, nul);
        d.point(p.x - axe.x, p.y - axe.y, p.z - axe.z, 0, .5F, c);
        d.point(p.x + axe.x, p.y + axe.y, p.z + axe.z, 1, .5F, c);
        d.point(x + axe.x, y + axe.y, DANTIAN + axe.z, 1, .5F, nul);
    }

    /** Particules projetées par l'explosion, qui retombent lentement jusqu'au sol. */
    private void pluie(float t) {
        float age = t - EXPLOSION;
        if (age <= 0) {
            return;
        }
        for (Goutte g : pluie) {
            float u = age / g.duree;
            if (u >= 1) {
                continue;
            }
            float jet = 1 - (float) Math.exp(-4.5F * age);
            float z = DANTIAN + g.hauteur * jet - (g.hauteur + DANTIAN) * puis(u, 1.5F);
            float a = g.angle + .12F * sin(1.3F * age + g.phase);
            p.set(g.rayon * jet * cos(a), g.rayon * jet * sin(a), Math.max(SOL + .02F, z));
            float eclat = .55F + .45F * sin(7 * t + g.phase);
            float vie = lisse(age / .1F) * (1 - lisse((u - .8F) / .2F)) * recul(p, .7F, 1.6F);
            d.pixel(p.x, p.y, p.z, tailleVue(g.taille), 1, argb(metal(.55F + .4F * eclat), vie));
        }
    }
}
