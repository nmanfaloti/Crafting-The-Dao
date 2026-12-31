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
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.ctd.ctdmod.client.vfx.Corps.Membre;
import net.ctd.ctdmod.tribulation.Transition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

/**
 * Transition vers le royaume 14, le dernier : Heavenly Dao. Le ciel devient d'or et le sol un immense diagramme ; le
 * ciel se fend, et un œil le remplit. Le joueur s'élève parmi les terres arrachées au sol ; la lune couvre le soleil, et l'œil se rouvre sur lui
 * dans la nuit de l'éclipse. Il tend la main au ciel, fait naître un monde dans une sphère et le referme en lumière. Un lotus d'or s'ouvre enfin
 * sous lui, l'œil et le symbole du Dao ne font plus qu'un, et il reste immobile dans une aura souveraine.
 */
final class PerceeDaoCeleste extends Percee {

    private static final int OR = 0xFFB23C;
    private static final int OR_CLAIR = 0xFFDC8A;
    private static final int OR_PROFOND = 0xB8701A;
    private static final int BRONZE = 0x5A3408;
    private static final int BLANC = 0xFFFFFF;
    private static final int BLANC_OR = 0xFFF6DE;
    private static final int HORIZON = 0xFFD284;
    private static final int ZENITH = 0xB06C16;
    private static final int HORIZON_NUIT = 0x54290C;
    private static final int ZENITH_NUIT = 0x060410;
    private static final int LUNE_PALE = 0xF4EFE2;

    private static final float DUREE = Transition.duree(14);
    private static final float FIN = DUREE - AURA;
    private static final float CIEL = .1F;
    private static final float RUNES = .5F;
    private static final float DIAGRAMME = 1.9F;
    private static final float OEIL = 3.5F;
    private static final float ENSEMBLE = 3.8F;
    private static final float ANNEAUX = 4.7F;
    private static final float PILIERS = 5.4F;
    private static final float LEVITATION = 6.8F;
    private static final float SYMBOLE = 7.2F;
    private static final float FRAGMENTS = 7.5F;
    private static final float SOLEIL = 8.7F;
    private static final float LUNE = 9.6F;
    private static final float ETOILES = 10.5F;
    private static final float ONDE = 11.5F;
    private static final float REGARD = 12.2F;
    private static final float RAYON = 12.7F;
    private static final float MAIN = 12.9F;
    private static final float GLYPHES = 13.4F;
    private static final float MONDE = 14.7F;
    private static final float POING = 17.5F;
    private static final float ECLAT = 17.95F;
    private static final float LOTUS = 18.2F;
    private static final float COLONNE = 19.1F;
    private static final float FUSION = 19.4F;
    private static final float EXPLOSION = 20.7F;

    private static final float SOL = .02F;
    private static final float ALTITUDE = 5;
    private static final float RAYON_CIEL = 90;
    private static final float HAUT_CIEL = 60;

    /** Il remplit le ciel, au-dessus et loin derrière le joueur. */
    private static final Vector3f PLACE_OEIL = new Vector3f(0, 56, 44);
    private static final float DEMI_OEIL = 40;
    /** Instant où ses paupières s'écartent d'un coup. */
    private static final float EVEIL = OEIL + .55F;
    /** Instant où son rayon frappe le joueur. */
    private static final float FRAPPE = RAYON + .45F;

    /** Anneaux qui ceignent l'œil : demi-largeur, profondeur, pente, vitesse. */
    private static final float[][] ANNEAUX_OEIL = {{54, 24, -15, .16F}, {66, 20, 17, -.12F}};
    /** Ondes de choc : instant, portée en blocs, force. */
    private static final float[][] ONDES = {{EVEIL + .1F, 60, .8F}, {ONDE, 75, 1}, {FRAPPE, 40, .8F}, {ECLAT, 60, 1}, {EXPLOSION, 80, 1}};
    private static final String[] GRAVURES = {"runes_mille", "runes_branches"};
    /** Cercles du ciel : texture, rayon, vitesse, retard. */
    private static final Object[][] CERCLES_CIEL = {{"dao_rayons", 46F, .04F, .5F}, {"runes_mille", 38F, -.07F, 0F}, {"dao_trigrammes", 27F, .1F, .2F},
        {"runes_etoile", 18F, -.14F, .4F}};
    /** Pieds des piliers de lumière et retard de chacun. */
    private static final float[][] PIEDS_PILIERS = {{-11, 9, 0}, {12, 8, .16F}, {-21, 17, .3F}, {22, 16, .42F}, {-31, 30, .52F}, {33, 31, .6F}, {-44, 24, .7F},
        {45, 23, .78F}};

    private static final float ECHELLE_MONDE = 4.6F;
    private static final int PORTEE_RELIEF = 16;
    private static final int CASES = 22;
    private static final float PAS_MONDE = 1.8F / CASES;
    /** Hauteur des plaines par rapport au centre de la sphère. */
    private static final float ASSISE = -.2F;
    private static final float NIVEAU_EAU = -.045F;

    /** Couronnes du lotus, de la plus large à la plus serrée : nombre, longueur, demi-largeur, pentes ouvertes de la base et de la pointe, retard. */
    private static final float[][] COURONNES = {{12, 7.6F, 1.7F, 2, 26, 0}, {10, 5.8F, 1.45F, 10, 40, .3F}, {8, 4.1F, 1.15F, 20, 56, .6F}, {7, 2.6F, .8F, 32, 72, .9F}};
    /** Largeur et clarté des colonnes d'un pétale. */
    private static final float[][] COLONNES_PETALE = {{-1, 1.25F}, {-.62F, .8F}, {0, 1.05F}, {.62F, .8F}, {1, 1.25F}};
    private static final int LIGNES_PETALE = 10;
    private static final int LIGNES_PETALE_COURT = 7;
    /** Pétales couchés qui prolongent le lotus : rayon, nombre. */
    private static final float[][] PARTERRE = {{8.6F, 20}, {11.4F, 26}, {15, 32}};

    /** Demi-largeur des lignes secondaires du diagramme, qui s'effacent après la première phase. */
    private static final float DEMI_FIN = .055F;
    private static final int SECTEURS_CIEL = 24;
    private static final int COURONNES_CIEL = 7;
    private static final float[] RAYONS_NUEES = {0, 16, 34, 58, 88};
    private static final int COTES_ANNEAU = 64;
    private static final int COTES_SYMBOLE = 44;
    private static final int NB_POUSSIERES = 620;
    /** Celles qui demeurent après la première phase. */
    private static final int NB_RESTE = 100;
    private static final int NB_FRAGMENTS = 30;
    /** Les premiers sont des mottes proches du joueur, les autres des îles entières. */
    private static final int NB_MOTTES = 9;
    private static final int NB_BOUFFEES = 22;
    private static final int NB_ETOILES = 130;
    private static final int NB_ECLATS = 140;
    private static final int NB_PETALES = 100;
    private static final int NB_RAYONS = 26;
    private static final int NB_GLYPHES = 8;
    private static final int NB_FLAMMES = 14;
    private static final int NB_GLOIRE = 28;
    /** Ciel, terre, univers, flots, soleil, lune, astres : leur place dans l'anneau gravé « runes_mille ». */
    private static final int[] SIGNES = {0, 8, 1, 9, 4, 6, 5, 12};
    /** La Grande Ourse, en degrés sur le ciel : écart, hauteur. */
    private static final float[][] OURSE = {{-27, 33}, {-19, 37}, {-12, 35}, {-5, 32}, {-3, 25}, {8, 24}, {9, 33}};

    private static final Map<Integer, Son> SONS = Map.ofEntries(
        Map.entry(6, new Son(SoundEvents.BEACON_ACTIVATE, .8F, .6F)),
        Map.entry(Math.round(DIAGRAMME * 20), new Son(SoundEvents.AMETHYST_BLOCK_RESONATE, 1, .5F)),
        Map.entry(Math.round(EVEIL * 20), new Son(SoundEvents.BELL_RESONATE, 1, .5F)),
        Map.entry(Math.round(FRAPPE * 20), new Son(SoundEvents.TRIDENT_THUNDER.value(), .4F, .5F)),
        Map.entry(Math.round(SYMBOLE * 20), new Son(SoundEvents.CONDUIT_ACTIVATE, .9F, .7F)),
        Map.entry(Math.round(ONDE * 20), new Son(SoundEvents.TRIDENT_THUNDER.value(), .35F, .7F)),
        Map.entry(Math.round(MONDE * 20), new Son(SoundEvents.END_PORTAL_SPAWN, .3F, 1.3F)),
        Map.entry(Math.round(ECLAT * 20), new Son(SoundEvents.GENERIC_EXPLODE.value(), .5F, 1.2F)),
        Map.entry(Math.round(LOTUS * 20) + 14, new Son(SoundEvents.AMETHYST_BLOCK_CHIME, 1, .6F)),
        Map.entry(Math.round(EXPLOSION * 20), new Son(SoundEvents.TOTEM_USE, .6F, .6F)),
        Map.entry(Math.round(FIN * 20), new Son(SoundEvents.BEACON_POWER_SELECT, .6F, .8F)));

    /** Place ou élan, retard, durée et taille d'un petit élément. */
    private record Grain(Vector3f place, float debut, float duree, float taille) {
    }

    /** Ligne du diagramme au sol : points x, y à la suite. */
    private record Trace(float[] xy, float demi) {
    }

    /** Face carrée d'un bloc de fragment : axe de sa normale, sens, et place du bloc. */
    private record Face(int axe, int sens, float x, float y, float z, int couche) {
    }

    private record Fragment(List<Face> faces, float angle, float rayon, float hauteur, float taille, float debut) {
    }

    /** Pavé d'une construction miniature : centre de la base, demi-côtés, hauteur. */
    private record Pave(float x, float y, float z, float demiX, float demiY, float haut, int rgb, float debut) {
    }

    private final Grain[] poussieres = new Grain[NB_POUSSIERES];
    private final Grain[] bouffees = new Grain[NB_BOUFFEES];
    private final Grain[] etoiles = new Grain[NB_ETOILES];
    private final Grain[] eclats = new Grain[NB_ECLATS];
    private final Grain[] petales = new Grain[NB_PETALES];
    private final List<Trace> diagramme = new ArrayList<>();
    private final List<Fragment> fragments = new ArrayList<>();
    private final float[] alea = new float[64];

    private final float[][] hauts = new float[CASES][CASES];
    private final float[][] fonds = new float[CASES][CASES];
    private final int[][] teintesMonde = new int[CASES][CASES];
    private final List<Pave> paves = new ArrayList<>();

    /** Relief réel autour du joueur, en blocs au-dessus de ses pieds ; plat tant qu'il n'est pas relevé. */
    private final int[][] relief = new int[2 * PORTEE_RELIEF + 1][2 * PORTEE_RELIEF + 1];
    private int teinteSol = 0x72B23C;

    private final Vector3f[] cercle = vecteurs(COTES_ANNEAU + 1);
    private final Vector3f[] ligne = vecteurs(12);
    private final Vector3f[] trait = vecteurs(2);
    private final Vector3f[] pilier = vecteurs(4);
    private final Vector3f[][] petale = new Vector3f[LIGNES_PETALE + 1][];
    private final int[][] teintesPetale = new int[LIGNES_PETALE + 1][COLONNES_PETALE.length];
    private final Vector3f regard = new Vector3f();
    private final Vector3f p = new Vector3f();
    private final Vector3f q = new Vector3f();
    private final Vector3f u = new Vector3f();
    private final Vector3f v = new Vector3f();
    private final Vector3f n = new Vector3f();
    private final Vector3f vue = new Vector3f();
    private final Vector3f radial = new Vector3f();
    private final Vector3f lateral = new Vector3f();
    private final Vector3f lumiere = new Vector3f(-.42F, -.5F, .76F).normalize();
    private final Vector3f centreMonde = new Vector3f();
    private final Vector3f centreSymbole = new Vector3f();
    private final Vector3f paume = new Vector3f();
    private final Vector3f tete = new Vector3f();
    /** Repère d'un volume tracé par {@link #face} : origine, axes, taille, et caméra vue de ce repère. */
    private final Vector3f origine = new Vector3f();
    private final Vector3f[] axes = vecteurs(3);
    private final float[] oeilLocal = new float[3];
    private float taille;

    PerceeDaoCeleste(Player joueur, long graine) {
        super(joueur, graine);
        for (int i = 0; i < alea.length; i++) {
            alea[i] = hasard.nextFloat();
        }
        for (int i = 0; i < NB_POUSSIERES; i++) {
            float loin = puis(hasard.nextFloat(), .7F);
            poussieres[i] = new Grain(autour(2.2F + 20 * loin, 2.6F + 22 * loin, entre(.1F, 3 + 10 * loin)), entre(0, 1), entre(3, 6), entre(.05F, .1F) * (1 + 1.6F * loin));
        }
        for (int i = 0; i < NB_BOUFFEES; i++) {
            float a = Mth.TWO_PI * (i + entre(-.3F, .3F)) / NB_BOUFFEES;
            bouffees[i] = new Grain(new Vector3f(1.12F * cos(a), .62F * sin(a), entre(-.1F, .1F)), entre(0, 7), entre(.6F, 1.2F), entre(3.8F, 6.6F));
        }
        for (int i = 0; i < NB_ETOILES; i++) {
            etoiles[i] = new Grain(surCiel(entre(-75, 75), entre(4, 80)), entre(0, 7), entre(1.4F, 3), entre(.35F, 1));
        }
        for (int i = 0; i < NB_ECLATS; i++) {
            float z = entre(-1, 1);
            float r = Mth.sqrt(1 - z * z);
            float a = entre(0, Mth.TWO_PI);
            eclats[i] = new Grain(new Vector3f(r * cos(a), r * sin(a), z).mul(entre(2, 9)), entre(0, .06F), entre(.8F, 1.7F), entre(.06F, .16F));
        }
        for (int i = 0; i < NB_PETALES; i++) {
            petales[i] = new Grain(autour(1.6F, 9, 0), entre(0, 1), entre(2.2F, 3.8F), entre(.09F, .2F));
        }
        for (int i = 0; i <= LIGNES_PETALE; i++) {
            petale[i] = vecteurs(COLONNES_PETALE.length);
        }
        for (int i = 0; i < NB_FRAGMENTS; i++) {
            fragments.add(fragment(i));
        }
        tracerDiagramme();
        modelerMonde();
    }

    private Vector3f autour(float r0, float r1, float z) {
        float a = entre(0, Mth.TWO_PI);
        float r = entre(r0, r1);
        return new Vector3f(r * cos(a), r * sin(a), z);
    }

    /** Direction du ciel derrière le joueur : écart vers la droite de l'écran et hauteur, en degrés. */
    private static Vector3f surCiel(float ecart, float hauteur) {
        float a = ecart * Mth.DEG_TO_RAD;
        float h = hauteur * Mth.DEG_TO_RAD;
        return new Vector3f(cos(h) * sin(a), cos(h) * cos(a), sin(h));
    }

    private static Vector3f[] vecteurs(int nombre) {
        Vector3f[] sortie = new Vector3f[nombre];
        for (int i = 0; i < nombre; i++) {
            sortie[i] = new Vector3f();
        }
        return sortie;
    }

    // ------------------------------------------------------------------ préparation

    /** Grands cercles, étoile à huit branches, fleur centrale, rayons vers l'horizon et cercles aux sommets. */
    private void tracerDiagramme() {
        rond(0, 0, 2.5F, 40, .07F);
        rond(0, 0, 6.2F, 60, .1F);
        rond(0, 0, 10, 72, .08F);
        rond(0, 0, 15, 88, .15F);
        for (int k = 0; k < 8; k++) {
            float a = Mth.TWO_PI * k / 8;
            float b = Mth.TWO_PI * (k + 3) / 8;
            segment(15 * cos(a), 15 * sin(a), 15 * cos(b), 15 * sin(b), 12, .08F);
            segment(15 * cos(a), 15 * sin(a), 34 * cos(a), 34 * sin(a), 7, .16F);
            rond(12.5F * cos(a + Mth.PI / 8), 12.5F * sin(a + Mth.PI / 8), 1.25F, 18, DEMI_FIN);
            for (int cote = -1; cote <= 1; cote += 2) {
                float[] xy = new float[26];
                for (int i = 0; i < 13; i++) {
                    float s = i / 12F;
                    float angle = a + Mth.PI / 8 + cote * .39F * sin(Math.PI * s);
                    float r = Mth.lerp(s, 2.5F, 6.2F);
                    xy[2 * i] = r * cos(angle);
                    xy[2 * i + 1] = r * sin(angle);
                }
                diagramme.add(new Trace(xy, .06F));
            }
        }
    }

    private void rond(float x, float y, float r, int cotes, float demi) {
        float[] xy = new float[2 * cotes + 2];
        for (int i = 0; i <= cotes; i++) {
            xy[2 * i] = x + r * cos(Mth.TWO_PI * i / cotes);
            xy[2 * i + 1] = y + r * sin(Mth.TWO_PI * i / cotes);
        }
        diagramme.add(new Trace(xy, demi));
    }

    private void segment(float x0, float y0, float x1, float y1, int pas, float demi) {
        float[] xy = new float[2 * pas + 2];
        for (int i = 0; i <= pas; i++) {
            xy[2 * i] = Mth.lerp((float) i / pas, x0, x1);
            xy[2 * i + 1] = Mth.lerp((float) i / pas, y0, y1);
        }
        diagramme.add(new Trace(xy, demi));
    }

    /** Terre arrachée au sol : une petite motte, ou une île au plateau large ; la terre dessous, puis une pointe de roche. */
    private Fragment fragment(int numero) {
        boolean ile = numero >= NB_MOTTES;
        int cote = ile ? 11 : 5;
        int milieu = cote / 2;
        int haut = ile ? 8 : 3;
        boolean[][][] plein = new boolean[cote][cote][haut + 2];
        for (int x = 1; x < cote - 1; x++) {
            for (int y = 1; y < cote - 1; y++) {
                float r = (float) Math.hypot(x - milieu, y - milieu) + entre(-.5F, .5F);
                int profond = Math.round((haut - .4F) * (1 - puis(borne(r / (milieu - .3F)), .75F)));
                for (int z = haut; z > 0 && z >= haut - profond && r < milieu - .3F; z--) {
                    plein[x][y][z] = true;
                }
            }
        }
        plein[milieu][milieu][haut] = true;
        List<Face> faces = new ArrayList<>();
        int[] c = new int[3];
        for (int i = 0; i < cote * cote * (haut + 1); i++) {
            c[0] = i % cote;
            c[1] = i / cote % cote;
            c[2] = i / (cote * cote);
            if (!plein[c[0]][c[1]][c[2]]) {
                continue;
            }
            float x = c[0] - milieu;
            float y = c[1] - milieu;
            float z = c[2] - haut;
            int couche = haut - c[2] < (ile ? 3 : 2) ? Math.min(1, haut - c[2]) : 2;
            for (int axe = 0; axe < 3; axe++) {
                for (int sens = -1; sens <= 1; sens += 2) {
                    c[axe] += sens;
                    if (!plein[c[0]][c[1]][c[2]]) {
                        faces.add(new Face(axe, sens, x, y, z, couche));
                    }
                    c[axe] -= sens;
                }
            }
        }
        if (ile) {
            int iles = NB_FRAGMENTS - NB_MOTTES;
            float a = Mth.TWO_PI * (numero + entre(-.3F, .3F)) / iles;
            float loin = entre(15, 38);
            // celles qui passeraient devant l'œil restent basses
            float monte = sin(a) > 0 && Math.abs(cos(a)) < .62F ? entre(.5F, 2) : entre(5, 22);
            return new Fragment(faces, a, loin, monte, entre(.4F, .8F) * loin / 20, entre(0, 1.1F));
        }
        float angle = Mth.TWO_PI * (numero + .5F + entre(-.25F, .25F)) / NB_MOTTES;
        return new Fragment(faces, angle, entre(4, 7.5F), entre(.5F, 5), entre(.28F, .46F), .09F * numero + entre(0, .3F));
    }

    private static float cloche(float x, float y, float cx, float cy, float largeur) {
        float dx = x - cx;
        float dy = y - cy;
        return (float) Math.exp(-(dx * dx + dy * dy) / (largeur * largeur));
    }

    private static float distanceSegment(float x, float y, float ax, float ay, float bx, float by) {
        float k = borne(((x - ax) * (bx - ax) + (y - ay) * (by - ay)) / ((bx - ax) * (bx - ax) + (by - ay) * (by - ay)));
        return (float) Math.hypot(x - ax - k * (bx - ax), y - ay - k * (by - ay));
    }

    /** Monde miniature, dans une sphère de rayon 1 : une chaîne enneigée, un lac et sa rivière, des bois, une pagode et un village. */
    private void modelerMonde() {
        for (int i = 0; i < CASES; i++) {
            for (int j = 0; j < CASES; j++) {
                float x = coord(i + .5F);
                float y = coord(j + .5F);
                float r = (float) Math.hypot(x, y);
                float grain = hasard.nextFloat();
                float cretes = .88F + .16F * sin(15 * x + 5 * y) * sin(12 * y - 7 * x) + .08F * grain;
                float mont = cretes * Math.max(.86F * cloche(x, y, -.32F, .26F, .25F), Math.max(.62F * cloche(x, y, .08F, .52F, .2F), .46F * cloche(x, y, -.6F, -.06F, .17F)));
                float eau = Math.min(distanceSegment(x, y, .34F, -.16F, .4F, -.22F) - .2F,
                    Math.min(distanceSegment(x, y, .08F, .28F, .34F, -.16F), distanceSegment(x, y, .4F, -.22F, .52F, -.8F)) - .045F);
                float h = .015F + .03F * sin(6 * x + 2) * cos(5 * y) + mont;
                boolean mouille = eau < 0 && mont < .1F;
                h = mouille ? NIVEAU_EAU : Math.round(h / (.6F * PAS_MONDE)) * .6F * PAS_MONDE;
                hauts[i][j] = r > .9F ? Float.NaN : Math.min(h, .93F * Mth.sqrt(1 - r * r) - ASSISE);
                fonds[i][j] = -.62F * Mth.sqrt(Math.max(0, .81F - r * r)) * (.84F + .16F * grain) - .08F;
                teintesMonde[i][j] = teinteTerrain(h, mouille, !mouille && eau < .045F && mont < .1F, grain);
            }
        }
        temple(-.08F, -.34F);
        maison(-.38F, -.5F, .5F);
        maison(-.5F, -.32F, .62F);
        maison(-.24F, -.62F, .74F);
        maison(.64F, .16F, .86F);
        // un pont sur la rivière, et un petit sanctuaire dans la montagne
        poser(.2F, .08F, .02F, .13F, .035F, .03F, 0xC23A22, 1.2F);
        poser(.3F, .56F, 0, .06F, .06F, .08F, 0xF4E4C4, 1.3F);
        poser(.3F, .56F, .08F, .1F, .1F, .035F, 0xE0A030, 1.35F);
        for (int k = 0; k < 90 && paves.size() < 62; k++) {
            bosquet(entre(-.8F, .8F), entre(-.8F, .8F));
        }
        for (int k = 0; k < 4; k++) {
            float a = 1.6F * k + .5F;
            paves.add(new Pave(.5F * cos(a), .5F * sin(a), .5F + .05F * (k % 2), .13F, .07F, .035F, 0xFFFFFF, 1));
            paves.add(new Pave(.5F * cos(a) + .05F, .5F * sin(a) + .02F, .535F + .05F * (k % 2), .07F, .05F, .03F, 0xFFFFFF, 1.05F));
        }
    }

    private static float coord(float i) {
        return i * PAS_MONDE - .9F;
    }

    private static int teinteTerrain(float h, boolean eau, boolean rive, float grain) {
        if (eau) {
            return melange(grain, 0x2F86C8, 0x3F9AD8);
        }
        if (rive) {
            return melange(grain, 0xE4CE8E, 0xD8BE7A);
        }
        if (h > .36F + .07F * grain) {
            return melange(grain, 0xFFFFFF, 0xE6EDF4);
        }
        if (h > .17F + .06F * grain) {
            return melange(grain, 0x8E8A86, 0x726C68);
        }
        return melange(grain, 0x5FA83A, 0x4A8E30);
    }

    private float solMonde(float x, float y) {
        float h = hauts[Mth.clamp((int) ((x + .9F) / PAS_MONDE), 0, CASES - 1)][Mth.clamp((int) ((y + .9F) / PAS_MONDE), 0, CASES - 1)];
        return Float.isNaN(h) ? -1 : h;
    }

    private void poser(float x, float y, float z, float demiX, float demiY, float haut, int rgb, float debut) {
        paves.add(new Pave(x, y, Math.max(0, solMonde(x, y)) + z, demiX, demiY, haut, rgb, debut));
    }

    /** Pagode à quatre étages, au bord du lac. */
    private void temple(float x, float y) {
        poser(x, y, 0, .15F, .15F, .03F, 0xCFC6B4, .8F);
        for (int k = 0; k < 4; k++) {
            float l = .1F - .018F * k;
            float z = .03F + .105F * k;
            poser(x, y, z, l, l, .075F, k % 2 == 0 ? 0xF6E9CE : 0xE9D4A8, .85F + .1F * k);
            poser(x, y, z + .07F, l + .045F, l + .045F, .022F, 0xB8321E, .9F + .1F * k);
            poser(x, y, z + .09F, l + .012F, l + .012F, .018F, 0xE8A832, .92F + .1F * k);
        }
        poser(x, y, .45F, .012F, .012F, .1F, 0xFFC840, 1.3F);
    }

    private void maison(float x, float y, float debut) {
        poser(x, y, 0, .06F, .05F, .055F, 0xF1E2C2, debut + .4F);
        poser(x, y, .055F, .082F, .07F, .022F, 0x9A3A22, debut + .45F);
        poser(x, y, .077F, .05F, .04F, .02F, 0xB5482A, debut + .5F);
    }

    private void bosquet(float x, float y) {
        float h = solMonde(x, y);
        if (x * x + y * y > .62F || h < -.02F || h > .14F || cloche(x, y, -.08F, -.34F, .24F) > .4F || cloche(x, y, -.36F, -.48F, .2F) > .4F) {
            return;
        }
        float t = entre(.8F, 1.25F);
        float debut = entre(.6F, 1.3F);
        poser(x, y, 0, .012F, .012F, .05F * t, 0x6B4A2A, debut);
        poser(x, y, .04F * t, .042F * t, .042F * t, .055F * t, 0x2F7A34, debut);
        poser(x, y, .09F * t, .024F * t, .024F * t, .04F * t, 0x3E9240, debut);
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

    @Override
    float elevation(float t) {
        return ALTITUDE * doux(t, LEVITATION, 0, LEVITATION + 2.4F, 1, EXPLOSION, 1, FIN - .1F, 0) + .06F * sin(1.5F * t) * doux(t, LEVITATION + 1, 0, 10, 1, FUSION, 1, EXPLOSION, 0);
    }

    /** Le ciel, le sol, l'œil, le symbole, les astres, la main, le monde de côté, le lotus d'en haut, puis de face. */
    @Override
    Cadre cadre(float t) {
        float lacet = doux(t, 0, 0, 1.4F, -10, 3, -22, 4.2F, -5, 6.6F, 6, 8, 24, 9, 0, 11.4F, 0, 12.6F, -4, 13.8F, -13, 15.6F, -34, 17.4F, -42, 19.2F, -10, 20.5F, 0, FIN, 0);
        float tangage = doux(t, 0, 6, 1.2F, -24, 2.1F, -26, 3, 34, 3.3F, 34, 4.1F, -21, 5.2F, -19, 6.6F, -17, 7.9F, 24, 8.3F, 20, 9.3F, -20, 11.4F, -24, 12.4F, -23, 13.1F, -21, 13.8F, -19,
            15.6F, -8, 17.6F, -6, 18.7F, 20, 19.4F, 14, 20.5F, -12, FIN, 3);
        float distance = doux(t, 0, 4, 1.4F, 4.8F, 3, 16, 3.3F, 16, 4.1F, 9, 5.2F, 12, 6.6F, 15, 7.9F, 24, 8.3F, 23, 9.3F, 11, 11.4F, 7.5F, 12.2F, 9, 13.1F, 11, 13.8F, 5.4F, 15.6F, 17, 17.6F, 16,
            18.7F, 24, 19.4F, 22, 20.5F, 14, FIN, 3.8F);
        float hauteur = doux(t, 0, 1.1F, 1.4F, 2.7F, 3, .6F, 3.3F, .6F, 4.1F, 4.4F, 5.2F, 5.2F, 6.6F, 5.6F, 7.9F, 2, 9.3F, 5, 11.4F, 4.3F, 12.4F, 4.8F, 13.1F, 5.2F, 13.8F, 3, 15.6F, 3.6F,
            17.6F, 3.4F, 18.7F, 1, 19.4F, 1.5F, 20.5F, 3.6F, FIN, 1.2F);
        return new Cadre(lacet, tangage, distance, hauteur + elevation(t));
    }

    /** Pendant la création du monde, la caméra vise entre le joueur et la sphère. */
    @Override
    void viser(float t, Vector3f sortie) {
        sortie.set(0, -5.4F * doux(t, 13.9F, 0, 15.4F, 1, 17.8F, 1, 19, 0), 0);
    }

    /** Regard au ciel, main levée, puis tendue sur le monde qu'elle referme ; bras ouverts sur le lotus ; immobile à la fin. */
    @Override
    void poser(PlayerModel<?> m, float t) {
        float force = doux(t, 0, 0, .8F, 1, DUREE - .5F, 1, DUREE, 0);
        float leve = doux(t, MAIN, 0, MAIN + 1.2F, 1, MONDE - .1F, 1, MONDE + .8F, 0);
        float tend = doux(t, MONDE - .1F, 0, MONDE + .8F, 1, ECLAT + .1F, 1, LOTUS + .7F, 0);
        float serre = doux(t, POING, 0, ECLAT - .05F, 1, LOTUS + .6F, 0);
        float ouvre = doux(t, LOTUS + .2F, 0, COLONNE + .5F, 1, EXPLOSION, 1, FIN - .1F, 0);
        float flotte = elevation(t) / ALTITUDE;
        float calme = doux(t, EXPLOSION, 0, FIN - .1F, 1);
        float cou = doux(t, .3F, 0, 1.4F, -.3F, 2.8F, .22F, 4.6F, -.12F, LEVITATION, -.05F, 9, -.12F, REGARD, -.1F, MAIN + 1, -.42F, MONDE, -.2F, MONDE + .9F, .06F, POING, .06F,
            LOTUS, .1F, FUSION, -.12F, FIN, -.1F, DUREE - .5F, -.1F, DUREE, 0);
        m.head.xRot = Mth.lerp(force, m.head.xRot, 0) + cou;
        m.head.yRot *= 1 - force;
        for (int cote = -1; cote <= 1; cote += 2) {
            boolean droit = cote < 0;
            var bras = droit ? m.rightArm : m.leftArm;
            float x = droit ? -2.95F * leve - (1.5F + .16F * serre) * tend : -.12F * leve - .2F * tend;
            float ecart = .08F + .16F * flotte * (1 - ouvre) + .85F * ouvre + .13F * calme - (droit ? .55F * leve + .1F * tend : 0);
            bras.xRot = Mth.lerp(force, bras.xRot, x - .25F * ouvre - .1F * calme);
            bras.yRot = Mth.lerp(force, bras.yRot, droit ? -.45F * serre * tend : 0);
            bras.zRot = Mth.lerp(force, bras.zRot, -cote * ecart);
            var jambe = droit ? m.rightLeg : m.leftLeg;
            jambe.xRot = Mth.lerp(force, jambe.xRot, flotte * (droit ? .3F : -.04F));
            jambe.zRot = Mth.lerp(force, jambe.zRot, -cote * (.03F + .02F * calme));
        }
    }

    /** Hauteur du corps dans la scène : vu par ses propres yeux, le joueur n'a pas quitté le sol. */
    private float altitude(float t) {
        return premierePersonne ? 0 : elevation(t);
    }

    private static float presenceCiel(float t) {
        return doux(t, CIEL, 0, 1.3F, 1, FIN - .4F, 1, DUREE - 1.1F, .85F, DUREE - .1F, 0);
    }

    /** Du plein or (0) à la nuit de l'éclipse (1). */
    private static float nuit(float t) {
        return doux(t, .2F, .5F, 1.6F, 0, OEIL - .3F, .1F, OEIL + .2F, .62F, EVEIL + .1F, .3F, LEVITATION, .3F, SOLEIL - .3F, .12F, LUNE + .1F, .3F, ETOILES - .1F, 1, FRAPPE, .92F, FRAPPE + .5F, .6F,
            MONDE + .8F, .74F, ECLAT - .05F, .82F, ECLAT + .15F, .05F, COLONNE, .3F, EXPLOSION - .15F, .7F, EXPLOSION, 0, FIN - .2F, .12F, FIN + .6F, .45F);
    }

    /** Pénombre jetée sur la terre et sur le joueur, pour que l'or éclate. */
    private static float penombre(float t) {
        return presenceCiel(t) * doux(t, OEIL - .3F, 0, OEIL + .2F, .55F, EVEIL + .15F, .12F, LEVITATION, .16F, SOLEIL, .1F, LUNE + .1F, .25F, ETOILES - .1F, .8F, REGARD, .74F, FRAPPE, .62F, FRAPPE + .5F, .32F,
            MONDE + .8F, .45F, ECLAT - .05F, .6F, ECLAT + .15F, 0, COLONNE, .1F, EXPLOSION - .15F, .45F, EXPLOSION, 0);
    }

    private static float blancheur(float t) {
        return lin(t, EXPLOSION - .1F, 0, EXPLOSION + .08F, .9F, EXPLOSION + 1.1F, 0);
    }

    private static int teinteCiel(float t, float k) {
        float s = lisse(k);
        int jour = melange(s, HORIZON, ZENITH);
        return melange(blancheur(t), melange(nuit(t), jour, melange(s, HORIZON_NUIT, ZENITH_NUIT)), BLANC_OR);
    }

    @Override
    int brume(float t) {
        return argb(teinteCiel(t, 0), .92F * presenceCiel(t));
    }

    @Override
    int voile(float t) {
        float explosion = lin(t, EXPLOSION - .06F, 0, EXPLOSION + .08F, .35F, EXPLOSION + .8F, 0);
        return argb(BLANC_OR, Math.max(explosion, .5F * lin(t, EVEIL, 0, EVEIL + .07F, .4F, EVEIL + .5F, 0, FRAPPE - .02F, 0, FRAPPE + .05F, .4F, FRAPPE + .4F, 0) + lin(t, ECLAT - .03F, 0, ECLAT + .07F, .18F, ECLAT + .5F, 0)));
    }

    @Override
    float secousse(float t) {
        return lin(t, OEIL - .2F, 0, OEIL + .3F, .1F, EVEIL, .14F, EVEIL + .08F, .42F, EVEIL + 1, 0, PILIERS + .4F, 0, PILIERS + .5F, .2F, PILIERS + 1.4F, 0, FRAGMENTS - .2F, 0, FRAGMENTS + .3F, .16F, SOLEIL, 0, ONDE, 0, ONDE + .08F, .3F, ONDE + .9F, 0, FRAPPE, 0, FRAPPE + .06F, .4F, FRAPPE + .8F, .05F, MONDE, 0, ECLAT, 0, ECLAT + .05F, .38F, ECLAT + .6F, 0, EXPLOSION, 0,
            EXPLOSION + .06F, .48F, EXPLOSION + .8F, 0);
    }

    /** Yeux clos dans la colonne de lumière, rouverts quand elle disparaît. */
    private static float fermeture(float t) {
        return doux(t, COLONNE, 0, COLONNE + .4F, 1, FIN - .3F, 1, FIN + .2F, 0);
    }

    // ------------------------------------------------------------------ terrain réel

    @Override
    void tick(int tick) {
        if (tick == 0) {
            releverTerrain();
        }
    }

    /** Lit une fois la hauteur du sol, pour y coucher le diagramme, et la couleur du bloc sous les pieds. */
    private void releverTerrain() {
        var monde = joueur.level();
        var pieds = joueur.position();
        for (int i = -PORTEE_RELIEF; i <= PORTEE_RELIEF; i++) {
            for (int j = -PORTEE_RELIEF; j <= PORTEE_RELIEF; j++) {
                BlockPos base = BlockPos.containing(d.monde(pieds, i, j, .5F));
                for (int k = 3; k >= -4; k--) {
                    BlockPos pos = base.above(k);
                    if (!monde.getBlockState(pos).getCollisionShape(monde, pos).isEmpty()) {
                        relief[i + PORTEE_RELIEF][j + PORTEE_RELIEF] = k < 3 ? k + 1 : 0;
                        break;
                    }
                }
            }
        }
        BlockState sol = monde.getBlockState(joueur.getOnPos());
        int teinte = sol.getMapColor(monde, joueur.getOnPos()).col;
        if (teinte != 0) {
            teinteSol = teinte;
        }
    }

    /** Hauteur où poser une ligne : au-dessus du plus haut des blocs voisins. */
    private float sol(float x, float y) {
        int haut = Integer.MIN_VALUE;
        for (int k = 0; k < 4; k++) {
            int i = Mth.floor(x + (k % 2 == 0 ? .8F : .2F));
            int j = Mth.floor(y + (k < 2 ? .8F : .2F));
            boolean dedans = Math.abs(i) <= PORTEE_RELIEF && Math.abs(j) <= PORTEE_RELIEF;
            haut = Math.max(haut, dedans ? relief[i + PORTEE_RELIEF][j + PORTEE_RELIEF] : 0);
        }
        return haut;
    }

    // ------------------------------------------------------------------ rendu

    @Override
    float paupieres(float t) {
        return fermeture(t);
    }

    @Override
    void dessiner(float t) {
        regard.set(d.ecranY).cross(d.ecranX).normalize();
        penombre(argb(0x080410, penombre(t)));
        if (joueur != null && !premierePersonne) {
            corps.paupieres(d, (AbstractClientPlayer) joueur, fermeture(t));
        }
        corps.point(d, Membre.BRAS_DROIT, 1, 11, 0, paume);
        corps.point(d, Membre.TETE, 0, -4, 0, tete);
        centreMonde.set(0, -9, altitude(t) + 2);

        ciel(t);
        nuees(t);
        cerclesCiel(t);
        astres(t);
        gloire(t);
        faille(t);
        diagramme(t);
        parterre(t);
        boolean auCiel = fusion(t) <= 0;
        for (int passe = 0; passe < 2; passe++) {
            boolean fond = passe == 0;
            melanger(fond);
            ecrinOeil(t, fond);
            anneauxOeil(t, fond, true);
        }
        if (auCiel) {
            oeil(t);
        }
        for (int passe = 0; passe < 2; passe++) {
            boolean fond = passe == 0;
            melanger(fond);
            anneauxOeil(t, fond, false);
            piliers(t, fond);
            for (float[] o : ONDES) {
                onde(t - o[0], o[1], o[2], fond);
            }
            colonne(t, fond);
        }
        lotus(t);
        symbole(t);
        if (!auCiel) {
            oeil(t);
        }
        for (int passe = 0; passe < 2; passe++) {
            melanger(passe == 0);
            rayon(t, passe == 0);
            auraFinale(t, passe == 0);
        }
        fragments(t);
        monde(t);
        poussieres(t);
        glyphes(t);
        petalesVolants(t);
        eclat(t, ECLAT, centreMonde, 2.4F);
        eclat(t, EXPLOSION, p.set(0, 0, 1.1F + altitude(t)), 3);
        lumiereCorps(t);
    }

    /** Assombrit tout ce que Minecraft a déjà dessiné. */
    private void penombre(int c) {
        if (c >>> 24 == 0) {
            return;
        }
        Dessin.translucide();
        RenderSystem.disableDepthTest();
        d.debutCouleur();
        for (int k = 0; k < 4; k++) {
            d.point(q.set(d.camera).fma(.3F, regard).fma(k == 0 || k == 3 ? -2 : 2, d.ecranX).fma(k < 2 ? -2 : 2, d.ecranY), c);
        }
        d.fin();
        RenderSystem.enableDepthTest();
        Dessin.additif();
    }

    private static void melanger(boolean fond) {
        if (fond) {
            Dessin.absorbant();
        } else {
            Dessin.additif();
        }
    }

    /** Couleur d'une passe : un creux de bronze d'abord, puis la lumière, pour que l'or se lise aussi sur le ciel clair. */
    private static int teinte(boolean fond, int rgb, float alpha) {
        return fond ? Dessin.ombre(BRONZE, .8F * alpha) : argb(rgb, alpha);
    }

    private static int melange(float x, int a, int b) {
        return FastColor.ARGB32.lerp(borne(x), a, b) & 0xFFFFFF;
    }

    private static int eclairer(int rgb, float k) {
        return Math.min(255, (int) ((rgb >> 16 & 0xFF) * k)) << 16 | Math.min(255, (int) ((rgb >> 8 & 0xFF) * k)) << 8 | Math.min(255, (int) ((rgb & 0xFF) * k));
    }

    /** Vaut 0 au contact de la caméra : rien ne doit la boucher. */
    private float recul(Vector3f point, float debut, float fin) {
        return lisse((point.distance(d.camera) - debut) / (fin - debut));
    }

    private boolean visible(float x, float y, float z, float marge) {
        return regard.x * (x - d.camera.x) + regard.y * (y - d.camera.y) + regard.z * (z - d.camera.z) > -marge;
    }

    // ------------------------------------------------------------------ 1. le ciel et la terre

    /** Voûte d'or : la lumière coule du zénith jusqu'à l'horizon. */
    private void ciel(float t) {
        if (presenceCiel(t) <= 0) {
            return;
        }
        Dessin.translucide();
        d.debutCouleur();
        for (int j = 0; j < COURONNES_CIEL; j++) {
            for (int i = 0; i < SECTEURS_CIEL; i++) {
                float a = Mth.TWO_PI * (i + .5F) / SECTEURS_CIEL;
                float b = hauteurVoute(j + .5F);
                if (regard.dot(cos(b) * cos(a), cos(b) * sin(a), sin(b)) < .1F) {
                    continue;
                }
                pointCiel(t, i, j);
                pointCiel(t, i + 1, j);
                pointCiel(t, i + 1, j + 1);
                pointCiel(t, i, j + 1);
            }
        }
        d.fin();
        Dessin.additif();
    }

    private static float hauteurVoute(float j) {
        return Mth.lerp(puis(j / COURONNES_CIEL, 1.35F), -.05F, Mth.HALF_PI);
    }

    private void pointCiel(float t, int i, int j) {
        float k = (float) j / COURONNES_CIEL;
        float a = Mth.TWO_PI * i / SECTEURS_CIEL;
        float b = hauteurVoute(j);
        float coule = t < FIN ? lisse((t - CIEL) / .5F - 1.1F * (1 - k)) : 1;
        d.point(RAYON_CIEL * cos(b) * cos(a), RAYON_CIEL * cos(b) * sin(a), RAYON_CIEL * sin(b), argb(teinteCiel(t, 1.25F * k), .97F * presenceCiel(t) * coule));
    }

    /** Nuées d'or pâle qui dérivent sur la voûte. */
    private void nuees(float t) {
        float force = presenceCiel(t) * lisse((t - .5F) / 1.4F) * Mth.lerp(nuit(t), .3F, .13F);
        if (force <= 0) {
            return;
        }
        d.debut("energie");
        for (int j = 0; j < RAYONS_NUEES.length - 1; j++) {
            for (int i = 0; i < SECTEURS_CIEL; i++) {
                float a = Mth.TWO_PI * (i + .5F) / SECTEURS_CIEL;
                float r = RAYONS_NUEES[j + 1];
                if (!visible(r * cos(a), r * sin(a), 24, 2)) {
                    continue;
                }
                pointNuee(t, i, j, force);
                pointNuee(t, i + 1, j, force);
                pointNuee(t, i + 1, j + 1, force);
                pointNuee(t, i, j + 1, force);
            }
        }
        d.fin();
    }

    private void pointNuee(float t, int i, int j, float force) {
        float r = RAYONS_NUEES[j];
        float x = r * cos(Mth.TWO_PI * i / SECTEURS_CIEL);
        float y = r * sin(Mth.TWO_PI * i / SECTEURS_CIEL);
        d.point(x, y, 28 - .0018F * r * r, .009F * x + .008F * t, .013F * y + .004F * t, argb(OR_CLAIR, force * (1 - .95F * lisse((r - 30) / 58))));
    }

    /** Quatre cercles concentriques gravés dans le ciel, tracés l'un après l'autre puis en lente rotation. */
    private void cerclesCiel(float t) {
        float force = doux(t, RUNES, 0, RUNES + .3F, 1, 2.3F, 1, 2.9F, 0, OEIL, 0, OEIL + 1, .3F, SOLEIL - .8F, .3F, SOLEIL, 0);
        if (force <= 0) {
            return;
        }
        p.set(0, 46, 44);
        for (int passe = 0; passe < 2; passe++) {
            melanger(passe == 0);
            for (Object[] c : CERCLES_CIEL) {
                float progres = lisse((t - RUNES - (float) c[3]) / 1.1F);
                if (progres <= 0) {
                    continue;
                }
                float r = (float) c[1];
                d.debut((String) c[0]);
                d.disque(p, u.set(r, 0, 0), v.set(0, .55F * r, .83F * r), (float) c[2] * t, progres, passe == 0 ? Dessin.ombre(0x301800, .9F * force) & 0xFFFFFF : BLANC_OR,
                    passe == 0 ? 1 : force);
                d.fin();
            }
        }
    }

    private static float presenceDiagramme(float t) {
        return doux(t, DIAGRAMME, 1, ENSEMBLE, 1, ENSEMBLE + 1, .55F, LEVITATION, .55F, SYMBOLE, .85F, ONDE + 1, .7F, GLYPHES, .5F, MONDE + .2F, 0);
    }

    /** Lignes de lumière qui courent du joueur vers l'horizon, couchées sur le relief. */
    private void diagramme(float t) {
        float force = presenceDiagramme(t);
        if (t <= DIAGRAMME || force <= 0) {
            return;
        }
        float front = 36 * puis(borne((t - DIAGRAMME) / 1.5F), 1.3F);
        d.debut("lueur");
        float nappe = Math.min(17, front);
        d.plaque(p.set(0, 0, SOL), u.set(nappe, 0, 0), v.set(0, nappe, 0), 0, 0, 1, 1, argb(OR, .5F * force));
        d.fin();
        // le creux sombre ne sert qu'au plan d'ensemble
        for (int passe = t < ENSEMBLE ? 0 : 1; passe < 2; passe++) {
            melanger(passe == 0);
            d.debut("halo");
            for (Trace trace : diagramme) {
                float part = trace.demi > DEMI_FIN ? 1 : 1 - lisse((t - ENSEMBLE) / .6F);
                if (passe == 0 && trace.demi < .08F || part <= 0) {
                    continue;
                }
                for (int i = 2; i < trace.xy.length; i += 2) {
                    ligneSol(trace.xy[i - 2], trace.xy[i - 1], trace.xy[i], trace.xy[i + 1], trace.demi * (passe == 0 ? 3 : 2), front, force * part, passe == 0);
                }
            }
            d.fin();
        }
    }

    private void ligneSol(float x0, float y0, float x1, float y1, float demi, float front, float force, boolean fond) {
        float r0 = Mth.sqrt(x0 * x0 + y0 * y0);
        float r1 = Mth.sqrt(x1 * x1 + y1 * y1);
        if (Math.min(r0, r1) > front || !visible(x1, y1, 0, 1)) {
            return;
        }
        float l = demi / Math.max(.001F, (float) Math.hypot(x1 - x0, y1 - y0));
        float nx = (y0 - y1) * l;
        float ny = (x1 - x0) * l;
        float z0 = sol(x0, y0) + (fond ? 1 : 1.5F) * SOL;
        float z1 = sol(x1, y1) + (fond ? 1 : 1.5F) * SOL;
        int c0 = teinteLigne(r0, front, force, fond);
        int c1 = teinteLigne(r1, front, force, fond);
        d.point(x0 - nx, y0 - ny, z0, 0, .5F, c0);
        d.point(x0 + nx, y0 + ny, z0, 1, .5F, c0);
        d.point(x1 + nx, y1 + ny, z1, 1, .5F, c1);
        d.point(x1 - nx, y1 - ny, z1, 0, .5F, c1);
    }

    private static int teinteLigne(float r, float front, float force, boolean fond) {
        float tracee = lisse((front - r) / 1.2F) * (1 - lisse((r - 24) / 10));
        return fond ? Dessin.ombre(BRONZE, .55F * force * tracee) : argb(melange(1 - (front - r) / 5, OR_CLAIR, BLANC), force * tracee);
    }

    /** Lumières éparses qui naissent partout, montent doucement et scintillent. */
    private void poussieres(float t) {
        float force = doux(t, .2F, 0, 2, 1, OEIL + 1, 1, SYMBOLE, .7F, EXPLOSION, .8F, FIN, .5F, DUREE - .1F, 0);
        if (force <= 0) {
            return;
        }
        int nombre = t < OEIL + 1 ? NB_POUSSIERES : NB_RESTE;
        Dessin.additif();
        d.debut("lueur");
        for (int i = 0; i < nombre; i++) {
            Grain g = poussieres[i];
            float vie = fract(t / g.duree + g.debut);
            p.set(g.place.x, g.place.y, g.place.z + 1.6F * vie).add(.3F * sin(.7F * t + 9 * g.debut), .3F * cos(.6F * t + 7 * g.debut), 0);
            // le surplus de la première phase s'éteint en fondu
            float part = i < NB_RESTE ? 1 : 1 - lisse((t - OEIL) / .9F);
            float vif = force * part * lisse((t - .2F - 1.4F * g.debut) / .5F) * sin(Math.PI * vie) * (.6F + .4F * sin(4 * t + 40 * g.debut)) * recul(p, 2.4F, 5);
            if (vif > .01F && visible(p.x, p.y, p.z, 0)) {
                d.lueur(p.x, p.y, p.z, 1.7F * g.taille, argb(i % 3 == 0 ? BLANC : OR_CLAIR, Math.min(1, 1.3F * vif)));
            }
        }
        d.fin();
    }

    // ------------------------------------------------------------------ 2. l'œil

    /** Fusion de l'œil avec le symbole, de 0 à 1. */
    private static float fusion(float t) {
        return lisse((t - FUSION) / 1.1F);
    }

    /** Présence de l'œil : il s'efface pendant que défilent les astres. */
    private static float presenceOeil(float t) {
        return doux(t, OEIL, 0, OEIL + .5F, 1, SOLEIL - .7F, 1, SOLEIL - .1F, 0, ONDE + .1F, 0, REGARD - .3F, 1, EXPLOSION, 1, EXPLOSION + .15F, 0);
    }

    private static float fixe(float t) {
        return lisse((t - REGARD - .7F) / .45F);
    }

    /** Trait de lumière qui fend le ciel d'un bord à l'autre avant que l'œil ne s'ouvre dedans. */
    private void faille(float t) {
        float force = doux(t, OEIL - .35F, 0, OEIL - .1F, 1, EVEIL + .1F, 1, EVEIL + .7F, 0) + .8F * doux(t, REGARD - .6F, 0, REGARD - .3F, 1, REGARD, 1, REGARD + .4F, 0);
        if (force <= 0) {
            return;
        }
        float large = (t < SOLEIL ? 1.9F * DEMI_OEIL * lisse((t - OEIL + .35F) / .55F) : DEMI_OEIL) + 25 * lisse((t - EVEIL) / .7F) * (t < SOLEIL ? 1 : 0);
        d.debut("halo");
        for (int cote = -1; cote <= 1; cote += 2) {
            trait[0].set(PLACE_OEIL).add(0, .5F, 0);
            trait[1].set(trait[0]).add(cote * large, 0, 0);
            d.ruban(trait, s -> 4.2F * (1 - s), s -> argb(OR, .75F * force * (1 - .6F * s)));
            d.ruban(trait, s -> 1.1F * (1 - s), s -> argb(BLANC, force));
        }
        d.fin();
        d.debut("lueur");
        d.plaque(p.set(PLACE_OEIL), u.set(1.2F * large, 0, 0), v.set(0, -4, 6), 0, 0, 1, 1, argb(OR_CLAIR, .7F * force));
        d.fin();
    }

    /** Gloire : de longs rayons tournent lentement derrière l'œil, et jaillissent quand il s'ouvre. */
    private void gloire(float t) {
        float force = presenceOeil(t) * (1 - lisse(2 * fusion(t))) * lisse((t - EVEIL) / .5F);
        if (force <= 0) {
            return;
        }
        float elan = 1 + .5F * lin(t, EVEIL, 0, EVEIL + .15F, 1, EVEIL + 1.3F, 0) + .6F * lin(t, FRAPPE - .3F, 0, FRAPPE, 1, FRAPPE + 1.2F, 0);
        // le plan de l'œil, tourné vers le joueur
        u.set(1, 0, 0);
        v.set(0, -.62F, .78F);
        d.debut("halo");
        for (int i = 0; i < NB_GLOIRE; i++) {
            float a = Mth.TWO_PI * (i + .5F * alea[i]) / NB_GLOIRE + .03F * t * (i % 2 == 0 ? 1 : -1);
            float l = (34 + 34 * alea[i + 28]) * elan;
            float vif = Math.min(1, force * elan * (.2F + .13F * sin(.9F * t + 5 * alea[i])));
            float bout = 2.2F + 3 * alea[63 - i];
            int rgb = i % 3 == 0 ? BLANC_OR : OR_CLAIR;
            n.set(u).mul(1.25F * cos(a)).fma(.8F * sin(a), v);
            trait[0].set(PLACE_OEIL).add(0, 2, 1).fma(12, n);
            trait[1].set(trait[0]).fma(l, n);
            d.ruban(trait, s -> .8F + bout * s, s -> argb(rgb, vif * (1 - s)));
        }
        d.fin();
    }

    /** Lueur et nuages qui s'écartent autour de l'œil. */
    private void ecrinOeil(float t, boolean fond) {
        float force = presenceOeil(t) * (1 - lisse(2 * fusion(t)));
        if (force <= 0) {
            return;
        }
        d.debut("lueur");
        if (!fond) {
            d.lueur(PLACE_OEIL.x, PLACE_OEIL.y + 1, PLACE_OEIL.z, 1.5F * DEMI_OEIL, argb(OR, .45F * force));
        }
        float ouvre = .75F + .25F * lisse((t - OEIL) / 1.4F);
        for (Grain g : bouffees) {
            float grosse = DEMI_OEIL / 13 * g.taille;
            float x = PLACE_OEIL.x + DEMI_OEIL * ouvre * (g.place.x + .05F * sin(.4F * t + g.debut));
            float z = PLACE_OEIL.z + DEMI_OEIL * ouvre * (g.place.y + g.place.z);
            float y = PLACE_OEIL.y + 1.2F - .8F * DEMI_OEIL * g.place.y;
            if (fond) {
                d.lueur(x, y, z - .35F * grosse, 1.25F * grosse, Dessin.ombre(0x7A4A10, .5F * force * g.duree));
            } else {
                d.lueur(x, y, z, grosse, argb(OR_CLAIR, .3F * force * g.duree));
            }
        }
        d.fin();
    }

    /** Son ouverture : il s'éveille, cligne, se ferme pendant que défilent les astres, puis se rouvre sur le joueur. */
    private static float ouverture(float t) {
        return doux(t, EVEIL - .1F, 0, EVEIL + .05F, .12F, EVEIL + .3F, 1.12F, EVEIL + .7F, 1, LEVITATION - .75F, 1, LEVITATION - .6F, .06F, LEVITATION - .35F, 1, SOLEIL - .75F, 1, SOLEIL - .2F, 0,
            REGARD - .15F, 0, REGARD + .15F, 1.1F, REGARD + .4F, 1);
    }

    private void oeil(float t) {
        float force = presenceOeil(t);
        if (force <= 0) {
            return;
        }
        float k = fusion(t);
        float fixe = fixe(t);
        float taille = Mth.lerp(k, DEMI_OEIL, 3.9F) / EyePainter.HALF;
        // tourné vers le joueur : de biais dans les nuées, puis droit devant dans le symbole, d'où son puits ne doit pas sortir
        p.set(PLACE_OEIL).lerp(centreSymbole, k).add(0, -(.06F + 1.4F * EyePainter.DEEP * taille) * k, 0);
        float cherche = t < SOLEIL ? lin(t, OEIL + 1.2F, 0, OEIL + 1.5F, -.9F, OEIL + 2.1F, -.9F, OEIL + 2.35F, .8F, LEVITATION - .5F, .8F, LEVITATION, 0) : .7F * (1 - lisse((t - REGARD - .55F) / .2F));
        PoseStack repere = d.repere(p);
        repere.mulPose(Axis.XP.rotation(.66F * (1 - k)));
        repere.mulPose(Axis.YP.rotation(.22F * cherche));
        repere.scale(taille, taille, taille);
        MultiBufferSource.BufferSource tampons = Minecraft.getInstance().renderBuffers().bufferSource();
        new EyePainter(EyePainter.GOLD, repere, tampons, t, new EyePainter.Look(ouverture(t), cherche, -.3F * Math.abs(cherche), fixe, force)).draw();
        tampons.endBatch();
        Dessin.ouvrir();
        Dessin.additif();
        d.debut("lueur");
        // le fond du puits s'embrase quand il trouve le joueur
        float braise = .22F * ouverture(t) + fixe * (.25F + .08F * sin(3 * t)) + .8F * lin(t, REGARD + .8F, 0, REGARD + 1.05F, 1, REGARD + 2, 0);
        d.lueur(p.x, p.y - .3F, p.z, .36F * taille * EyePainter.HALF, argb(OR, Math.min(1, .8F * force * braise)));
        d.fin();
    }

    /** Anneaux gravés qui ceignent l'œil comme une planète ; la moitié arrière se trace avant lui. */
    private void anneauxOeil(float t, boolean fond, boolean arriere) {
        float force = presenceOeil(t) * (1 - lisse(3 * fusion(t)));
        for (int i = 0; i < ANNEAUX_OEIL.length; i++) {
            float[] a = ANNEAUX_OEIL[i];
            float k = t < SOLEIL ? lisse((t - ANNEAUX - .3F * i) / 1.1F) : lisse((t - REGARD - .2F * i) / .8F);
            if (k * force <= 0) {
                continue;
            }
            q.set(PLACE_OEIL);
            u.set(a[0] * (1.4F - .4F * k), 0, 0);
            v.set(0, a[1], a[2]).mul(1.4F - .4F * k);
            couronneGravee(GRAVURES[i], a[3] * t, .84F, .9F * k * force, fond, arriere ? 1 : -1);
            if (!fond) {
                cercleEpais(.985F, .016F, k * force, arriere ? 1 : -1);
            }
        }
    }

    /**
     * Couronne extérieure d'un cercle gravé, centrée en {@link #q}, dans le plan ({@link #u}, {@link #v}).
     *
     * @param dedans rayon intérieur, en part du rayon
     * @param moitie 1 : seulement ce qui est derrière le centre, -1 : devant, 0 : tout
     */
    private void couronneGravee(String texture, float rotation, float dedans, float force, boolean fond, int moitie) {
        d.debut(texture);
        for (int i = 0; i < COTES_ANNEAU; i++) {
            float a = Mth.TWO_PI * (i + .5F) / COTES_ANNEAU;
            p.set(u).mul(cos(a)).fma(sin(a), v);
            vue.set(d.camera).sub(q);
            if (moitie != 0 && p.dot(vue) * moitie > 0) {
                continue;
            }
            p.add(q);
            int c = teinte(fond, melange(.4F, OR_CLAIR, BLANC), force * recul(p, 1.2F, 2.6F));
            for (int k = 0; k < 4; k++) {
                float b = Mth.TWO_PI * (i + (k == 1 || k == 2 ? 1 : 0)) / COTES_ANNEAU;
                float r = k < 2 ? dedans : 1;
                d.point(q.x + r * (u.x * cos(b) + v.x * sin(b)), q.y + r * (u.y * cos(b) + v.y * sin(b)), q.z + r * (u.z * cos(b) + v.z * sin(b)),
                    .5F + .499F * r * cos(b + rotation), .5F - .499F * r * sin(b + rotation), c);
            }
        }
        d.fin();
    }

    /** Bande unie, dans le même plan et par moitié comme {@link #couronneGravee}. */
    private void cercleEpais(float rayon, float demi, float force, int moitie) {
        d.debut("halo");
        vue.set(d.camera).sub(q);
        int c = argb(OR_CLAIR, force);
        for (int i = 0; i < COTES_ANNEAU; i++) {
            float a = Mth.TWO_PI * i / COTES_ANNEAU;
            float b = Mth.TWO_PI * (i + 1) / COTES_ANNEAU;
            if (p.set(u).mul(cos((a + b) / 2)).fma(sin((a + b) / 2), v).dot(vue) * moitie > 0) {
                continue;
            }
            for (int k = 0; k < 4; k++) {
                float angle = k == 0 || k == 3 ? a : b;
                float r = rayon + (k < 2 ? -demi : demi);
                d.point(q.x + r * (u.x * cos(angle) + v.x * sin(angle)), q.y + r * (u.y * cos(angle) + v.y * sin(angle)),
                    q.z + r * (u.z * cos(angle) + v.z * sin(angle)), k < 2 ? 0 : 1, .5F, c);
            }
        }
        d.fin();
    }

    /** Piliers de lumière qui tombent du ciel l'un après l'autre. */
    private void piliers(float t, boolean fond) {
        float force = doux(t, PILIERS, 1, SOLEIL - .7F, 1, SOLEIL, 0);
        if (t <= PILIERS || force <= 0) {
            return;
        }
        for (float[] pied : PIEDS_PILIERS) {
            float k = borne((t - PILIERS - pied[2]) / .45F);
            if (k <= 0) {
                continue;
            }
            float bas = HAUT_CIEL * (1 - k * k);
            float choc = k < 1 ? 0 : 1 - lisse((t - PILIERS - pied[2] - .45F) / .7F);
            d.debut("halo");
            for (int i = 0; i < pilier.length; i++) {
                pilier[i].set(pied[0], pied[1], bas + HAUT_CIEL * puis((float) i / (pilier.length - 1), 2));
            }
            int large = teinte(fond, OR, (fond ? .55F : .6F) * force);
            int coeur = teinte(fond, BLANC_OR, .85F * force);
            d.ruban(pilier, s -> (3.4F + 2 * choc) * (1 + .5F * s), s -> large);
            d.ruban(pilier, s -> 1.1F + .9F * choc, s -> coeur);
            d.fin();
            if (k >= 1) {
                d.debut("lueur");
                float r = 7 + 6 * choc;
                d.plaque(p.set(pied[0], pied[1], 3 * SOL + sol(pied[0], pied[1])), u.set(r, 0, 0), v.set(0, r, 0), 0, 0, 1, 1, teinte(fond, OR_CLAIR, (.6F + .4F * choc) * force));
                d.fin();
            }
        }
    }

    // ------------------------------------------------------------------ 3. le domaine du monde

    /** Grand taiji de lumière blanche et d'or, sous les pieds du joueur, qui se dresse enfin derrière lui pour accueillir l'œil. */
    private void symbole(float t) {
        float ouvre = doux(t, SYMBOLE, 0, SYMBOLE + 1, 1);
        float force = lisse((t - SYMBOLE) / .4F) * (1 - lisse((t - EXPLOSION) / .15F));
        float k = fusion(t);
        centreSymbole.set(0, 3.4F * k, Mth.lerp(k, Math.max(.05F, altitude(t) - .3F), altitude(t) + 6));
        if (force <= 0) {
            return;
        }
        float r = Mth.lerp(k, doux(t, LOTUS - .2F, 7, LOTUS + .7F, 2.4F), 5) * ouvre * (1 + .12F * lin(t, FUSION + .95F, 0, FUSION + 1.1F, 1, EXPLOSION, 0));
        float angle = .3F * (t - SYMBOLE) + 2.2F * (1 - ouvre);
        float dresse = Mth.HALF_PI * k;
        radial.set(1, 0, 0);
        lateral.set(0, cos(dresse), sin(dresse));
        u.set(radial).mul(cos(angle)).fma(sin(angle), lateral).mul(r);
        v.set(radial).mul(-sin(angle)).fma(cos(angle), lateral).mul(r);
        q.set(centreSymbole);
        Dessin.translucide();
        d.debutCouleur();
        float corps = .93F * force;
        for (int i = 0; i < COTES_SYMBOLE; i++) {
            float a = Mth.PI * i / COTES_SYMBOLE;
            float b = Mth.PI * (i + 1) / COTES_SYMBOLE;
            moitie(a, b, 1, argb(0xF7EAD0, corps), argb(BLANC, corps));
            moitie(a, b, -1, argb(0xC67A16, corps), argb(0xF0A62C, corps));
        }
        pastille(0, .5F, .15F, argb(0xD98A1C, corps));
        pastille(0, -.5F, .15F, argb(BLANC, corps));
        d.fin();
        for (int passe = 0; passe < 2; passe++) {
            boolean fond = passe == 0;
            melanger(fond);
            u.mul(1.42F);
            v.mul(1.42F);
            couronneGravee("dao_trigrammes", -.55F * t, .74F, force * ouvre, fond, 0);
            u.mul(1 / 1.42F);
            v.mul(1 / 1.42F);
        }
        d.debut("halo");
        anneau(1.01F, .06F, argb(BLANC_OR, force));
        d.fin();
    }

    /** Bande d'une moitié du taiji, du S central au bord ; {@code cote} : 1 pour la claire, -1 pour la dorée. */
    private void moitie(float a, float b, int cote, int coeur, int bord) {
        pointSymbole(sTaiji(a), cos(a), coeur);
        pointSymbole(cote * sin(a), cos(a), bord);
        pointSymbole(cote * sin(b), cos(b), bord);
        pointSymbole(sTaiji(b), cos(b), coeur);
    }

    /** Abscisse du S central à la hauteur cos(a), pour un cercle de rayon 1. */
    private static float sTaiji(float a) {
        float y = cos(a);
        float c = y > 0 ? y - .5F : y + .5F;
        return (y > 0 ? -1 : 1) * Mth.sqrt(Math.max(0, .25F - c * c));
    }

    private void pointSymbole(float x, float y, int c) {
        d.point(q.x + x * u.x + y * v.x, q.y + x * u.y + y * v.y, q.z + x * u.z + y * v.z, c);
    }

    private void pastille(float x, float y, float r, int c) {
        int cotes = 24;
        for (int i = 0; i < cotes; i += 2) {
            pointSymbole(x, y, c);
            for (int k = 0; k < 3; k++) {
                float a = Mth.TWO_PI * (i + k) / cotes;
                pointSymbole(x + r * cos(a), y + r * sin(a), c);
            }
        }
    }

    /** Cercle lisse centré en {@link #q}, dans le plan ({@link #u}, {@link #v}) ; à appeler avec la texture « halo ». */
    private void anneau(float rayon, float largeur, int c) {
        for (int i = 0; i <= COTES_ANNEAU; i++) {
            float a = Mth.TWO_PI * i / COTES_ANNEAU;
            cercle[i].set(q).fma(rayon * cos(a), u).fma(rayon * sin(a), v);
        }
        d.ruban(cercle, s -> largeur, s -> c);
    }

    /** Mottes arrachées au sol, qui montent et tournent lentement autour du joueur. */
    private void fragments(float t) {
        if (t <= FRAGMENTS || t >= ECLAT + .7F) {
            return;
        }
        Dessin.translucide();
        RenderSystem.depthMask(true);
        d.debutCouleur();
        float chasse = puis(borne((t - ECLAT) / .7F), .6F);
        for (Fragment f : fragments) {
            float monte = lisse((t - FRAGMENTS - f.debut) / 1.7F);
            if (monte <= 0) {
                continue;
            }
            float a = f.angle + 1.1F / f.rayon * (t - FRAGMENTS);
            float r = f.rayon + 9 * chasse;
            // écartées du champ pendant que la caméra passe de côté
            origine.set(r * cos(a), r * sin(a), -9 * f.taille + (f.hauteur + 9 * f.taille) * monte + .12F * sin(1.1F * t + 5 * f.debut) * monte);
            taille = f.taille * (1 - lisse(chasse)) * lisse((origine.distance(d.camera) - 3 - 5 * f.taille) / 3)
                * (origine.y < 0 ? lisse((Math.abs(origine.x) - 1.6F) / 1.4F) : 1)
                * Mth.lerp(ampleur(t), 1, lisse((origine.distance(centreMonde) - 8 - 3 * f.taille) / 2));
            if (taille <= .01F) {
                continue;
            }
            orienter(3 * f.angle + .3F * t, .16F * sin(.7F * t + f.angle));
            for (Face face : f.faces) {
                bloc(face);
            }
        }
        d.fin();
        RenderSystem.depthMask(false);
        Dessin.additif();
    }

    private void bloc(Face f) {
        int rgb = f.couche == 0 ? f.axe == 2 && f.sens > 0 ? teinteSol : melange(.35F, 0x7A5A3A, teinteSol) : f.couche == 1 ? 0x7A5A3A : 0x807A74;
        float centre = f.axe == 0 ? f.x : f.axe == 1 ? f.y : f.z;
        float a = f.axe == 0 ? f.y : f.x;
        float b = f.axe == 2 ? f.y : f.z;
        face(f.axe, f.sens, centre + .5F * f.sens, a - .5F, a + .5F, b - .5F, b + .5F, rgb, .1F * ((f.x + 2 * f.y) % 2));
    }

    /** Oriente le repère des volumes : rotation autour de la verticale, puis léger roulis ; à appeler après {@link #origine} et {@link #taille}. */
    private void orienter(float lacet, float roulis) {
        axes[0].set(cos(lacet) * cos(roulis), sin(lacet) * cos(roulis), sin(roulis));
        axes[1].set(-sin(lacet), cos(lacet), 0);
        axes[2].set(axes[0]).cross(axes[1]);
        vue.set(d.camera).sub(origine);
        for (int i = 0; i < 3; i++) {
            oeilLocal[i] = vue.dot(axes[i]) / taille;
        }
    }

    /**
     * Rectangle opaque perpendiculaire à un axe du repère courant, éclairé selon sa normale ; ignoré s'il tourne le dos à la caméra.
     * Les deux autres coordonnées vont de a0 à a1 et de b0 à b1, dans l'ordre des axes.
     */
    private void face(int axe, int sens, float place, float a0, float a1, float b0, float b1, int rgb, float usure) {
        if (sens * (oeilLocal[axe] - place) <= 0) {
            return;
        }
        float jour = .7F + .48F * Math.max(0, sens * axes[axe].dot(lumiere)) - usure;
        int c = argb(melange(.06F, eclairer(rgb, jour), OR), 1);
        coin(axe, place, a0, b0, c);
        coin(axe, place, a1, b0, c);
        coin(axe, place, a1, b1, c);
        coin(axe, place, a0, b1, c);
    }

    private void coin(int axe, float place, float a, float b, int c) {
        n.set(origine).fma(taille * place, axes[axe]).fma(taille * a, axes[axe == 0 ? 1 : 0]).fma(taille * b, axes[axe == 2 ? 1 : 2]);
        d.point(n, c);
    }

    /** Le soleil se lève derrière le joueur, la lune vient le couvrir, et les étoiles s'allument dans la nuit de l'éclipse. */
    private void astres(float t) {
        float nuitee = doux(t, ETOILES - .1F, 0, ETOILES + .4F, 1, ECLAT - .1F, 1, ECLAT + .1F, 0) * (1 - .55F * lisse((t - FRAPPE) / .5F));
        if (nuitee > 0) {
            etoiles(t, nuitee);
        }
        float force = doux(t, SOLEIL - .4F, 0, SOLEIL + .1F, 1, REGARD - .4F, 1, REGARD + .1F, 0);
        if (force > 0) {
            soleil(t, force);
            lune(t, force * lisse((t - LUNE + .1F) / .3F));
        }
    }

    /** Part du soleil que la lune a couverte. */
    private static float eclipse(float t) {
        return lisse((t - LUNE - .55F) / .5F);
    }

    /** Place un astre en {@link #q} et son plan, face au joueur, dans {@link #u} et {@link #v}. */
    private void placerAstre(float ecart, float hauteur, float rayon) {
        q.set(surCiel(ecart, hauteur)).mul(78);
        n.set(q).normalize();
        u.set(n.y, -n.x, 0).normalize(rayon);
        v.set(u).cross(n).normalize(rayon);
    }

    private void soleil(float t, float force) {
        float leve = lisse((t - SOLEIL + .4F) / 1.4F);
        float noir = eclipse(t);
        placerAstre(0, Mth.lerp(leve, -8, 38), 17);
        d.debut("lueur");
        d.lueur(q.x, q.y, q.z, 62, argb(OR, (.8F - .25F * noir) * force));
        d.lueur(q.x, q.y, q.z, 30 + 2 * sin(2.3F * t), argb(BLANC_OR, .9F * noir * force));
        d.fin();
        // la couronne : de fins jets de lumière tout autour du disque noir
        d.debut("halo");
        for (int i = 0; i < NB_GLOIRE && noir > 0; i++) {
            float a = Mth.TWO_PI * (i + alea[i]) / NB_GLOIRE + .02F * t;
            float l = 1.35F + 1.5F * alea[i + 30] * (.8F + .2F * sin(1.7F * t + 9 * alea[i]));
            trait[0].set(q).fma(.97F * cos(a), u).fma(.97F * sin(a), v);
            trait[1].set(q).fma(l * cos(a), u).fma(l * sin(a), v);
            d.ruban(trait, s -> 2.6F * (1 - s) + .1F, s -> argb(melange(s, BLANC, OR), noir * force * (1 - s)));
        }
        d.fin();
        Dessin.translucide();
        d.debutCouleur();
        for (int i = 0; i < 24 && noir < 1; i++) {
            float a = Mth.TWO_PI * i / 24 + .12F * t;
            float l = i % 2 == 0 ? 2.1F : 1.6F;
            float e = i % 2 == 0 ? .11F : .08F;
            pointSymbole(1.12F * cos(a - e), 1.12F * sin(a - e), argb(0xFFE9A8, force * (1 - noir)));
            pointSymbole(1.12F * cos(a + e), 1.12F * sin(a + e), argb(0xFFE9A8, force * (1 - noir)));
            pointSymbole(l * cos(a), l * sin(a), argb(OR, .35F * force * (1 - noir)));
            pointSymbole(l * cos(a), l * sin(a), argb(OR, .35F * force * (1 - noir)));
        }
        disque(0, argb(BLANC, force), .7F, argb(0xFFF6D0, force));
        disque(.7F, argb(0xFFF6D0, force), 1, argb(0xFFC03C, force));
        disque(1, argb(0xFFC03C, force), 1.04F, argb(OR, 0));
        d.fin();
        Dessin.additif();
    }

    /** Couronne unie centrée en {@link #q}, dans le plan ({@link #u}, {@link #v}). */
    private void disque(float r0, int c0, float r1, int c1) {
        int cotes = 64;
        for (int i = 0; i < cotes; i++) {
            float a = Mth.TWO_PI * i / cotes;
            float b = Mth.TWO_PI * (i + 1) / cotes;
            pointSymbole(r0 * cos(a), r0 * sin(a), c0);
            pointSymbole(r0 * cos(b), r0 * sin(b), c0);
            pointSymbole(r1 * cos(b), r1 * sin(b), c1);
            pointSymbole(r1 * cos(a), r1 * sin(a), c1);
        }
    }

    /** Disque sombre au bord ivoire, qui glisse devant le soleil et ne laisse qu'un anneau de feu. */
    private void lune(float t, float force) {
        if (force <= 0) {
            return;
        }
        float glisse = puis(1 - lisse((t - LUNE + .1F) / 1.15F), 1.2F);
        float noir = eclipse(t);
        placerAstre(46 * glisse, 38 + 9 * glisse, 17);
        Dessin.translucide();
        d.debutCouleur();
        disque(0, argb(0x07050C, force), .9F, argb(0x0C0810, force));
        disque(.9F, argb(0x0C0810, force), .985F, argb(melange(noir, 0x6A5434, 0x140A08), force));
        disque(.985F, argb(melange(noir, 0xE2D2AE, BLANC), force), 1.02F, argb(OR_CLAIR, force));
        disque(1.02F, argb(OR_CLAIR, .9F * force * noir), 1.09F, argb(OR, 0));
        d.fin();
        Dessin.additif();
        // le diamant : dernier point de soleil au bord de la lune
        float perle = lin(t, LUNE + .75F, 0, LUNE + 1, 1, LUNE + 1.5F, 0) * force;
        if (perle > 0) {
            p.set(q).fma(-.75F, u).fma(.65F, v);
            d.debut("lueur");
            d.lueur(p.x, p.y, p.z, 24 * perle, argb(OR_CLAIR, perle));
            d.lueur(p.x, p.y, p.z, 9 * perle, argb(BLANC, perle));
            d.fin();
        }
    }

    private void etoiles(float t, float force) {
        d.debut("lueur");
        for (Grain e : etoiles) {
            float vif = force * lisse((t - ETOILES - .5F * alea[(int) (8 * e.debut)]) / .35F) * (.6F + .4F * sin(e.duree * t + e.debut));
            if (vif > 0) {
                p.set(e.place).mul(80);
                d.lueur(p.x, p.y, p.z, 2 * e.taille, argb(BLANC_OR, vif));
            }
        }
        for (int i = 0; i < OURSE.length; i++) {
            float vif = force * lisse((t - ETOILES - .07F * i) / .25F);
            p.set(surCiel(OURSE[i][0], OURSE[i][1])).mul(78);
            d.lueur(p.x, p.y, p.z, 4.6F, argb(OR, .8F * vif));
            d.lueur(p.x, p.y, p.z, 2.6F, argb(BLANC, vif));
        }
        d.fin();
        d.debut("halo");
        for (int i = 1; i <= OURSE.length; i++) {
            float k = lisse((t - ETOILES - .07F * i) / .25F);
            // la dernière étoile referme la casserole
            float[] fin = OURSE[i < OURSE.length ? i : 3];
            trait[0].set(surCiel(OURSE[i - 1][0], OURSE[i - 1][1])).mul(79);
            trait[1].set(surCiel(fin[0], fin[1])).mul(79).lerp(trait[0], 1 - k);
            d.ruban(trait, s -> .3F, s -> argb(OR_CLAIR, .8F * force * k));
        }
        d.fin();
        for (Grain e : etoiles) {
            if (e.taille > .85F) {
                scintille(e, force * (.5F + .5F * sin(e.duree * t + e.debut)));
            }
        }
    }

    /** Croix fine sur les étoiles les plus vives. */
    private void scintille(Grain e, float force) {
        q.set(e.place).mul(80);
        d.debut("halo");
        for (int k = 0; k < 2; k++) {
            Vector3f axe = k == 0 ? d.ecranX : d.ecranY;
            for (int cote = -1; cote <= 1; cote += 2) {
                trait[0].set(q);
                trait[1].set(q).fma(2.6F * cote, axe);
                d.ruban(trait, s -> .2F * (1 - s), s -> argb(BLANC_OR, force * (1 - s)));
            }
        }
        d.fin();
    }

    /** Onde de choc dorée qui balaie le sol jusqu'à l'horizon, {@code s} secondes après le choc. */
    private void onde(float s, float portee, float vive, boolean fond) {
        for (int k = 0; k < (fond ? 1 : 2); k++) {
            float x = (s - .22F * k) / 1.5F;
            if (x <= 0 || x >= 1) {
                continue;
            }
            float r = .5F + portee * puis(x, 1.2F);
            float force = lisse(x * 10) * (1 - lisse((x - .5F) / .5F)) * (k == 0 ? 1 : .6F) * vive;
            float h = 2 + 12 * x;
            d.debut("halo");
            for (int i = 0; i < COTES_ANNEAU; i++) {
                float a = Mth.TWO_PI * i / COTES_ANNEAU;
                float b = Mth.TWO_PI * (i + 1) / COTES_ANNEAU;
                p.set(r * cos(a), r * sin(a), .5F * h);
                if (!visible(p.x, p.y, p.z, 1)) {
                    continue;
                }
                int c = teinte(fond, melange(.4F, OR, BLANC), force * recul(p, 1.6F, 4));
                float large = .5F + 2.4F * x;
                // la crête au sol, puis le rideau de la première onde : la moitié claire du dégradé en bas
                d.point((r - large) * cos(a), (r - large) * sin(a), 4 * SOL, 0, .5F, c);
                d.point((r - large) * cos(b), (r - large) * sin(b), 4 * SOL, 0, .5F, c);
                d.point((r + large) * cos(b), (r + large) * sin(b), 4 * SOL, 1, .5F, c);
                d.point((r + large) * cos(a), (r + large) * sin(a), 4 * SOL, 1, .5F, c);
                if (k > 0) {
                    continue;
                }
                d.point(r * cos(a), r * sin(a), 0, .5F, .5F, c);
                d.point(r * cos(b), r * sin(b), 0, .5F, .5F, c);
                d.point(1.04F * r * cos(b), 1.04F * r * sin(b), h, 1, .5F, c);
                d.point(1.04F * r * cos(a), 1.04F * r * sin(a), h, 1, .5F, c);
            }
            d.fin();
        }
    }

    // ------------------------------------------------------------------ 4. l'autorité céleste

    private static float presenceRayon(float t) {
        return doux(t, RAYON, 0, RAYON + .25F, 1, MONDE - .1F, 1, MONDE + .9F, 0);
    }

    /** Rayon doré qui descend de la pupille jusqu'au joueur. */
    private void rayon(float t, boolean fond) {
        float force = presenceRayon(t);
        if (force <= 0) {
            return;
        }
        float descend = puis(borne((t - RAYON) / .45F), 1.8F);
        q.set(0, .25F, altitude(t) + 1);
        // l'axe du rayon : de l'œil vers le corps, prolongé jusqu'au symbole
        n.set(PLACE_OEIL).sub(q).normalize();
        for (int i = 0; i < ligne.length; i++) {
            float s = (float) i / (ligne.length - 1);
            ligne[i].set(PLACE_OEIL).lerp(q, descend * s);
        }
        d.debut("halo");
        float bout = premierePersonne ? .75F : 1;
        float choc = .9F * lin(t, FRAPPE - .1F, 0, FRAPPE, 1, FRAPPE + .8F, 0);
        d.ruban(ligne, s -> Mth.lerp(s, 5.5F, 2.6F) * (1 + choc), s -> s > bout ? teinte(fond, OR, 0) : teinte(fond, OR, .55F * force * lisse(s * 6) * lisse((1 - s) * 12)));
        d.ruban(ligne, s -> Mth.lerp(s, 2.2F, .9F) * (1 + choc), s -> s > bout ? teinte(fond, OR, 0) : teinte(fond, BLANC_OR, .6F * force * lisse(s * 6) * lisse((1 - s) * 20)));
        for (int k = 0; k < 8 && !fond; k++) {
            float a = Mth.TWO_PI * k / 8 + .5F * t;
            p.set(cos(a), .75F * sin(a), -.65F * sin(a));
            trait[0].set(PLACE_OEIL).fma(3, p);
            trait[1].set(PLACE_OEIL).lerp(q, bout * descend).fma(1.9F, p);
            float vif = force * (.3F + .25F * sin(2.1F * t + 2 * k));
            d.ruban(trait, s -> .07F, s -> argb(OR_CLAIR, vif * s));
        }
        d.fin();
        d.debut("lueur");
        for (int k = 0; k < 40 && !fond; k++) {
            float s = fract(.45F * t + alea[k % 64]);
            float a = Mth.TWO_PI * alea[(k + 17) % 64] + t;
            p.set(PLACE_OEIL).lerp(q, Math.min(s, descend)).add((3.4F - 2 * s) * cos(a), (3.4F - 2 * s) * sin(a), 0);
            d.lueur(p.x, p.y, p.z, .08F + .9F * (1 - s), argb(BLANC_OR, force * sin(Math.PI * s) * recul(p, 1.4F, 2.4F)));
        }
        d.fin();
    }

    /** Signes du ciel, de la terre, du soleil, de la lune… en orbite autour de la main levée, et sphère armillaire. */
    private void glyphes(float t) {
        float force = doux(t, GLYPHES, 0, GLYPHES + .7F, 1, MONDE, 1, MONDE + .6F, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        float ouvre = .5F + .5F * lisse((t - GLYPHES) / .9F);
        for (int passe = 0; passe < 2; passe++) {
            boolean fond = passe == 0;
            melanger(fond);
            d.debut("lueur");
            for (int i = 0; i < NB_GLYPHES; i++) {
                float vif = placerGlyphe(t, i, force, ouvre);
                d.lueur(p.x, p.y, p.z, fond ? .34F : .2F, fond ? Dessin.ombre(0x2A1500, .85F * vif) : argb(OR_PROFOND, .5F * vif));
            }
            if (!fond) {
                d.lueur(paume.x, paume.y, paume.z, .5F, argb(OR, .8F * force));
                d.lueur(paume.x, paume.y, paume.z, .2F, argb(BLANC, force));
            }
            d.fin();
            d.debut("halo");
            for (int k = 0; k < 3; k++) {
                float a = .8F * t * (k % 2 == 0 ? 1 : -1) + 2.1F * k;
                q.set(paume);
                u.set(cos(a), sin(a), 0).mul(ouvre);
                v.set(-sin(a) * .35F, cos(a) * .35F, .94F).mul(ouvre);
                anneau(.42F + .05F * k, fond ? .03F : .016F, teinte(fond, OR_CLAIR, .9F * force));
            }
            d.fin();
        }
        d.debut("runes_mille");
        for (int i = 0; i < NB_GLYPHES; i++) {
            float vif = placerGlyphe(t, i, force, ouvre);
            float a = Mth.TWO_PI * SIGNES[i] / 16;
            for (int k = 0; k < 4; k++) {
                float x = k == 0 || k == 3 ? -1 : 1;
                float y = k < 2 ? -1 : 1;
                float r = .443F + .034F * y;
                q.set(p).fma(.16F * x, d.ecranX).fma(.16F * y, d.ecranY);
                d.point(q.x, q.y, q.z, .5F + r * sin(a) + .034F * x * cos(a), .5F - r * cos(a) + .034F * x * sin(a), argb(BLANC, vif));
            }
        }
        d.fin();
    }

    /** Place un signe dans {@link #p} et renvoie son opacité. */
    private float placerGlyphe(float t, int i, float force, float ouvre) {
        float a = Mth.TWO_PI * i / NB_GLYPHES + .55F * t;
        float penche = i % 2 == 0 ? .32F : -.32F;
        float r = .86F * ouvre;
        p.set(paume).add(r * cos(a), r * sin(a), .3F + r * penche * cos(a + 1) + .05F * sin(2 * t + i));
        return force * lisse((p.distance(tete) - .35F) / .25F) * lisse((t - GLYPHES - .08F * i) / .35F) * recul(p, .9F, 1.6F);
    }

    // ------------------------------------------------------------------ 5. la création du monde

    /** Taille de la sphère : elle éclôt, puis se resserre avec la main qui se ferme. */
    private static float ampleur(float t) {
        return doux(t, MONDE, 0, MONDE + .9F, 1, POING, 1, ECLAT, .45F) * (t < ECLAT ? 1 : 0);
    }

    private void monde(float t) {
        float ampleur = ampleur(t);
        if (ampleur <= .01F) {
            return;
        }
        float r = ECHELLE_MONDE * ampleur;
        float charge = lisse((t - POING) / (ECLAT - POING));
        // de près, le contour d'une sphère dépasse le cercle tracé en son centre
        float loin = Math.max(1.3F * r, centreMonde.distance(d.camera));
        float contour = 1.02F * r * loin / Mth.sqrt(loin * loin - r * r);
        d.debut("lueur");
        d.lueur(centreMonde.x, centreMonde.y, centreMonde.z, 2.1F * r, argb(OR, .6F));
        d.fin();
        runesMonde(t, r, true);
        // un fond de ciel dans la sphère, pour détacher les montagnes
        q.set(centreMonde);
        axer(contour);
        Dessin.translucide();
        d.debutCouleur();
        disque(0, argb(0xFFF3D2, .8F), 1, argb(0xE3A84A, .85F));
        d.fin();

        origine.set(centreMonde);
        origine.z += ASSISE * r;
        taille = r;
        orienter(.42F * (t - MONDE), 0);
        RenderSystem.depthMask(true);
        d.debutCouleur();
        terrain(t);
        for (Pave pave : paves) {
            pave(pave, t);
        }
        d.fin();
        RenderSystem.depthMask(false);

        q.set(centreMonde);
        axer(contour);
        d.debutCouleur();
        disque(.62F, argb(BLANC_OR, 0), .93F, argb(OR_CLAIR, .3F));
        disque(.93F, argb(OR_CLAIR, .3F), .99F, argb(BLANC, .95F));
        disque(.99F, argb(BLANC, .95F), 1.03F, argb(OR, 0));
        d.fin();
        Dessin.additif();
        reflet(contour);
        runesMonde(t, r, false);
        lienMain(t, r, charge);
        d.debut("lueur");
        d.lueur(centreMonde.x, centreMonde.y, centreMonde.z, 1.9F * r, argb(BLANC_OR, charge));
        d.lueur(centreMonde.x, centreMonde.y, centreMonde.z, 1.2F * r, argb(BLANC, charge));
        d.fin();
    }

    /** Plan de la sphère, perpendiculaire à l'axe qui la joint à la caméra. */
    private void axer(float r) {
        n.set(d.camera).sub(centreMonde).normalize();
        u.set(d.ecranX).fma(-n.dot(d.ecranX), n).normalize();
        v.set(n).cross(u).normalize(r);
        u.mul(r);
    }

    /** Reflet en croissant sur le verre, en haut à gauche. */
    private void reflet(float r) {
        for (int i = 0; i < ligne.length; i++) {
            float a = 1.75F + 1.15F * i / (ligne.length - 1);
            ligne[i].set(centreMonde).fma(.86F * r * cos(a), d.ecranX).fma(.86F * r * sin(a), d.ecranY);
        }
        d.debut("halo");
        d.ruban(ligne, s -> .1F * r * sin(Math.PI * s), s -> argb(BLANC, .75F * sin(Math.PI * s)));
        d.fin();
    }

    /** Colonnes de terre, d'eau et de roche : seules les faces à l'air libre et tournées vers la caméra sont tracées. */
    private void terrain(float t) {
        for (int i = 0; i < CASES; i++) {
            for (int j = 0; j < CASES; j++) {
                float h = hauteurMonde(i, j, t);
                if (Float.isNaN(h)) {
                    continue;
                }
                face(2, -1, fonds[i][j], coord(i), coord(i + 1), coord(j), coord(j + 1), 0x5E5148, .1F);
                float usure = .05F * ((i * 7 + j * 13) % 3);
                face(2, 1, h, coord(i), coord(i + 1), coord(j), coord(j + 1), teintesMonde[i][j], 0);
                flanc(t, i, j, h, 0, 1, usure);
                flanc(t, i, j, h, 0, -1, usure);
                flanc(t, i, j, h, 1, 1, usure);
                flanc(t, i, j, h, 1, -1, usure);
            }
        }
    }

    /** Les plaines d'abord, du centre au bord, puis les montagnes qui poussent. */
    private float hauteurMonde(int i, int j, float t) {
        if (i < 0 || j < 0 || i >= CASES || j >= CASES) {
            return Float.NaN;
        }
        float h = hauts[i][j];
        return h > .06F ? .06F + (h - .06F) * lisse((t - MONDE - .7F - .5F * alea[(3 * i + 5 * j) % 64]) / .8F) : h;
    }

    private void flanc(float t, int i, int j, float h, int axe, int sens, float usure) {
        int i2 = i + (axe == 0 ? sens : 0);
        int j2 = j + (axe == 1 ? sens : 0);
        float bord = coord((axe == 0 ? i : j) + (sens > 0 ? 1 : 0));
        if (sens * (oeilLocal[axe] - bord) <= 0) {
            return;
        }
        float a = coord(axe == 0 ? j : i);
        float voisin = hauteurMonde(i2, j2, t);
        boolean vide = Float.isNaN(voisin);
        float bas = vide ? Math.min(h, -.12F) : voisin;
        int rgb = teintesMonde[i][j];
        if (bas < h - .001F) {
            face(axe, sens, bord, a, a + PAS_MONDE, bas, h, h > .17F ? rgb : melange(.7F, rgb, 0x7A5630), usure);
        }
        float fond = fonds[i][j];
        float haut = vide ? bas : fonds[i2][j2];
        if (fond < haut - .001F) {
            face(axe, sens, bord, a, a + PAS_MONDE, fond, haut, melange(-1.6F * fond, 0x8A6238, 0x5E5148), usure);
        }
    }

    private void pave(Pave b, float t) {
        float k = lisse((t - MONDE - .3F - b.debut) / .35F);
        if (k <= 0) {
            return;
        }
        float dx = b.demiX * k;
        float dy = b.demiY * k;
        float haut = b.z + b.haut * k;
        face(2, 1, haut, b.x - dx, b.x + dx, b.y - dy, b.y + dy, b.rgb, 0);
        face(2, -1, b.z, b.x - dx, b.x + dx, b.y - dy, b.y + dy, b.rgb, .1F);
        for (int sens = -1; sens <= 1; sens += 2) {
            face(0, sens, b.x + sens * dx, b.y - dy, b.y + dy, b.z, haut, b.rgb, 0);
            face(1, sens, b.y + sens * dy, b.x - dx, b.x + dx, b.z, haut, b.rgb, 0);
        }
    }

    /** Deux couronnes de runes inclinées autour de la sphère. */
    private void runesMonde(float t, float r, boolean arriere) {
        float force = lisse((t - MONDE - .8F) / .7F);
        if (force <= 0) {
            return;
        }
        for (int passe = 0; passe < 2; passe++) {
            boolean fond = passe == 0;
            melanger(fond);
            for (int k = 0; k < 2; k++) {
                float penche = k == 0 ? .3F : -.5F;
                float l = r * (k == 0 ? 1.5F : 1.32F) * (1.4F - .4F * force);
                q.set(centreMonde);
                u.set(cos(penche), 0, sin(penche)).mul(l);
                v.set(0, cos(.22F), sin(.22F)).mul(l);
                couronneGravee(k == 0 ? "runes_mille" : "runes_branches", (k == 0 ? .35F : -.5F) * t, .78F, force, fond, arriere ? 1 : -1);
            }
        }
        Dessin.additif();
    }

    /** Filets d'or entre la paume et la sphère : la main la porte, puis la serre. */
    private void lienMain(float t, float r, float charge) {
        if (premierePersonne) {
            return;
        }
        d.debut("halo");
        for (int k = 0; k < 6; k++) {
            float a = Mth.TWO_PI * k / 6 + .9F * t;
            q.set(centreMonde).add(.8F * r * cos(a), .5F * r, .8F * r * sin(a));
            for (int i = 0; i < ligne.length; i++) {
                float s = (float) i / (ligne.length - 1);
                ligne[i].set(paume).lerp(q, s).add(.3F * sin(Math.PI * s) * cos(a), 0, .3F * sin(Math.PI * s) * sin(a));
            }
            d.ruban(ligne, s -> .015F + .02F * charge + .012F * s, s -> argb(OR_CLAIR, (.65F + .35F * charge) * (1 - .4F * s)));
        }
        d.fin();
        d.debut("lueur");
        d.lueur(paume.x, paume.y, paume.z, .3F + .2F * charge, argb(BLANC_OR, .8F));
        d.fin();
    }

    /** Explosion de lumière dorée : éclair, onde, rayons et étincelles. */
    private void eclat(float t, float instant, Vector3f centre, float ampleur) {
        float s = t - instant;
        if (s <= -.1F || s >= 1.8F) {
            return;
        }
        q.set(centre);
        Dessin.additif();
        float eclair = lin(s, -.1F, 0, .05F, 1, 1.1F, 0);
        // sans test de profondeur : le sol couperait net ces halos verticaux
        RenderSystem.disableDepthTest();
        d.debut("lueur");
        d.lueur(q.x, q.y, q.z, ampleur * (3 + 6 * lisse(s / .3F)), argb(OR, .9F * eclair));
        d.lueur(q.x, q.y, q.z, ampleur * (1.6F + 3.6F * lisse(s / .2F)), argb(BLANC_OR, eclair));
        d.fin();
        rayonsEclat(s, ampleur);
        RenderSystem.enableDepthTest();
        d.debut("lueur");
        for (Grain g : eclats) {
            float k = (s - g.debut) / g.duree;
            if (k <= 0 || k >= 1) {
                continue;
            }
            p.set(g.place).mul(ampleur * (1 - puis(1 - k, 2.4F)) * .75F).add(q).add(0, 0, -.9F * k * k);
            d.lueur(p.x, p.y, p.z, 1.9F * g.taille * (1.3F - k), argb(g.debut < .02F ? BLANC : OR_CLAIR, (1 - k * k) * recul(p, 1.4F, 2.6F)));
        }
        d.fin();
    }

    private void rayonsEclat(float s, float ampleur) {
        float x = borne(s / .9F);
        d.debut("halo");
        for (int i = 0; i < NB_RAYONS; i++) {
            float a = Mth.TWO_PI * (i + .8F * alea[i]) / NB_RAYONS;
            float l = ampleur * (1.5F + 7 * alea[i + 32]) * (1 - puis(1 - x, 3));
            n.set(d.ecranX).mul(cos(a)).fma(sin(a), d.ecranY);
            trait[0].set(q).fma(.35F * l * x, n);
            trait[1].set(q).fma(l, n);
            d.ruban(trait, k -> .13F * ampleur * (1 - k), k -> argb(OR_CLAIR, .9F * (1 - x) * (1 - k)));
        }
        if (s > 0) {
            float r = ampleur * 9 * (1 - puis(1 - x, 2.2F));
            u.set(d.ecranX);
            v.set(d.ecranY);
            anneau(r, .12F + .4F * x, argb(BLANC_OR, .85F * puis(1 - x, 1.4F)));
        }
        d.fin();
    }

    // ------------------------------------------------------------------ 6. l'ascension

    /** Ouverture d'une couronne de pétales, de 0 à 1 : les plus larges d'abord. */
    private static float ouverture(float t, float retard) {
        return lisse((t - LOTUS - .1F - retard) / 1.1F);
    }

    private static float presenceLotus(float t) {
        return lisse((t - LOTUS) / .4F) * (1 - lisse((t - EXPLOSION - .05F) / .35F));
    }

    /** Lotus d'or géant : quatre couronnes de pétales galbés, ouvertes l'une après l'autre. */
    private void lotus(float t) {
        float force = presenceLotus(t);
        if (force <= 0) {
            return;
        }
        d.debut("lueur");
        d.plaque(p.set(0, 0, 3 * SOL), u.set(12, 0, 0), v.set(0, 12, 0), 0, 0, 1, 1, argb(OR, .7F * force * ouverture(t, 0)));
        d.fin();
        Dessin.translucide();
        RenderSystem.depthMask(true);
        d.debutCouleur();
        for (int rang = 0; rang < COURONNES.length; rang++) {
            float[] c = COURONNES[rang];
            float o = ouverture(t, c[5]);
            if (o <= 0) {
                continue;
            }
            float pente = premierePersonne ? .3F : 1;
            float base = pente * Mth.lerp(o, 78, c[3]) * Mth.DEG_TO_RAD;
            float pointe = pente * Mth.lerp(o, 112, c[4]) * Mth.DEG_TO_RAD;
            float grand = Mth.lerp(o, .3F, 1);
            for (int k = 0; k < c[0]; k++) {
                float a = Mth.TWO_PI * (k + .5F * (rang % 2)) / c[0] + .05F * (t - LOTUS);
                radial.set(cos(a), sin(a), 0);
                lateral.set(-sin(a), cos(a), 0);
                q.set(radial).mul(.7F * o).add(0, 0, .06F + .07F * rang + .02F * (k % 2));
                petale(c[1] * grand, c[2] * grand, base, pointe, rang, force);
            }
        }
        d.fin();
        RenderSystem.depthMask(false);
        Dessin.additif();
        d.debut("lueur");
        d.lueur(0, 0, .8F, 2.2F, argb(BLANC_OR, .8F * force * ouverture(t, .9F)));
        d.fin();
    }

    /** Pétale en accolade : il s'évase, se creuse, puis sa pointe se relève. */
    private void petale(float longueur, float largeur, float base, float pointe, int rang, float force) {
        int lignes = rang < 2 ? LIGNES_PETALE : LIGNES_PETALE_COURT;
        for (int i = 0; i <= lignes; i++) {
            float s = (float) i / lignes;
            float pente = Mth.lerp(puis(s, 1.6F), base, pointe);
            if (i > 0) {
                q.fma(longueur / lignes * cos(pente), radial).add(0, 0, longueur / lignes * sin(pente));
            }
            n.set(radial).mul(-sin(pente)).add(0, 0, cos(pente));
            float demi = largeur * (.22F + .78F * sin(Math.PI * Math.min(.5F, .72F * s))) * puis(1 - puis(s, 2.6F), .8F);
            for (int j = 0; j < COLONNES_PETALE.length; j++) {
                float w = COLONNES_PETALE[j][0];
                petale[i][j].set(q).fma(w * demi, lateral).fma(.42F * w * w * demi, n);
                u.set(n).fma(-.85F * w, lateral).normalize();
                float jour = (.5F + .5F * Math.abs(u.dot(lumiere))) * COLONNES_PETALE[j][1];
                // l'ombre reste dorée : du bronze au cœur jusqu'à l'or blanc des pointes
                int rgb = melange(1.1F * s, 0xF0A020, rang % 2 == 0 ? 0xFFDC80 : 0xFFF2C8);
                teintesPetale[i][j] = argb(melange(1.5F * jour - .45F, melange(s, 0x8A4C08, 0xD08A20), rgb), force);
            }
        }
        for (int i = 0; i < lignes; i++) {
            for (int j = 0; j + 1 < COLONNES_PETALE.length; j++) {
                d.point(petale[i][j], teintesPetale[i][j]);
                d.point(petale[i][j + 1], teintesPetale[i][j + 1]);
                d.point(petale[i + 1][j + 1], teintesPetale[i + 1][j + 1]);
                d.point(petale[i + 1][j], teintesPetale[i + 1][j]);
            }
        }
    }

    /** Parterre de pétales qui s'ouvrent en vagues au-delà du lotus, jusqu'à l'horizon. */
    private void parterre(float t) {
        float force = presenceLotus(t);
        if (force <= 0) {
            return;
        }
        Dessin.translucide();
        d.debutCouleur();
        for (int rang = PARTERRE.length - 1; rang >= 0; rang--) {
            float r = PARTERRE[rang][0];
            int nombre = (int) PARTERRE[rang][1];
            for (int k = 0; k < nombre; k++) {
                float o = lisse((t - LOTUS - .7F - .2F * rang - .15F * alea[(k + 9 * rang) % 64]) / .5F);
                float a = Mth.TWO_PI * (k + .5F * (rang % 2)) / nombre;
                if (o <= 0 || !visible(r * cos(a), r * sin(a), 0, 2)) {
                    continue;
                }
                radial.set(cos(a), sin(a), 0);
                lateral.set(-sin(a), cos(a), 0);
                float longueur = 4.4F * o;
                float demi = 1.1F * r * Mth.PI / nombre * o;
                q.set(radial).mul(r - .6F).add(0, 0, sol(r * cos(a), r * sin(a)) + .03F + .004F * rang);
                int creux = argb(0xB06A10, .95F * force * o);
                int milieu = argb(0xE29A28, .95F * force * o);
                int clair = argb(rang % 2 == 0 ? 0xFFD070 : 0xFFE6A8, .95F * force * o);
                int pointe = argb(BLANC_OR, .95F * force * o);
                for (int cote = -1; cote <= 1; cote += 2) {
                    pointParterre(0, 0, 0, creux);
                    pointParterre(.32F * longueur, cote * demi, .3F * o, clair);
                    pointParterre(.7F * longueur, .74F * cote * demi, .62F * o, clair);
                    pointParterre(.55F * longueur, 0, .2F * o, milieu);
                    pointParterre(.55F * longueur, 0, .2F * o, milieu);
                    pointParterre(.7F * longueur, .74F * cote * demi, .62F * o, clair);
                    pointParterre(longueur, 0, .95F * o, pointe);
                    pointParterre(longueur, 0, .95F * o, pointe);
                }
            }
        }
        d.fin();
        Dessin.additif();
    }

    private void pointParterre(float loin, float ecart, float haut, int c) {
        d.point(p.set(q).fma(loin, radial).fma(ecart, lateral).add(0, 0, haut), c);
    }

    /** Nuée de pétales qui s'élèvent en spirale autour de la colonne. */
    private void petalesVolants(float t) {
        float force = lisse((t - LOTUS - .7F) / .8F) * (1 - lisse((t - EXPLOSION) / .3F));
        if (force <= 0) {
            return;
        }
        Dessin.translucide();
        d.debutCouleur();
        for (Grain g : petales) {
            float vie = fract((t - LOTUS) / g.duree + g.debut);
            float a = (.9F + .4F * g.debut) * vie * 3;
            p.set(g.place.x * cos(a) - g.place.y * sin(a), g.place.x * sin(a) + g.place.y * cos(a), .2F + 6.5F * vie);
            float vif = force * lisse(vie * 5) * lisse((1 - vie) * 4) * recul(p, 1.6F, 3);
            if (vif <= .01F || !visible(p.x, p.y, p.z, 0)) {
                continue;
            }
            float tourne = 3 * t * (.5F + g.debut) + 20 * g.debut;
            u.set(cos(tourne), sin(tourne), .5F * sin(1.7F * tourne)).normalize(g.taille);
            v.set(-sin(tourne), cos(tourne), .8F * cos(tourne)).normalize(.5F * g.taille);
            int creux = argb(0xE39A24, vif);
            d.point(p.x - u.x, p.y - u.y, p.z - u.z, creux);
            d.point(p.x + v.x, p.y + v.y, p.z + v.z, argb(0xFFD67C, vif));
            d.point(p.x + u.x, p.y + u.y, p.z + u.z, argb(BLANC_OR, vif));
            d.point(p.x - v.x, p.y - v.y, p.z - v.z, argb(0xFFD67C, vif));
        }
        d.fin();
        Dessin.additif();
    }

    /** Colonne blanche et dorée qui enveloppe le joueur, ceinte d'anneaux qui montent. */
    private void colonne(float t, boolean fond) {
        float force = doux(t, COLONNE, 0, COLONNE + .7F, 1, EXPLOSION + .1F, 1, FIN - .3F, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        float monte = 45 * puis(borne((t - COLONNE) / .7F), 1.5F) + .5F;
        d.debut("halo");
        // juste derrière le joueur : sa silhouette reste lisible dans la lumière
        trait[0].set(0, 0, .1F).fma(-1.1F, vue.set(d.camera.x, d.camera.y, 0).normalize());
        trait[1].set(trait[0]).add(0, 0, monte);
        d.ruban(trait, s -> 2.7F, s -> teinte(fond, OR, .7F * force * (1 - .4F * s)));
        d.ruban(trait, s -> 1.5F, s -> teinte(fond, BLANC, .75F * force * (1 - .4F * s)));
        for (int k = 0; k < 14 && !fond; k++) {
            float a = Mth.TWO_PI * k / 14 + .35F * t;
            float r = 1.35F + .3F * alea[k];
            trait[0].set(r * cos(a), r * sin(a), .2F);
            trait[1].set(trait[0]).add(0, 0, Math.min(monte, 9 + 8 * alea[k + 14]));
            float vif = force * (.4F + .3F * sin(1.6F * t + 2 * k));
            int rgb = k % 2 == 0 ? BLANC : OR_CLAIR;
            d.ruban(trait, s -> .05F, s -> teinte(fond, rgb, vif * (1 - s)));
        }
        for (int k = 0; k < 3 && !fond; k++) {
            float vie = fract(.5F * (t - COLONNE) + k / 3F);
            q.set(0, 0, 7.5F * vie);
            u.set(1, 0, 0);
            v.set(0, 1, 0);
            anneau(1.75F - .3F * vie, .05F, teinte(fond, OR_CLAIR, .9F * force * sin(Math.PI * vie)));
        }
        d.fin();
    }

    private static float presenceAura(float t) {
        return doux(t, EXPLOSION + .4F, 0, FIN - .1F, 1, DUREE - .9F, .9F, DUREE - .03F, 0);
    }

    /** Aura souveraine : nimbe rayonnant derrière la tête, mandorle de flammes lentes autour du corps, cercle d'or sous les pieds. */
    private void auraFinale(float t, boolean fond) {
        float force = presenceAura(t);
        if (force <= 0 || premierePersonne) {
            return;
        }
        // tout est derrière le corps, vu de la caméra
        vue.set(d.camera.x, d.camera.y, 0).normalize();
        d.debut("lueur");
        p.set(0, 0, 1.5F).fma(-.6F, vue);
        d.plaque(p, u.set(d.ecranX).mul(1.9F), v.set(0, 0, 1.5F), 0, 0, 1, 1, teinte(fond, OR, .75F * force));
        d.fin();
        d.debut("halo");
        for (int i = 0; i < NB_FLAMMES; i++) {
            flammeAura(t, i, force, fond);
        }
        q.set(tete).add(0, 0, .02F).fma(-.42F, vue);
        u.set(d.ecranX);
        v.set(0, 0, 1);
        anneau(.7F, fond ? .11F : .065F, teinte(fond, BLANC_OR, force));
        anneau(.86F, fond ? .06F : .03F, teinte(fond, OR_CLAIR, .9F * force));
        for (int i = 0; i < 48; i++) {
            float a = Mth.TWO_PI * i / 48 + .06F * t;
            float l = i % 4 == 0 ? .7F : i % 2 == 0 ? .42F : .22F;
            float vif = force * (.8F + .2F * sin(2 * t + i));
            n.set(u).mul(cos(a)).fma(sin(a), v);
            trait[0].set(q).fma(.92F, n);
            trait[1].set(q).fma(.92F + l, n);
            d.ruban(trait, s -> (fond ? .07F : .045F) * (1 - .8F * s), s -> teinte(fond, melange(s, BLANC_OR, OR), vif * (1 - s)));
        }
        q.set(0, 0, 3 * SOL);
        v.set(0, 1, 0);
        u.set(1, 0, 0);
        anneau(1.15F + .02F * sin(1.8F * t), .06F, teinte(fond, OR_CLAIR, .9F * force));
        anneau(.9F, .025F, teinte(fond, BLANC_OR, .8F * force));
        d.fin();
        q.set(0, 0, 3.5F * SOL);
        u.set(1.9F, 0, 0);
        v.set(0, 1.9F, 0);
        couronneGravee("dao_trigrammes", .15F * t, .74F, .8F * force, fond, 0);
    }

    /** Longue flamme de lumière qui part des pieds, longe le corps et se rejoint au-dessus de la tête. */
    private void flammeAura(float t, int i, float force, boolean fond) {
        float cote = i % 2 == 0 ? 1 : -1;
        float rang = i / 2 / (NB_FLAMMES / 2F);
        float haut = 3.2F - .9F * rang + .12F * sin(1.3F * t + 2 * i);
        float large = .55F + .55F * rang;
        for (int j = 0; j < ligne.length; j++) {
            float s = (float) j / (ligne.length - 1);
            float x = cote * (large * sin(Math.PI * puis(s, .62F)) + .05F * s * sin(4 * s - 1.8F * t + i));
            ligne[j].set(0, 0, .05F + haut * s).fma(-.5F, vue).fma(x, d.ecranX);
        }
        float vif = force * (.75F + .2F * sin(1.1F * t + 1.7F * i));
        d.ruban(ligne, s -> .03F + .13F * sin(Math.PI * s), s -> teinte(fond, melange(rang, BLANC_OR, OR), vif * lisse(4 * s) * (1 - s)));
    }

    /** Lumière sur le corps lui-même : sous le rayon, dans la colonne, puis dans l'aura ; et l'or de ses yeux rouverts. */
    private void lumiereCorps(float t) {
        if (premierePersonne) {
            return;
        }
        float force = Math.max(.45F * presenceRayon(t), Math.max(doux(t, COLONNE, 0, COLONNE + .6F, .7F, EXPLOSION + .2F, .9F, FIN, 0), .32F * presenceAura(t)));
        Dessin.additif();
        // un peu en avant du corps, qui le cacherait, mais derrière les paupières
        q.set(d.camera).sub(0, 0, 1 + altitude(t)).normalize(.028F);
        int lueur = argb(OR_CLAIR, force);
        corps.silhouette(d, q, 1, true, lueur);
        corps.eclairerPaupieres(d, fermeture(t), lueur);
        float yeux = lisse((t - FIN) / .4F) * (1 - lisse((t - DUREE + .8F) / .75F));
        if (yeux <= 0) {
            return;
        }
        d.debut("lueur");
        for (int cote = -1; cote <= 1; cote += 2) {
            corps.point(d, Membre.TETE, 2 * cote, -3.5F, -4.7F, p);
            d.lueur(p.x, p.y, p.z, .13F, argb(OR, .9F * yeux));
            d.lueur(p.x, p.y, p.z, .055F, argb(BLANC, yeux));
        }
        d.fin();
    }
}
