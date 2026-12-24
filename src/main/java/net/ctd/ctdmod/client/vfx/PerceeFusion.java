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
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.ctd.ctdmod.client.vfx.Corps.Membre;
import net.ctd.ctdmod.tribulation.Transition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Transition vers le royaume 13 : Dao Fusion. Le joueur perçoit la trame de la matière : les arêtes des vrais blocs
 * s'allument, le sol devient une vitre sombre. Une sphère noire dévore des fragments dans sa paume, puis une onde défait le
 * terrain en cubes lumineux, aspirés par une spirale au cœur d'un hypercube géant. L'hypercube se replie enfin dans le joueur.
 * <p>
 * Aucun bloc n'est modifié : le terrain est lu une fois, puis tout est dessiné par-dessus.
 */
final class PerceeFusion extends Percee {

    private static final int OR = 0xFFB347;
    private static final int OR_CLAIR = 0xFFE0A0;
    private static final int OR_SOMBRE = 0x8A5312;
    private static final int VIOLET = 0x9A3DFF;
    private static final int VIOLET_CLAIR = 0xCB8CFF;
    private static final int VIOLET_PALE = 0xEBD4FF;
    private static final int VIOLET_SOMBRE = 0x34106B;
    private static final int NOIR = 0x07030D;
    private static final int ENCRE = 0x120726;
    private static final int VERRE = 0x1D0B40;
    private static final int HORIZON = 0x1B0E30;
    private static final int ZENITH = 0x07040F;

    private static final float DUREE = Transition.duree(13);
    private static final float FIN = DUREE - AURA;
    private static final float LIGNES = .3F;
    private static final float FLOTTAISON = 1;
    private static final float MAINS = 1.2F;
    private static final float SPHERE = 2.7F;
    private static final float ATTRACTION = 3.1F;
    private static final float ONDE = 5.8F;
    private static final float DUREE_ONDE = 1.9F;
    private static final float SPIRALE = 6.1F;
    private static final float STRUCTURE = 6.6F;
    private static final float CONTRACTION = 9.1F;
    private static final float CHOC = 10.1F;
    private static final float RETOUR = CHOC + .3F;

    /** Relevé du terrain : rayon horizontal et vertical en blocs, nombre maximal de faces et d'arêtes gardées. */
    private static final int PORTEE = 8;
    private static final int PORTEE_VERTICALE = 4;
    private static final int MAX_FACES = 240;
    private static final int MAX_ARETES = 270;
    private static final float PORTEE_ARETES = 6.4F;
    private static final float PORTEE_TRAME = 4.6F;
    private static final int NIVEAUX_TRAME = 2;
    private static final int PIECES_VERTICALES = 2;
    private static final int GRIS = 0x8C8C8C;
    private static final int TERRE = 0x866043;
    private static final int HERBE = 0x6A9E45;

    /** Vitesses du front de perception, de l'onde sur les blocs et du retour à la normale (blocs par seconde). */
    private static final float VITESSE_LIGNES = 5;
    private static final float VITESSE_ONDE = 7;
    private static final float VITESSE_RETOUR = 9;

    private static final int NB_FLOTTANTS = 28;
    private static final int NB_OUVERTS = 33;
    private static final int CUBES_PAR_BLOC = 4;
    private static final int NB_ECLATS = 54;
    private static final int NB_RAYONS = 26;
    private static final int NB_MIETTES = 34;
    private static final int NB_VOLUTES = 6;
    private static final int PAS_VOLUTE = 9;
    private static final int BRAS_SPIRALE = 5;
    private static final int PAS_SPIRALE = 22;
    private static final int COTES_SPHERE = 40;
    private static final int COTES_ONDE = 48;
    private static final int COTES_BRUME = 24;
    private static final float[] RAYONS_BRUME = {6.6F, 8, 9.8F, 12, 15, 19, 25};
    private static final int SECTEURS_CIEL = 16;
    private static final int COURONNES_CIEL = 4;
    private static final float RAYON_CIEL = 90;
    private static final float RAYON_ONDE = 22;
    private static final float RAYON_SPHERE = .165F;
    private static final float RAYON_SPIRALE = 7.5F;

    /** Structure : centre dans la scène, taille, distance de l'œil dans la quatrième dimension. */
    private static final Vector3f CENTRE = new Vector3f(0, 5.6F, 4.7F);
    private static final float TAILLE = 1.36F;
    private static final float OEIL_W = 2.35F;
    private static final Vector3f LUMIERE = new Vector3f(-.45F, -.62F, .64F).normalize();

    private static final Map<Integer, Son> SONS = Map.of(
        6, new Son(SoundEvents.AMETHYST_BLOCK_RESONATE, .8F, .5F),
        Math.round(FLOTTAISON * 20) + 4, new Son(SoundEvents.DEEPSLATE_BREAK, .6F, .6F),
        Math.round(SPHERE * 20), new Son(SoundEvents.RESPAWN_ANCHOR_CHARGE, .6F, .6F),
        Math.round(ATTRACTION * 20) + 14, new Son(SoundEvents.SCULK_CATALYST_BLOOM, .9F, .7F),
        Math.round(ONDE * 20), new Son(SoundEvents.WARDEN_SONIC_BOOM, .45F, .7F),
        Math.round(STRUCTURE * 20) + 4, new Son(SoundEvents.CONDUIT_ACTIVATE, .9F, .5F),
        Math.round(CONTRACTION * 20) + 4, new Son(SoundEvents.BEACON_DEACTIVATE, .8F, .5F),
        Math.round(CHOC * 20), new Son(SoundEvents.DRAGON_FIREBALL_EXPLODE, .6F, .6F));

    // ------------------------------------------------------------------ données

    /** Bloc relevé : sa boîte dans le cube unité (minimum puis maximum), sa couleur en surface et dedans, vrai s'il remplit tout le cube. */
    private record Cellule(float[] boite, int rgb, int dedans, boolean pleine) {
    }

    /** Face visible d'un bloc, en coordonnées du monde relatives à {@link #depart}. */
    private record Face(Vector3f[] coins, Direction cote, int rgb, int dedans, float distance) {
        Vector3f centre() {
            return new Vector3f(coins[0]).add(coins[2]).mul(.5F);
        }
    }

    /** Extrémités d'une arête, en seizièmes de bloc. */
    private record Cle(int x0, int y0, int z0, int x1, int y1, int z1) {
    }

    /** Arête d'un bloc ; {@code normale} : somme des normales des faces qu'elle borde. */
    private record Arete(Vector3f a, Vector3f b, Vector3f normale, float distance) {
    }

    /** Cube de matière, à sa place dans le terrain, avec sa couleur, son départ et son mouvement propre. */
    private record Morceau(Vector3f place, float demi, int rgb, float debut, float hauteur, Vector3f axe, float vitesse, float phase) {
    }

    /** Éclat de l'explosion, ou miette qui se détache d'une main. */
    private record Grain(Vector3f place, Vector3f elan, float debut, float duree, float taille, int rgb) {
    }

    /** Polyèdre régulier : sommets sur la sphère unité et arêtes. */
    private record Solide(Vector3f[] sommets, int[][] aretes) {
        /** Les arêtes relient les sommets les plus proches. */
        static Solide de(float[][] points) {
            Vector3f[] s = new Vector3f[points.length];
            float ecart = Float.MAX_VALUE;
            for (int i = 0; i < s.length; i++) {
                s[i] = new Vector3f(points[i]).normalize();
                for (int j = 0; j < i; j++) {
                    ecart = Math.min(ecart, s[i].distance(s[j]));
                }
            }
            List<int[]> a = new ArrayList<>();
            for (int i = 0; i < s.length; i++) {
                for (int j = 0; j < i; j++) {
                    if (s[i].distance(s[j]) < 1.05F * ecart) {
                        a.add(new int[] {i, j});
                    }
                }
            }
            return new Solide(s, a.toArray(new int[0][]));
        }

        boolean lies(int i, int j) {
            for (int[] a : aretes) {
                if (a[0] == Math.max(i, j) && a[1] == Math.min(i, j)) {
                    return true;
                }
            }
            return false;
        }
    }

    private static final float PHI = 1.618034F;
    private static final Solide TETRAEDRE = Solide.de(new float[][] {{1, 1, 1}, {1, -1, -1}, {-1, 1, -1}, {-1, -1, 1}});
    private static final Solide CUBE = Solide.de(signes(1, 1, 1));
    private static final Solide OCTAEDRE = Solide.de(new float[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}});
    private static final Solide ICOSAEDRE = Solide.de(joindre(signes(0, 1, PHI), signes(1, PHI, 0), signes(PHI, 0, 1)));
    private static final Solide DODECAEDRE = Solide.de(
        joindre(signes(1, 1, 1), signes(0, 1 / PHI, PHI), signes(1 / PHI, PHI, 0), signes(PHI, 0, 1 / PHI)));
    private static final Solide[] SYMBOLES = {OCTAEDRE, TETRAEDRE, CUBE};
    private static final int[][] FACES_ICOSAEDRE = triangles(ICOSAEDRE);

    private Cellule[][][] cellules;
    private final List<Face> faces = new ArrayList<>();
    private final List<Arete> aretes = new ArrayList<>();
    private final List<Face> ouverts = new ArrayList<>();
    private final List<Morceau> flottants = new ArrayList<>();
    private final List<Morceau> cubes = new ArrayList<>();
    /** Hauteur du sol visible par colonne, ou NaN. */
    private final float[][] sol = new float[2 * PORTEE + 1][2 * PORTEE + 1];
    private final Grain[] eclats = new Grain[NB_ECLATS];
    private final Grain[] rayons = new Grain[NB_RAYONS];
    private final Grain[][] miettes = new Grain[2][NB_MIETTES];
    /** Coin du bloc du joueur au moment du relevé, et sa position dans ce bloc. */
    private Vec3 depart = Vec3.ZERO;
    private final Vector3f pied = new Vector3f();
    /** Lumière ambiante sur les morceaux de terrain, de 0 à 1. */
    private float clarte = 1;

    /** Du repère du relevé vers les pieds actuels du joueur. */
    private final Vector3f glisse = new Vector3f();
    private final Vector3f cameraMonde = new Vector3f();
    private final Vector3f est = new Vector3f();
    private final Vector3f sud = new Vector3f();
    private final Vector3f[] mains = vecteurs(2);
    private final Vector3f sphere = new Vector3f();
    private final Vector3f poitrine = new Vector3f();
    private final Vector3f[] coins = vecteurs(4);
    private final Vector3f[] axes = vecteurs(3);
    private final Vector3f[] sommets = vecteurs(16);
    private final Vector3f[] gemme = vecteurs(20);
    private final Vector3f[] segment = vecteurs(2);
    private final Vector3f[] volute = vecteurs(PAS_VOLUTE);
    private final Vector3f[] spirale = vecteurs(PAS_SPIRALE);
    private final Vector3f[] polygone = vecteurs(8);
    private final Quaternionf tour = new Quaternionf();
    private final Vector3f p = new Vector3f();
    private final Vector3f q = new Vector3f();
    private final Vector3f u = new Vector3f();
    private final Vector3f v = new Vector3f();
    private final Vector3f n = new Vector3f();
    private final Vector3f vue = new Vector3f();
    private final Vector3f lieu = new Vector3f();

    PerceeFusion(Player joueur, long graine) {
        super(joueur, graine);
        for (int i = 0; i < NB_ECLATS; i++) {
            eclats[i] = new Grain(direction(), direction().mul(entre(2.2F, 6.5F)), entre(0, .06F), entre(.8F, 1.5F), entre(.05F, .16F),
                i % 5 == 0 ? OR : i % 2 == 0 ? ENCRE : VIOLET);
        }
        for (int i = 0; i < NB_RAYONS; i++) {
            rayons[i] = new Grain(direction(), direction(), entre(0, .1F), entre(.45F, .8F), entre(2.5F, 5.5F), i % 4 == 0 ? OR : VIOLET);
        }
        for (Grain[] main : miettes) {
            for (int i = 0; i < NB_MIETTES; i++) {
                main[i] = miette(i);
            }
        }
        if (joueur == null) {
            terrainPlat();
            preparerTerrain();
        }
    }

    private static float[][] signes(float x, float y, float z) {
        List<float[]> s = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            if ((x != 0 || (i & 1) == 0) && (y != 0 || (i & 2) == 0) && (z != 0 || (i & 4) == 0)) {
                s.add(new float[] {(i & 1) == 0 ? x : -x, (i & 2) == 0 ? y : -y, (i & 4) == 0 ? z : -z});
            }
        }
        return s.toArray(new float[0][]);
    }

    private static float[][] joindre(float[][]... listes) {
        List<float[]> s = new ArrayList<>();
        for (float[][] l : listes) {
            Collections.addAll(s, l);
        }
        return s.toArray(new float[0][]);
    }

    private static int[][] triangles(Solide s) {
        List<int[]> f = new ArrayList<>();
        for (int i = 0; i < s.sommets.length; i++) {
            for (int j = 0; j < i; j++) {
                for (int k = 0; k < j; k++) {
                    if (s.lies(i, j) && s.lies(j, k) && s.lies(i, k)) {
                        f.add(new int[] {i, j, k});
                    }
                }
            }
        }
        return f.toArray(new int[0][]);
    }

    private static Vector3f[] vecteurs(int nombre) {
        Vector3f[] sortie = new Vector3f[nombre];
        for (int i = 0; i < nombre; i++) {
            sortie[i] = new Vector3f();
        }
        return sortie;
    }

    private Vector3f direction() {
        float z = entre(-1, 1);
        float a = entre(0, Mth.TWO_PI);
        float r = Mth.sqrt(1 - z * z);
        return new Vector3f(r * cos(a), r * sin(a), z);
    }

    /** Part d'un pixel de la surface de la main ou du poignet (repère du bras, pixels du modèle). */
    private Grain miette(int i) {
        float a = entre(0, Mth.TWO_PI);
        float m = Math.max(Math.abs(cos(a)), Math.abs(sin(a)));
        Vector3f place = new Vector3f(2 * cos(a) / m, entre(6.5F, 10), 2 * sin(a) / m);
        Vector3f elan = new Vector3f(cos(a), entre(-.3F, .5F), 0).mul(entre(.1F, .3F)).add(0, -sin(a) * .15F, entre(.12F, .42F));
        return new Grain(place, elan, entre(0, 1), entre(1.1F, 2), entre(.016F, .036F),
            i % 6 == 0 ? OR : i % 3 == 0 ? VIOLET_CLAIR : i % 3 == 1 ? VIOLET : NOIR);
    }

    // ------------------------------------------------------------------ relevé du terrain

    @Override
    void tick(int tick) {
        if (tick == 0) {
            relever((ClientLevel) joueur.level());
            preparerTerrain();
        }
        if (tick % 10 == 0) {
            clarte = clarteAmbiante((ClientLevel) joueur.level(), joueur.blockPosition().above());
        }
    }

    private static float clarteAmbiante(ClientLevel monde, BlockPos pos) {
        float ciel = monde.getBrightness(LightLayer.SKY, pos) / 15F * monde.getSkyDarken(1);
        return Math.max(.3F, Math.max(ciel, monde.getBrightness(LightLayer.BLOCK, pos) / 15F));
    }

    /** Lit une seule fois les blocs proches, sans rien modifier. */
    private void relever(ClientLevel monde) {
        BlockPos origine = joueur.blockPosition();
        depart = Vec3.atLowerCornerOf(origine);
        pied.set(joueur.position().subtract(depart).toVector3f());
        cellules = new Cellule[2 * PORTEE + 1][2 * PORTEE_VERTICALE + 1][2 * PORTEE + 1];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -PORTEE; x <= PORTEE; x++) {
            for (int y = -PORTEE_VERTICALE; y <= PORTEE_VERTICALE; y++) {
                for (int z = -PORTEE; z <= PORTEE; z++) {
                    pos.setWithOffset(origine, x, y, z);
                    cellules[x + PORTEE][y + PORTEE_VERTICALE][z + PORTEE] = cellule(monde, pos);
                }
            }
        }
    }

    private static Cellule cellule(ClientLevel monde, BlockPos pos) {
        BlockState etat = monde.getBlockState(pos);
        // la neige fine n'arrête pas le joueur, mais elle cache le bloc du dessous
        VoxelShape forme = etat.is(Blocks.SNOW) ? etat.getShape(monde, pos) : etat.getCollisionShape(monde, pos);
        if (forme.isEmpty()) {
            return null;
        }
        AABB b = forme.bounds();
        float[] boite = {borne((float) b.minX), borne((float) b.minY), borne((float) b.minZ), borne((float) b.maxX), borne((float) b.maxY),
            borne((float) b.maxZ)};
        int carte = etat.getMapColor(monde, pos).col;
        int rgb = carte == 0 ? GRIS : melange(.12F, carte, 0);
        return new Cellule(boite, rgb, etat.is(BlockTags.DIRT) ? TERRE : rgb, etat.isCollisionShapeFullBlock(monde, pos));
    }

    /** Terrain de remplacement quand il n'y a pas de monde (aperçu hors du jeu). */
    private void terrainPlat() {
        cellules = new Cellule[2 * PORTEE + 1][2 * PORTEE_VERTICALE + 1][2 * PORTEE + 1];
        float[] boite = {0, 0, 0, 1, 1, 1};
        for (Cellule[][] tranche : cellules) {
            for (int y = 0; y < PORTEE_VERTICALE; y++) {
                for (int z = 0; z < tranche[y].length; z++) {
                    tranche[y][z] = new Cellule(boite, y == PORTEE_VERTICALE - 1 ? HERBE : TERRE, TERRE, true);
                }
            }
        }
    }

    /** Null aussi hors du relevé. */
    private Cellule en(int x, int y, int z) {
        return dedans(x, y, z) ? cellules[x + PORTEE][y + PORTEE_VERTICALE][z + PORTEE] : null;
    }

    private static boolean dedans(int x, int y, int z) {
        return Math.abs(x) <= PORTEE && Math.abs(y) <= PORTEE_VERTICALE && Math.abs(z) <= PORTEE;
    }

    private boolean pleine(int x, int y, int z) {
        Cellule c = en(x, y, z);
        return c != null && c.pleine;
    }

    private void preparerTerrain() {
        parcourirAir();
        faces.sort(Comparator.comparingDouble(Face::distance));
        if (faces.size() > MAX_FACES) {
            faces.subList(MAX_FACES, faces.size()).clear();
        }
        relierAretes();
        for (float[] colonne : sol) {
            Arrays.fill(colonne, Float.NaN);
        }
        List<Face> dessus = new ArrayList<>();
        for (Face f : faces) {
            if (f.cote == Direction.UP) {
                Vector3f c = f.centre();
                int i = Mth.floor(c.x) + PORTEE;
                int j = Mth.floor(c.z) + PORTEE;
                if (Float.isNaN(sol[i][j])) {
                    sol[i][j] = c.y;
                }
                dessus.add(f);
            }
        }
        List<Face> choix = new ArrayList<>(dessus.isEmpty() ? faces : dessus);
        Collections.shuffle(choix, hasard);
        for (Face f : choix) {
            if (f.distance > 1.1F && f.distance < PORTEE_ARETES && ouverts.size() < NB_OUVERTS) {
                ouverts.add(f);
                for (int k = 0; k < CUBES_PAR_BLOC; k++) {
                    cubes.add(quart(f, k));
                }
            }
        }
        choix.removeIf(f -> f.distance < .9F || f.distance > 5.2F);
        for (int i = 0; i < NB_FLOTTANTS && !choix.isEmpty(); i++) {
            flottants.add(flottant(choix.get(hasard.nextInt(choix.size())), i));
        }
        cellules = null;
    }

    /** Parcourt l'air depuis le joueur : seules comptent les faces qu'on peut voir, pas celles des grottes voisines. */
    private void parcourirAir() {
        boolean[][][] vus = new boolean[2 * PORTEE + 1][2 * PORTEE_VERTICALE + 1][2 * PORTEE + 1];
        Deque<int[]> file = new ArrayDeque<>();
        file.add(new int[] {0, pleine(0, 1, 0) ? 0 : 1, 0});
        while (!file.isEmpty()) {
            int[] c = file.poll();
            if (vus[c[0] + PORTEE][c[1] + PORTEE_VERTICALE][c[2] + PORTEE]) {
                continue;
            }
            vus[c[0] + PORTEE][c[1] + PORTEE_VERTICALE][c[2] + PORTEE] = true;
            Cellule ici = en(c[0], c[1], c[2]);
            for (Direction cote : Direction.values()) {
                int x = c[0] + cote.getStepX();
                int y = c[1] + cote.getStepY();
                int z = c[2] + cote.getStepZ();
                boolean voisinPlein = pleine(x, y, z);
                if (voisinPlein) {
                    ajouterFace(x, y, z, cote.getOpposite());
                } else if (dedans(x, y, z)) {
                    file.add(new int[] {x, y, z});
                }
                if (ici != null && !ici.pleine && !(voisinPlein && auBord(ici.boite, cote))) {
                    ajouterFace(c[0], c[1], c[2], cote);
                }
            }
        }
    }

    private static boolean auBord(float[] boite, Direction cote) {
        int axe = cote.getAxis().ordinal();
        return cote.getAxisDirection() == Direction.AxisDirection.POSITIVE ? boite[axe + 3] == 1 : boite[axe] == 0;
    }

    private void ajouterFace(int x, int y, int z, Direction cote) {
        Cellule c = en(x, y, z);
        int axe = cote.getAxis().ordinal();
        int a1 = (axe + 1) % 3;
        int a2 = (axe + 2) % 3;
        Vector3f[] coins = vecteurs(4);
        for (int i = 0; i < 4; i++) {
            coins[i].setComponent(axe, c.boite[cote.getAxisDirection() == Direction.AxisDirection.POSITIVE ? axe + 3 : axe]);
            coins[i].setComponent(a1, c.boite[i == 1 || i == 2 ? a1 + 3 : a1]);
            coins[i].setComponent(a2, c.boite[i >= 2 ? a2 + 3 : a2]);
            coins[i].add(x, y, z);
        }
        Vector3f milieu = new Vector3f(coins[0]).add(coins[2]).mul(.5F);
        float distance = eloignement(milieu);
        if (distance < PORTEE) {
            faces.add(new Face(coins, cote, c.rgb, c.dedans, distance));
        }
    }

    /** Distance au joueur dans le repère du relevé ; la hauteur compte moins : le front monte vite sur les murs. */
    private float eloignement(Vector3f point) {
        float dx = point.x - pied.x;
        float dy = .6F * (point.y - pied.y);
        float dz = point.z - pied.z;
        return Mth.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Une seule arête là où deux faces se touchent. */
    private void relierAretes() {
        Map<Cle, Arete> trouvees = new LinkedHashMap<>();
        for (Face f : faces) {
            for (int i = 0; i < 4; i++) {
                Vector3f a = f.coins[i];
                Vector3f b = f.coins[(i + 1) % 4];
                boolean ordre = a.x + a.y + a.z < b.x + b.y + b.z;
                Vector3f a1 = ordre ? a : b;
                Vector3f b1 = ordre ? b : a;
                Vector3f milieu = new Vector3f(a).lerp(b, .5F);
                trouvees.computeIfAbsent(new Cle(cran(a1.x), cran(a1.y), cran(a1.z), cran(b1.x), cran(b1.y), cran(b1.z)),
                    k -> new Arete(a1, b1, new Vector3f(), eloignement(milieu))).normale.add(f.cote.step());
            }
        }
        for (Arete a : trouvees.values()) {
            if (a.distance < PORTEE_ARETES && a.normale.lengthSquared() > .1F && aretes.size() < MAX_ARETES) {
                aretes.add(a);
            }
        }
    }

    private static int cran(float x) {
        return Math.round(16 * x);
    }

    /** Quart de la couche haute d'un bloc : à sa place, il se confond avec lui. */
    private Morceau quart(Face f, int k) {
        Vector3f place = f.centre().lerp(f.coins[k], .5F).sub(f.cote.step().mul(.25F));
        return new Morceau(place, .245F, melange(entre(0, .25F), k == 0 ? f.dedans : f.rgb, 0), ONDE + f.distance / VITESSE_ONDE + entre(0, .25F),
            entre(.5F, 1.6F), direction(), entre(-1.6F, 1.6F), entre(0, 1));
    }

    private Morceau flottant(Face f, int i) {
        float demi = entre(.07F, .15F);
        Vector3f place = f.centre().add(f.cote.step().mul(-demi)).add(entre(-.35F, .35F), 0, entre(-.35F, .35F));
        return new Morceau(place, demi, melange(entre(0, .2F), i % 2 == 0 ? f.dedans : f.rgb, 0),
            FLOTTAISON + entre(0, 1), entre(.45F, 2.1F), direction(), entre(-1.2F, 1.2F), entre(0, 1));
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

    /** Plongée sur le terrain, approche de la paume, recul et contre-plongée sur la structure, retour sur les mains. */
    @Override
    Cadre cadre(float t) {
        float lacet = doux(t, 0, 0, 1.7F, -18, 3.4F, -30, 5.3F, -36, 7.2F, -6, 9.1F, 10, CHOC, 5, FIN, 0);
        float tangage = doux(t, 0, 8, 1.5F, 26, 2.3F, 25, 3.4F, 12, 5.3F, 10, 6.4F, 9, 7.4F, -9, 9.1F, -10, CHOC, 4, FIN, 8);
        float distance = doux(t, 0, 4, 1.5F, 5, 2.3F, 4.6F, 3.4F, 2.7F, 5.2F, 2.6F, 6.3F, 5.6F, 7.4F, 6.4F, 9.1F, 6.2F, CHOC, 4.8F, FIN, 2.7F);
        float hauteur = doux(t, 0, 1.1F, 2.3F, .8F, 3.4F, 1.25F, 5.3F, 1.25F, 6.3F, 1.5F, 7.4F, 2.9F, 9.1F, 3, CHOC, 1.3F, FIN, 1.1F);
        return new Cadre(lacet, tangage, distance, hauteur);
    }

    /** Regard sur les mains, paume tendue, bras grands ouverts sur l'onde, repli sur la poitrine, puis les deux mains offertes. */
    @Override
    void poser(PlayerModel<?> m, float t) {
        float force = doux(t, .1F, 0, 1, 1, DUREE - .6F, 1, DUREE, 0);
        float percoit = doux(t, .4F, 0, 1.5F, 1, SPHERE - .4F, 1, SPHERE + .3F, 0);
        float paume = doux(t, SPHERE - .4F, 0, SPHERE + .3F, 1, ONDE - .5F, 1, ONDE - .15F, 0);
        float serre = doux(t, ONDE - .5F, 0, ONDE - .15F, 1, ONDE + .12F, 0);
        float ouvre = doux(t, ONDE - .12F, 0, ONDE + .2F, 1, CONTRACTION, 1, CHOC - .15F, 0);
        float recoit = doux(t, CONTRACTION, 0, CHOC - .15F, 1, CHOC, 1, CHOC + .5F, 0);
        float offre = doux(t, CHOC + .1F, 0, FIN - .3F, 1);
        float souffle = .04F * sin(1.7F * t);
        m.head.xRot = Mth.lerp(force, m.head.xRot, .3F * percoit + .12F * paume + .25F * serre - .16F * ouvre + .35F * recoit + .2F * offre);
        m.head.yRot = Mth.lerp(force, m.head.yRot, .3F * paume);
        for (int cote = -1; cote <= 1; cote += 2) {
            var bras = cote < 0 ? m.rightArm : m.leftArm;
            float tendu = cote < 0 ? paume : 0;
            float libre = cote < 0 ? 0 : paume;
            bras.xRot = Mth.lerp(force, bras.xRot,
                -.62F * percoit - 1.3F * tendu - .5F * libre - 1.3F * serre - .25F * ouvre - 1.25F * recoit - 1.02F * offre + souffle);
            bras.yRot = Mth.lerp(force, bras.yRot, cote * (-.05F * percoit - .5F * tendu + .5F * serre + .55F * recoit - .28F * offre));
            bras.zRot = Mth.lerp(force, bras.zRot,
                -cote * (.22F * percoit + .1F * tendu + .4F * libre + 1.15F * ouvre + .12F * offre + .5F * souffle));
            var jambe = cote < 0 ? m.rightLeg : m.leftLeg;
            jambe.xRot *= 1 - force;
            jambe.zRot = Mth.lerp(force, jambe.zRot, -cote * (.04F + .07F * ouvre) * force);
        }
    }

    /** Assombrissement du ciel, levé après l'explosion. */
    private static float penombre(float t) {
        return doux(t, .3F, 0, 2.4F, .6F, ONDE, .7F, ONDE + 1, 1, CHOC, 1, FIN + .2F, 0);
    }

    @Override
    int brume(float t) {
        return argb(HORIZON, .85F * penombre(t));
    }

    @Override
    int voile(float t) {
        return argb(0x14051F, lin(t, ONDE - .05F, 0, ONDE + .12F, .15F, ONDE + .7F, 0, CHOC - .06F, 0, CHOC + .06F, .35F, CHOC + .22F, .3F,
            CHOC + .75F, 0));
    }

    @Override
    float secousse(float t) {
        return lin(t, ONDE, 0, ONDE + .1F, .32F, ONDE + 1, 0, CHOC - .8F, 0, CHOC - .05F, .16F, CHOC + .05F, .5F, CHOC + .8F, 0);
    }

    // ------------------------------------------------------------------ rendu

    @Override
    void dessiner(float t) {
        placer(t);

        Dessin.translucide();
        d.debutCouleur();
        ciel(t);
        nappes(t);
        vitre(t);
        d.fin();
        Dessin.additif();
        d.debut("halo");
        trame(t);
        aretes(t);
        d.fin();
        spirale(t);

        Dessin.translucide();
        RenderSystem.depthMask(true);
        d.debutCouleur();
        flottants(t);
        cubes(t);
        structure(t);
        eclats(t);
        d.fin();
        RenderSystem.depthMask(false);

        Dessin.additif();
        if (!premierePersonne) {
            // un peu en avant du corps, sinon leurs surfaces se confondent
            Vector3f devant = new Vector3f(d.camera).sub(0, 0, 1).normalize(.028F);
            corps.silhouette(d, devant, 1, true, argb(VIOLET_PALE, .75F * penombre(t)));
        }
        verre(t);
        for (int passe = 0; passe < 2; passe++) {
            boolean fond = passe == 0;
            melanger(fond);
            enveloppe(t, fond);
            onde(t, fond);
            if (!premierePersonne) {
                aurasDesMains(t, fond);
                symboles(t, fond);
            }
        }
        lumieres(t);
        if (!premierePersonne) {
            sphere(t);
            miettes(t);
        }
        explosion(t);
        Dessin.additif();
    }

    private static void melanger(boolean fond) {
        if (fond) {
            Dessin.absorbant();
        } else {
            Dessin.additif();
        }
    }

    private static int melange(float x, int a, int b) {
        return FastColor.ARGB32.lerp(borne(x), 0xFF000000 | a, 0xFF000000 | b) & 0xFFFFFF;
    }

    /** Vaut 0 au contact de la caméra : rien ne doit la boucher. */
    private float recul(Vector3f point, float debut, float fin) {
        return lisse((point.distance(d.camera) - debut) / (fin - debut));
    }

    /** Position de la caméra dans le relevé, mains, paume et poitrine. */
    private void placer(float t) {
        glisse.set(pied).negate();
        if (joueur != null) {
            Vec3 ici = joueur.getPosition(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
            glisse.set(depart.subtract(ici).toVector3f());
        }
        d.scene(est.set(1, 0, 0));
        d.scene(sud.set(0, 0, 1));
        cameraMonde.set(d.camera.dot(est), d.camera.z, d.camera.dot(sud)).sub(glisse);
        corps.point(d, Membre.BRAS_DROIT, -1, 9, 0, mains[0]);
        corps.point(d, Membre.BRAS_GAUCHE, 1, 9, 0, mains[1]);
        corps.point(d, Membre.BRAS_DROIT, -1, 11, 0, sphere).add(0, -.05F, .3F + .015F * sin(2.3F * t));
        corps.point(d, Membre.TORSE, 0, 4, 0, poitrine);
    }

    /** Du relevé vers la scène. */
    private Vector3f versScene(Vector3f place, Vector3f sortie) {
        return d.scene(sortie.set(place).add(glisse));
    }

    // ------------------------------------------------------------------ ciel et terrain

    /** Dôme violet presque noir. */
    private void ciel(float t) {
        float force = penombre(t);
        if (force <= 0) {
            return;
        }
        vue.set(d.ecranY).cross(d.ecranX);
        for (int j = 0; j < COURONNES_CIEL; j++) {
            for (int i = 0; i < SECTEURS_CIEL; i++) {
                float a = Mth.TWO_PI * (i + .5F) / SECTEURS_CIEL;
                float b = Mth.HALF_PI * (j + .5F) / COURONNES_CIEL;
                if (vue.dot(cos(b) * cos(a), cos(b) * sin(a), sin(b)) < .1F) {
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
        d.point(RAYON_CIEL * cos(b) * cos(a), RAYON_CIEL * cos(b) * sin(a), RAYON_CIEL * sin(b),
            argb(melange(1.6F * k, HORIZON, ZENITH), (.84F - .1F * k) * force));
    }

    /** Nappes d'ombre dressées de plus en plus loin : le paysage s'éteint au-delà du terrain transformé, quel que soit son relief. */
    private void nappes(float t) {
        float force = penombre(t);
        if (force <= 0) {
            return;
        }
        for (float r : RAYONS_BRUME) {
            for (int i = 0; i < COTES_BRUME; i++) {
                float a = Mth.TWO_PI * i / COTES_BRUME;
                float b = Mth.TWO_PI * (i + 1) / COTES_BRUME;
                float x = r * cos((a + b) / 2);
                float y = r * sin((a + b) / 2);
                // seulement le côté opposé à la caméra : rien entre elle et le joueur
                if (x * (x - d.camera.x) + y * (y - d.camera.y) <= 0 || vue.dot(x - d.camera.x, y - d.camera.y, 0) < 0) {
                    continue;
                }
                int bas = argb(ENCRE, .2F * force);
                int haut = argb(HORIZON, 0);
                d.point(r * cos(a), r * sin(a), -5, bas);
                d.point(r * cos(b), r * sin(b), -5, bas);
                d.point(r * cos(b), r * sin(b), .4F * r, haut);
                d.point(r * cos(a), r * sin(a), .4F * r, haut);
            }
        }
    }

    /** Part du terrain encore transformée à cette distance : le front du retour la ramène à 0. */
    private static float transformation(float t, float distance) {
        return 1 - lisse((t - RETOUR - distance / VITESSE_RETOUR) / .3F);
    }

    /** Voile sombre sur chaque face : le sol devient une vitre fumée, puis un vide là où les blocs se défont. */
    private void vitre(float t) {
        if (t > RETOUR + PORTEE / VITESSE_RETOUR + .3F) {
            return;
        }
        for (Face f : faces) {
            face(f, t, false);
        }
        if (t > ONDE) {
            for (Face f : ouverts) {
                face(f, t, true);
            }
        }
    }

    private void face(Face f, float t, boolean ouverte) {
        if (f.distance > 7.6F) {
            return;
        }
        Vector3f normale = f.cote.step();
        for (Vector3f coin : f.coins) {
            float r = eloignement(coin);
            float alpha = ouverte ? .8F * lisse((t - ONDE - f.distance / VITESSE_ONDE) / .2F)
                : .66F * lisse((t - LIGNES - .25F - r / VITESSE_LIGNES) / .9F) + .14F * lisse((t - ONDE - r / VITESSE_ONDE) / .25F);
            alpha *= transformation(t, r) * (1 - lisse((r - 4.5F) / 3.3F));
            versScene(p.set(coin).fma(ouverte ? .012F : .008F, normale), q);
            d.point(q, argb(ouverte ? NOIR : VERRE, alpha));
        }
    }

    /**
     * Quadrillage des blocs enfouis, vu à travers la surface : chaque ligne est ramenée sur la face du dessus, là où le regard
     * la traverse. Rien n'est ainsi tracé par-dessus le joueur.
     */
    private void trame(float t) {
        float force = doux(t, .9F, 0, 2.1F, 1, SPHERE, 1, SPHERE + 1.2F, .45F, ONDE, .45F, ONDE + .5F, 0);
        if (force <= 0) {
            return;
        }
        for (Face f : faces) {
            if (f.cote != Direction.UP || f.distance > PORTEE_TRAME) {
                continue;
            }
            float h = f.coins[0].y;
            float oeil = cameraMonde.y - h;
            if (oeil < .4F) {
                continue;
            }
            float alpha = force * lisse((t - .7F - f.distance / VITESSE_LIGNES) / .8F) * (1 - lisse((f.distance - 2.8F) / 1.8F));
            float x0 = Math.min(f.coins[0].x, f.coins[2].x);
            float z0 = Math.min(f.coins[0].z, f.coins[2].z);
            for (int k = 1; k <= NIVEAUX_TRAME; k++) {
                float s = oeil / (oeil + k);
                int c = argb(k == 1 ? VIOLET : VIOLET_SOMBRE, alpha * (k == 1 ? .55F : .7F));
                for (int i = Mth.ceil(cameraMonde.x + (x0 - cameraMonde.x) / s); cameraMonde.x + (i - cameraMonde.x) * s < x0 + 1; i++) {
                    float x = cameraMonde.x + (i - cameraMonde.x) * s;
                    ligneAuSol(x, z0, x, z0 + 1, h, .026F * s, c, c);
                }
                for (int i = Mth.ceil(cameraMonde.z + (z0 - cameraMonde.z) / s); cameraMonde.z + (i - cameraMonde.z) * s < z0 + 1; i++) {
                    float z = cameraMonde.z + (i - cameraMonde.z) * s;
                    ligneAuSol(x0, z, x0 + 1, z, h, .026F * s, c, c);
                }
            }
            montant(x0, z0, h, oeil / (oeil + NIVEAUX_TRAME), alpha);
        }
    }

    /** Arête verticale enfouie sous le coin d'un bloc, par morceaux : chacun ne se trace que sur un sol à la même hauteur. */
    private void montant(float x, float z, float h, float s, float alpha) {
        float dx = (cameraMonde.x - x) * (1 - s);
        float dz = (cameraMonde.z - z) * (1 - s);
        for (int i = 0; i < PIECES_VERTICALES; i++) {
            float a = (float) i / PIECES_VERTICALES;
            float b = (i + 1F) / PIECES_VERTICALES;
            int colonne = Mth.floor(x + dx * (a + b) / 2) + PORTEE;
            int rangee = Mth.floor(z + dz * (a + b) / 2) + PORTEE;
            if (colonne >= 0 && rangee >= 0 && colonne < sol.length && rangee < sol.length && Math.abs(sol[colonne][rangee] - h) < .01F) {
                ligneAuSol(x + dx * a, z + dz * a, x + dx * b, z + dz * b, h, .02F, argb(VIOLET, .6F * alpha * (1 - a)),
                    argb(VIOLET, .6F * alpha * (1 - b)));
            }
        }
    }

    private void ligneAuSol(float x0, float z0, float x1, float z1, float h, float largeur, int c0, int c1) {
        if (c0 >>> 24 < 6 && c1 >>> 24 < 6) {
            return;
        }
        bande(p.set(x0, h + .014F, z0), q.set(x1, h + .014F, z1), Direction.UP.step(), largeur, c0, c1);
    }

    /** Trait à plat sur une surface, donné dans le repère du relevé (texture « halo »). */
    private void bande(Vector3f a, Vector3f b, Vector3f normale, float demi, int ca, int cb) {
        v.set(b).sub(a).cross(normale).normalize(demi);
        versScene(u.set(a).sub(v), coins[0]);
        versScene(u.set(b).sub(v), coins[1]);
        versScene(u.set(b).add(v), coins[2]);
        versScene(u.set(a).add(v), coins[3]);
        for (int i = 0; i < 4; i++) {
            d.point(coins[i].x, coins[i].y, coins[i].z, i < 2 ? 0 : 1, .5F, i == 0 || i == 3 ? ca : cb);
        }
    }

    /** Arêtes des vrais blocs : or au passage d'un front, violettes ensuite. */
    private void aretes(float t) {
        if (t > RETOUR + PORTEE / VITESSE_RETOUR + .4F) {
            return;
        }
        for (Arete e : aretes) {
            float age = t - LIGNES - e.distance / VITESSE_LIGNES;
            if (age <= 0) {
                continue;
            }
            float eclair = passage(age) + .8F * passage(t - ONDE - e.distance / VITESSE_ONDE) + passage(t - RETOUR - e.distance / VITESSE_RETOUR);
            float calme = (.5F + .14F * sin(2.2F * t - 1.4F * e.distance)) * doux(t, SPHERE, 1, SPHERE + 1, .65F, ONDE, .65F, ONDE + 1, 1);
            float alpha = (lisse(age / .2F) * calme * transformation(t, e.distance) + .5F * eclair) * (1 - lisse((e.distance - 4.2F) / 2.2F));
            if (alpha < .01F) {
                continue;
            }
            n.set(e.normale).normalize();
            float demi = .042F + .03F * borne(eclair);
            boolean plate = e.normale.x * e.normale.y == 0 && e.normale.y * e.normale.z == 0 && e.normale.x * e.normale.z == 0;
            float ecart = plate ? .018F : .75F * demi;
            int c = argb(melange(eclair, VIOLET, OR), alpha);
            bande(p.set(e.a).fma(ecart, n), q.set(e.b).fma(ecart, n), n, demi, c, c);
        }
    }

    /** Éclat bref quand un front passe. */
    private static float passage(float age) {
        return age <= 0 ? 0 : borne(age / .08F) * puis(1 - borne(age / .65F), 2);
    }

    // ------------------------------------------------------------------ matière

    /**
     * Cube plein, seulement ses faces tournées vers la caméra.
     *
     * @param eclat 0 : matière éclairée par le monde ; 1 : cube de lumière
     */
    private void cube(Vector3f centre, float demi, int rgb, float eclat, float alpha) {
        if (demi < .002F) {
            return;
        }
        for (int i = 0; i < 3; i++) {
            Vector3f normale = axes[i];
            float devant = vue.set(d.camera).sub(centre).dot(normale);
            if (Math.abs(devant) <= demi) {
                continue;
            }
            float sens = Math.signum(devant) * demi;
            float jour = .5F + .5F * Math.max(0, Math.signum(devant) * normale.dot(LUMIERE));
            int mat = melange(1 - jour * clarte, rgb, 0);
            int bas = melange(eclat, mat, melange(.45F * (1 - jour), rgb, NOIR));
            int haut = melange(.38F * eclat, bas, VIOLET_PALE);
            Vector3f a = axes[(i + 1) % 3];
            Vector3f b = axes[(i + 2) % 3];
            for (int k = 0; k < 4; k++) {
                float sa = k == 1 || k == 2 ? demi : -demi;
                float sb = k >= 2 ? demi : -demi;
                u.set(centre).fma(sens, normale).fma(sa, a).fma(sb, b);
                d.point(u, argb(k == 2 ? haut : bas, alpha));
            }
        }
    }

    /** Oriente les cubes : d'abord comme les blocs du monde, puis tournés de {@code angle}. */
    private void orienter(Vector3f axe, float angle) {
        axes[0].set(est);
        axes[1].set(sud);
        axes[2].set(0, 0, 1);
        if (angle != 0) {
            tour.rotationAxis(angle, axe.x, axe.y, axe.z);
            for (Vector3f a : axes) {
                tour.transform(a);
            }
        }
    }

    /** Fragments qui flottent, puis que la sphère attire et défait en lumière. */
    private void flottants(float t) {
        if (t < FLOTTAISON || t > ONDE) {
            return;
        }
        for (Morceau m : flottants) {
            float age = t - m.debut;
            if (age <= 0) {
                continue;
            }
            float monte = lisse(age / 1.5F);
            versScene(m.place, lieu).z += m.hauteur * monte + .06F * monte * sin(1.5F * t + 9 * m.phase);
            float chute = borne((t - ATTRACTION - 1.3F * m.phase) / 1.2F);
            float avance = chute * chute * (1.6F - .6F * chute);
            float ampleur = sin(Math.PI * avance) * (.25F + .5F * m.phase);
            lieu.lerp(sphere, avance);
            lieu.x += ampleur * cos(5 * avance + 6 * m.phase);
            lieu.z += ampleur * sin(5 * avance + 6 * m.phase);
            float taille = m.demi * recul(lieu, .8F, 1.8F);
            orienter(m.axe, monte * m.vitesse * age);
            float defait = lisse((chute - .3F) / .5F);
            if (defait <= 0) {
                cube(lieu, taille, m.rgb, 0, 1);
            } else if (chute < 1) {
                decomposer(taille, m.rgb, defait);
            }
        }
    }

    /** Le cube se sépare en huit, de plus en plus petits et lumineux. */
    private void decomposer(float taille, int rgb, float defait) {
        for (int k = 0; k < 8; k++) {
            float ecart = taille * (.5F + 1.5F * defait * (1 - .5F * defait));
            q.set(lieu).fma((k & 1) == 0 ? ecart : -ecart, axes[0]).fma((k & 2) == 0 ? ecart : -ecart, axes[1])
                .fma((k & 4) == 0 ? ecart : -ecart, axes[2]);
            float demi = taille * (.5F - .36F * defait);
            int teinte = melange(1.6F * defait, rgb, k % 3 == 0 ? OR : VIOLET_CLAIR);
            if (defait < .5F) {
                cube(q, demi, teinte, borne(1.6F * defait), 1);
            } else {
                // plus que des grains de lumière
                d.pixel(q.x, q.y, q.z, 1.7F * demi, 1, argb(teinte, 1));
            }
        }
    }

    /** Position d'un cube du terrain : il se soulève, puis suit la spirale jusqu'au cœur de la structure. */
    private float suivre(Morceau m, float t) {
        float age = t - m.debut;
        float leve = lisse(age / .9F);
        versScene(m.place, lieu);
        // plus bas devant le joueur, pour ne pas le cacher
        lieu.z += m.hauteur * leve * (lieu.y < 0 ? Mth.lerp(borne(Math.abs(lieu.x) - .8F), .25F, 1) : 1);
        // les quatre quarts s'écartent les uns des autres
        lieu.fma(.22F * leve * sin(9 * m.phase), est).fma(.22F * leve * cos(9 * m.phase), sud);
        float chute = borne((age - .75F - .5F * m.phase) / 1.75F);
        float avance = chute * chute * (3 - 2 * chute);
        float x = lieu.x - CENTRE.x;
        float z = lieu.z - CENTRE.z;
        float r = Mth.sqrt(x * x + z * z) * (1 - avance) * (1 + .35F * sin(Math.PI * avance));
        float a = (float) Mth.atan2(z, x) - 3.4F * puis(chute, 1.5F);
        lieu.set(CENTRE.x + r * cos(a), Mth.lerp(lisse(1.3F * chute), lieu.y, CENTRE.y), CENTRE.z + r * sin(a));
        return chute;
    }

    /** Les blocs ouverts par l'onde se fragmentent en cubes de lumière, aspirés par la spirale. */
    private void cubes(float t) {
        if (t < ONDE || t > CONTRACTION + .4F) {
            return;
        }
        for (Morceau m : cubes) {
            float age = t - m.debut;
            if (age <= 0) {
                continue;
            }
            float chute = suivre(m, t);
            if (chute >= 1) {
                continue;
            }
            orienter(m.axe, m.vitesse * age * lisse(age / .6F));
            float lumiere = lisse(age / .8F);
            float taille = m.demi * (1 - .42F * lumiere) * (1 - .82F * chute) * recul(lieu, 1.2F, 2.6F);
            int teinte = m.phase < .16F ? OR : m.phase < .4F ? VIOLET_SOMBRE : m.phase < .85F ? VIOLET : VIOLET_CLAIR;
            cube(lieu, taille, melange(.85F * lumiere, m.rgb, teinte), lumiere, 1);
        }
    }

    // ------------------------------------------------------------------ spirale et structure

    private static float presenceSpirale(float t) {
        return doux(t, SPIRALE, 0, SPIRALE + 1.2F, 1, CONTRACTION, 1, CONTRACTION + .6F, 0);
    }

    /** Entonnoir de bras violets et or sur le ciel noir, qui s'enfonce derrière la structure. */
    private void spirale(float t) {
        float force = presenceSpirale(t);
        if (force <= 0) {
            return;
        }
        d.debut("lueur");
        d.lueur(CENTRE.x, CENTRE.y + 3, CENTRE.z, 9 * force, argb(VIOLET, .34F * force));
        d.fin();
        d.debut("halo");
        for (int i = 0; i < BRAS_SPIRALE; i++) {
            for (int k = 0; k < PAS_SPIRALE; k++) {
                float s = (float) k / (PAS_SPIRALE - 1);
                float r = RAYON_SPIRALE * puis(s, 1.3F) * (.5F + .5F * force);
                float a = Mth.TWO_PI * i / BRAS_SPIRALE + 4.2F * (1 - s) * (1 - .3F * s) - .9F * (t - SPIRALE) + 2 * (1 - force);
                spirale[k].set(CENTRE.x + r * cos(a), CENTRE.y + .6F + 2.6F * (1 - s), CENTRE.z + r * sin(a));
            }
            int rgb = i == 0 ? OR : VIOLET;
            d.ruban(spirale, s -> .08F + s * (.95F - .5F * s),
                s -> argb(melange(s * 1.4F, VIOLET_CLAIR, rgb), .85F * force * (1 - s) * lisse(s * 8)));
        }
        d.fin();
    }

    /** Taille de la structure : elle se déploie, se tend un instant, puis s'effondre dans le joueur. */
    private static float ampleur(float t) {
        return doux(t, STRUCTURE, 0, STRUCTURE + 1.3F, 1, CONTRACTION, 1, CONTRACTION + .22F, 1.07F, CHOC - .3F, .4F, CHOC, .03F);
    }

    private boolean structureVisible(float t) {
        return t > STRUCTURE && t < CHOC && !(premierePersonne && t > CONTRACTION + .3F);
    }

    private void placerStructure(float t) {
        lieu.set(CENTRE).lerp(poitrine, lisse((t - CONTRACTION - .1F) / (CHOC - CONTRACTION - .4F)));
        // la rotation s'emballe pendant la contraction
        float acceleration = 7 * puis(borne((t - CONTRACTION) / (CHOC - CONTRACTION)), 2.5F);
        float a = .55F * (t - STRUCTURE) + acceleration;
        float b = .38F * (t - STRUCTURE) + .5F * acceleration;
        tour.rotationZYX(.3F + .3F * (t - STRUCTURE) + acceleration, .35F, .3F);
        for (int i = 0; i < 16; i++) {
            float x = (i & 1) == 0 ? 1 : -1;
            float y = (i & 2) == 0 ? 1 : -1;
            float z = (i & 4) == 0 ? 1 : -1;
            float w = (i & 8) == 0 ? 1 : -1;
            float x1 = x * cos(a) - w * sin(a);
            float w1 = x * sin(a) + w * cos(a);
            float z1 = z * cos(b) - y * sin(b);
            float y1 = z * sin(b) + y * cos(b);
            sommets[i].set(x1, y1, z1).mul(TAILLE * ampleur(t) * OEIL_W / (OEIL_W - w1));
            tour.transform(sommets[i]).add(lieu);
        }
    }

    /** Hypercube : poutres noires cerclées d'or, nœuds d'or, et une gemme noire à vingt faces en son cœur. */
    private void structure(float t) {
        if (!structureVisible(t)) {
            return;
        }
        placerStructure(t);
        float taille = ampleur(t);
        for (int i = 0; i < 16; i++) {
            for (int bit = 1; bit < 16; bit <<= 1) {
                if ((i & bit) == 0) {
                    poutre(sommets[i], sommets[i | bit], .085F * taille, borne((t - STRUCTURE - .1F * Integer.bitCount(i)) / .8F));
                }
            }
        }
        orienter(LUMIERE, 1.1F * t);
        for (Vector3f s : sommets) {
            cube(s, .15F * taille, OR, .35F, 1);
        }
        gemme(t, .8F * taille);
    }

    /** Poutre carrée qui pousse d'un sommet à l'autre : deux faces au plus tournées vers la caméra. */
    private void poutre(Vector3f a, Vector3f b, float demi, float pousse) {
        if (pousse <= 0) {
            return;
        }
        q.set(a).lerp(b, lisse(pousse));
        n.set(q).sub(a);
        u.set(n).cross(.31F, .17F, .93F).normalize();
        v.set(n).cross(u).normalize();
        p.set(a).lerp(q, .5F);
        vue.set(d.camera).sub(p);
        for (int i = 0; i < 2; i++) {
            Vector3f normale = i == 0 ? u : v;
            Vector3f travers = i == 0 ? v : u;
            float sens = Math.signum(vue.dot(normale));
            float jour = Math.max(0, sens * normale.dot(LUMIERE));
            int bord = melange(.25F + .6F * jour, OR_SOMBRE, OR);
            int coeur = melange(jour, NOIR, VIOLET_SOMBRE);
            // un filet d'or de chaque côté d'un cœur noir
            planche(a, q, normale, sens * demi, travers, -demi, -.55F * demi, bord);
            planche(a, q, normale, sens * demi, travers, -.55F * demi, .55F * demi, coeur);
            planche(a, q, normale, sens * demi, travers, .55F * demi, demi, bord);
        }
    }

    private void planche(Vector3f a, Vector3f b, Vector3f normale, float hauteur, Vector3f travers, float t0, float t1, int rgb) {
        int c = argb(rgb, 1);
        pointDecale(a, normale, hauteur, travers, t0, c);
        pointDecale(b, normale, hauteur, travers, t0, c);
        pointDecale(b, normale, hauteur, travers, t1, c);
        pointDecale(a, normale, hauteur, travers, t1, c);
    }

    private void pointDecale(Vector3f o, Vector3f a, float ka, Vector3f b, float kb, int c) {
        d.point(o.x + a.x * ka + b.x * kb, o.y + a.y * ka + b.y * kb, o.z + a.z * ka + b.z * kb, c);
    }

    private void placerGemme(float t, float rayon) {
        tour.rotationYXZ(.9F * t, -.6F * t, .3F);
        for (int i = 0; i < ICOSAEDRE.sommets.length; i++) {
            tour.transform(ICOSAEDRE.sommets[i], gemme[i]).mul(rayon).add(lieu);
        }
    }

    private void gemme(float t, float rayon) {
        placerGemme(t, rayon);
        for (int[] f : FACES_ICOSAEDRE) {
            n.set(gemme[f[0]]).add(gemme[f[1]]).add(gemme[f[2]]).div(3).sub(lieu).normalize();
            vue.set(d.camera).sub(lieu).normalize();
            if (n.dot(vue) <= 0) {
                continue;
            }
            float reflet = puis(n.dot(LUMIERE), 3);
            for (int i = 0; i < 4; i++) {
                d.point(gemme[f[Math.min(i, 2)]], argb(melange(reflet * (i == 0 ? 1 : .55F), NOIR, VIOLET), 1));
            }
        }
    }

    /** Parois de l'hypercube : verre violet sombre, à peine teinté. */
    private void verre(float t) {
        if (!structureVisible(t)) {
            return;
        }
        float force = lisse((t - STRUCTURE - .8F) / .8F);
        Dessin.translucide();
        d.debutCouleur();
        for (int i = 0; i < 16; i++) {
            for (int a = 1; a < 16; a <<= 1) {
                for (int b = a << 1; b < 16; b <<= 1) {
                    if ((i & a) == 0 && (i & b) == 0) {
                        int c = argb(a == 1 && b == 8 ? VIOLET : VIOLET_SOMBRE, .15F * force);
                        d.point(sommets[i], c);
                        d.point(sommets[i | a], argb(NOIR, .3F * force));
                        d.point(sommets[i | a | b], c);
                        d.point(sommets[i | b], argb(NOIR, .3F * force));
                    }
                }
            }
        }
        d.fin();
    }

    /** Dodécaèdre de lumière autour de l'hypercube, et arêtes d'or de la gemme. */
    private void enveloppe(float t, boolean fond) {
        if (!structureVisible(t)) {
            return;
        }
        float taille = ampleur(t);
        d.debut("halo");
        if (!fond) {
            placerGemme(t, .81F * taille);
            for (int[] e : ICOSAEDRE.aretes) {
                trait(gemme[e[0]], gemme[e[1]], .022F * taille, argb(OR, .9F));
            }
        }
        tour.rotationXYZ(.3F, -.35F * (t - STRUCTURE), .25F * t);
        float pousse = lisse((t - STRUCTURE - .5F) / 1.2F);
        for (int i = 0; i < DODECAEDRE.sommets.length; i++) {
            tour.transform(DODECAEDRE.sommets[i], gemme[i]).mul(4.6F * taille).add(lieu);
        }
        for (int[] e : DODECAEDRE.aretes) {
            q.set(gemme[e[0]]).lerp(gemme[e[1]], pousse);
            trait(gemme[e[0]], q, (fond ? .11F : .06F) * taille, teinte(fond, fond ? VIOLET_SOMBRE : VIOLET_CLAIR, fond ? .7F : .75F * pousse));
        }
        if (!fond) {
            for (int i = 0; i < 16; i++) {
                for (int bit = 1; bit < 16; bit <<= 1) {
                    if ((i & bit) == 0) {
                        trait(sommets[i], sommets[i | bit], .24F * taille, argb(OR, .3F * pousse));
                    }
                }
            }
        }
        d.fin();
    }

    private static int teinte(boolean fond, int rgb, float alpha) {
        return fond ? Dessin.ombre(rgb, alpha) : argb(rgb, alpha);
    }

    private void trait(Vector3f a, Vector3f b, float demi, int c) {
        segment[0].set(a);
        segment[1].set(b);
        d.ruban(segment, s -> demi, s -> c);
    }

    /** Lueurs du cœur de la structure et des cubes de lumière. */
    private void lumieres(float t) {
        Dessin.additif();
        d.debut("lueur");
        if (structureVisible(t)) {
            float taille = ampleur(t);
            d.lueur(lieu.x, lieu.y, lieu.z, 3.2F * taille, argb(VIOLET, .5F * lisse((t - STRUCTURE) / 1.2F)));
            for (Vector3f s : sommets) {
                d.lueur(s.x, s.y, s.z, .3F * taille, argb(OR, .4F * lisse((t - STRUCTURE - .6F) / .6F)));
            }
        }
        if (t > ONDE && t < CONTRACTION + .4F) {
            for (int i = 0; i < cubes.size(); i += CUBES_PAR_BLOC) {
                Morceau m = cubes.get(i);
                float age = t - m.debut;
                if (age > 0) {
                    float chute = suivre(m, t);
                    float force = lisse(age / .8F) * (1 - lisse((chute - .8F) / .2F)) * recul(lieu, 1.5F, 3);
                    d.lueur(lieu.x, lieu.y, lieu.z, .75F - .45F * chute, argb(VIOLET, .34F * force));
                }
            }
        }
        d.fin();
    }

    // ------------------------------------------------------------------ onde

    /** Muraille basse et sombre qui s'éloigne du joueur, crêtée de violet. */
    private void onde(float t, boolean fond) {
        float k = (t - ONDE) / DUREE_ONDE;
        if (k <= 0 || k >= 1) {
            return;
        }
        float r = .3F + RAYON_ONDE * (1 - puis(1 - k, 1.6F));
        float haut = 1.9F * lisse(k * 8) * (1 - .6F * k);
        float force = lisse(k * 12) * (1 - lisse((k - .45F) / .55F));
        d.debut("halo");
        for (int i = 0; i < COTES_ONDE; i++) {
            float a = Mth.TWO_PI * i / COTES_ONDE;
            float b = Mth.TWO_PI * (i + 1) / COTES_ONDE;
            if (fond) {
                rouleau(a, b, .7F * r, 0, 0, r, .5F * haut, .85F * force);
                rouleau(a, b, r, .5F * haut, .85F * force, 1.05F * r, haut, 0);
                rouleau(a, b, 1.05F * r, .02F, .7F * force, r, .5F * haut, .85F * force);
            } else {
                crete(a, b, r, .1F * haut, .85F * haut, argb(VIOLET, .75F * force));
                crete(a, b, .97F * r, -.06F, .1F, argb(OR, .5F * force));
            }
        }
        d.fin();
    }

    /** Bande de l'onde entre deux cercles, chacun avec son rayon, sa hauteur et sa noirceur. */
    private void rouleau(float a, float b, float r0, float z0, float f0, float r1, float z1, float f1) {
        pointOnde(a, r0, z0, f0);
        pointOnde(b, r0, z0, f0);
        pointOnde(b, r1, z1, f1);
        pointOnde(a, r1, z1, f1);
    }

    private void pointOnde(float a, float r, float z, float force) {
        p.set(r * cos(a), r * sin(a), z * houle(a));
        d.point(p.x, p.y, p.z, .5F, .5F, Dessin.ombre(NOIR, force * recul(p, 1.2F, 3)));
    }

    /** Hauteur irrégulière de l'onde autour du joueur. */
    private static float houle(float a) {
        return 1 + .22F * sin(5 * a) + .16F * sin(11 * a + 1);
    }

    private void crete(float a, float b, float r, float z0, float z1, int c) {
        for (int k = 0; k < 4; k++) {
            float angle = k == 0 || k == 3 ? a : b;
            float z = k < 2 ? z0 : z1;
            p.set(r * cos(angle), r * sin(angle), z * houle(angle));
            d.point(p.x, p.y, p.z, k < 2 ? 0 : 1, .5F, argb(c, (c >>> 24) / 255F * recul(p, 1.2F, 3)));
        }
    }

    // ------------------------------------------------------------------ mains

    /** Aura des mains : discrète pendant la scène, pleine dès que le joueur a tout absorbé. */
    private static float aura(float t) {
        return doux(t, MAINS, 0, MAINS + 1, .85F, SPHERE, .85F, SPHERE + .5F, .6F, ONDE, .6F, CONTRACTION, .7F, CHOC + .3F, 1, DUREE - 1.1F, .9F,
            DUREE - .05F, 0);
    }

    /** Volutes d'encre et de violet qui s'enroulent autour de chaque main. */
    private void aurasDesMains(float t, boolean fond) {
        float force = aura(t);
        if (force <= 0) {
            return;
        }
        d.debut("lueur");
        for (Vector3f m : mains) {
            d.lueur(m.x, m.y, m.z, fond ? .55F : .62F, fond ? Dessin.ombre(ENCRE, .95F * force) : argb(VIOLET, .5F * force));
        }
        d.fin();
        d.debut("halo");
        for (int cote = 0; cote < 2; cote++) {
            for (int i = 0; i < NB_VOLUTES; i++) {
                volute(mains[cote], cote == 0 ? 1 : -1, i, t);
                boolean noire = i % 2 == 0;
                d.ruban(volute, s -> (noire ? .085F : .055F) * (1 - .8F * s) * lisse(s * 5 + .2F) * (fond ? 1.35F : .75F),
                    s -> fond ? Dessin.ombre(noire ? NOIR : VIOLET_SOMBRE, .95F * force * (1 - s))
                        : argb(noire ? VIOLET : VIOLET_CLAIR, (noire ? .3F : .8F) * force * (1 - s) * lisse(s * 4)));
            }
        }
        d.fin();
    }

    private void volute(Vector3f main, int sens, int i, float t) {
        float cycle = Mth.TWO_PI * i / NB_VOLUTES + sens * 1.5F * t;
        float haut = .46F + .12F * sin(1.3F * t + 2.1F * i);
        for (int k = 0; k < PAS_VOLUTE; k++) {
            float s = (float) k / (PAS_VOLUTE - 1);
            float a = cycle + sens * 2.4F * s;
            float r = .17F + .1F * sin(Math.PI * s);
            volute[k].set(main.x + r * cos(a), main.y + r * sin(a), main.z - .12F + haut * s + .02F * sin(5 * t + 6 * s + i));
        }
    }

    /** Petits cubes qui se détachent des mains et s'effacent : la marque du royaume. */
    private void miettes(float t) {
        float force = aura(t);
        if (force <= 0) {
            return;
        }
        // moins de miettes quand la caméra est loin des mains
        float nombre = doux(t, ONDE - .5F, 1, ONDE, .3F, CHOC, .3F, CHOC + .4F, 1);
        Dessin.translucide();
        RenderSystem.depthMask(true);
        d.debutCouleur();
        for (int cote = 0; cote < 2; cote++) {
            for (int i = 0; i < NB_MIETTES * nombre; i++) {
                Grain g = miettes[cote][i];
                float age = fract((t - MAINS) / g.duree + g.debut);
                corps.point(d, cote == 0 ? Membre.BRAS_DROIT : Membre.BRAS_GAUCHE, (cote == 0 ? -1 : 1) + g.place.x, g.place.y, g.place.z, p);
                float part = Math.max(0, age - .22F);
                p.fma(1.3F * part, g.elan);
                orienter(LUMIERE, 5 * part * (i % 2 == 0 ? 1 : -1));
                cube(p, g.taille * force * lisse(age / .15F) * (1 - lisse((age - .35F) / .65F)), g.rgb, g.rgb == NOIR ? .12F : .85F, 1);
            }
        }
        d.fin();
        RenderSystem.depthMask(false);
        Dessin.additif();
    }

    private static float presenceSphere(float t) {
        return doux(t, SPHERE, 0, SPHERE + .7F, 1, ONDE - .3F, 1.12F, ONDE - .02F, 0);
    }

    /** Sphère noire au-dessus de la paume : un trou net, liseré de violet puis d'un mince anneau d'or. */
    private void sphere(float t) {
        float force = presenceSphere(t);
        if (force <= .01F) {
            return;
        }
        float r = RAYON_SPHERE * force * (1 + .03F * sin(7 * t));
        Dessin.additif();
        d.debut("lueur");
        d.lueur(sphere.x, sphere.y, sphere.z, 3.2F * r, argb(VIOLET, .8F * borne(force)));
        d.fin();
        Dessin.translucide();
        d.debutCouleur();
        u.set(d.ecranX);
        v.set(d.ecranY);
        anneau(sphere, 0, argb(NOIR, 1), .72F * r, argb(NOIR, 1), COTES_SPHERE);
        anneau(sphere, .72F * r, argb(NOIR, 1), .97F * r, argb(0x6A1FC4, 1), COTES_SPHERE);
        anneau(sphere, .97F * r, argb(0x6A1FC4, 1), 1.03F * r, argb(OR_CLAIR, .95F), COTES_SPHERE);
        anneau(sphere, 1.03F * r, argb(OR_CLAIR, .95F), 1.12F * r, argb(OR, 0), COTES_SPHERE);
        d.fin();
        Dessin.additif();
    }

    /** Couronne dans le plan {@link #u}, {@link #v}, d'une couleur à l'autre. */
    private void anneau(Vector3f c, float r0, int c0, float r1, int c1, int cotes) {
        for (int i = 0; i < cotes; i++) {
            float a = Mth.TWO_PI * i / cotes;
            float b = Mth.TWO_PI * (i + 1) / cotes;
            pointDecale(c, u, r0 * cos(a), v, r0 * sin(a), c0);
            pointDecale(c, u, r0 * cos(b), v, r0 * sin(b), c0);
            pointDecale(c, u, r1 * cos(b), v, r1 * sin(b), c1);
            pointDecale(c, u, r1 * cos(a), v, r1 * sin(a), c1);
        }
    }

    /** Triangle, carré et hexagone gravitent autour de la sphère ; de petits polyèdres tournent autour des deux mains. */
    private void symboles(float t, boolean fond) {
        float force = doux(t, SPHERE + .2F, 0, SPHERE + 1, 1, ONDE - .35F, 1, ONDE, 0);
        if (force <= 0) {
            return;
        }
        d.debut("halo");
        for (int i = 0; i < 3; i++) {
            tour.rotationZYX(.9F * t + 2 * i, .5F + .7F * i, 1.1F + .35F * sin(.8F * t + i));
            tour.transform(u.set(1, 0, 0));
            tour.transform(v.set(0, 1, 0));
            polygone(sphere, i == 0 ? 3 : i == 1 ? 4 : 6, (.36F + .07F * i) * force, (i % 2 == 0 ? 1 : -1) * 1.2F * t);
            int c = teinte(fond, fond ? NOIR : i == 1 ? VIOLET_CLAIR : OR, (fond ? .5F : .95F) * force);
            d.ruban(polygone, s -> fond ? .022F : .015F, s -> c);
        }
        for (int cote = 0; cote < 2; cote++) {
            Vector3f centre = cote == 0 ? sphere : mains[1];
            for (int i = 0; i < SYMBOLES.length; i++) {
                float a = Mth.TWO_PI * i / SYMBOLES.length + (cote == 0 ? 1.1F : -1.1F) * t;
                float r = cote == 0 ? .68F : .42F;
                lieu.set(centre).add(r * cos(a), .55F * r * sin(a), .16F * sin(a + 1.3F * i));
                tour.rotationXYZ(1.3F * t + i, .9F * t, i);
                int c = teinte(fond, fond ? NOIR : i == 1 ? VIOLET_CLAIR : OR, (fond ? .5F : 1) * force);
                polyedre(SYMBOLES[i], .085F * force, c, fond ? .016F : .011F);
            }
        }
        d.fin();
    }

    /** Remplit {@link #polygone} ; les points en trop restent sur le dernier sommet. */
    private void polygone(Vector3f c, int cotes, float r, float angle) {
        for (int i = 0; i < polygone.length; i++) {
            float a = angle + Mth.TWO_PI * Math.min(i, cotes + 1) / cotes;
            polygone[i].set(c).fma(r * cos(a), u).fma(r * sin(a), v);
        }
    }

    private void polyedre(Solide s, float rayon, int c, float demi) {
        for (int[] e : s.aretes) {
            tour.transform(s.sommets[e[0]], p).mul(rayon).add(lieu);
            tour.transform(s.sommets[e[1]], q).mul(rayon).add(lieu);
            trait(p, q, demi, c);
        }
    }

    // ------------------------------------------------------------------ explosion

    /** Cubes noirs, violets et or projetés hors du corps. */
    private void eclats(float t) {
        float age = t - CHOC;
        if (age < 0 || age > 1.6F) {
            return;
        }
        for (Grain g : eclats) {
            float k = borne((age - g.debut) / g.duree);
            if (k <= 0 || k >= 1) {
                continue;
            }
            p.set(poitrine).fma(.25F, g.place).fma(1 - puis(1 - k, 2.2F), g.elan).z -= .8F * k * k;
            orienter(g.place, 5 * age);
            cube(p, g.taille * (1 - k * k) * recul(p, 1.2F, 2.4F), g.rgb, g.rgb == ENCRE ? .15F : .9F, 1);
        }
    }

    /** Bouffée noire et violette qui envahit brièvement l'écran, percée de rayons. */
    private void explosion(float t) {
        float age = t - CHOC;
        if (age < 0 || age > 1.1F) {
            return;
        }
        float ouvre = 1 - puis(1 - borne(age / .3F), 2.5F);
        float nuit = lisse(age / .06F) * (1 - lisse((age - .24F) / .55F));
        u.set(d.ecranX);
        v.set(d.ecranY);
        // sans test de profondeur : la bouffée couvre aussi le sol, sinon une coupure nette la traverserait
        RenderSystem.disableDepthTest();
        Dessin.translucide();
        d.debutCouleur();
        float proche = premierePersonne ? .3F : 1;
        anneau(poitrine, 0, argb(NOIR, .95F * nuit * proche), 1.6F * ouvre, argb(NOIR, .9F * nuit * proche), COTES_SPHERE);
        anneau(poitrine, 1.6F * ouvre, argb(NOIR, .9F * nuit * proche), 3.8F * ouvre, argb(VIOLET_SOMBRE, .92F * nuit * proche), COTES_SPHERE);
        anneau(poitrine, 3.8F * ouvre, argb(VIOLET_SOMBRE, .92F * nuit * proche), 9 * ouvre, argb(VIOLET, 0), COTES_SPHERE);
        d.fin();
        Dessin.additif();
        d.debut("halo");
        for (Grain g : rayons) {
            float k = borne((age - g.debut) / g.duree);
            if (k > 0 && k < 1 && !premierePersonne) {
                float bout = g.taille * (1 - puis(1 - k, 2.5F));
                p.set(poitrine).fma(.55F * bout, g.place);
                q.set(poitrine).fma(bout, g.place);
                trait(p, q, .07F * (1 - k), argb(g.rgb, .9F * (1 - k)));
            }
        }
        d.fin();
        RenderSystem.enableDepthTest();
    }
}
