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
import java.util.List;
import java.util.Map;
import net.ctd.ctdmod.client.vfx.Corps.Membre;
import net.ctd.ctdmod.tribulation.Transition;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector3f;

/**
 * Transition vers le royaume 9 : Grand Ascension. L'espace se courbe et se fissure autour du joueur, qui glisse dans
 * une sphère à facettes au-dessus d'un immense cercle géométrique ; une faille s'ouvre sur une autre dimension,
 * l'aspire, et une seconde faille le rend quelques blocs plus loin, à sa position réelle.
 */
final class PerceeAscension extends Percee {

    private static final int CYAN = 0x2FD8FF;
    private static final int CYAN_PALE = 0xB4F4FF;
    private static final int VIOLET = 0x9A4DFF;
    private static final int VIOLET_PALE = 0xCBA6FF;
    private static final int VIOLET_SOMBRE = 0x2A0D5E;
    private static final int VIDE = 0x04010C;
    private static final int OR = 0xFFC45A;
    /** Les textures de runes sont dorées : ces encres, ajoutées {@link #PASSES_RUNES} fois, donnent du bleu et du violet. */
    private static final int ENCRE_BLEUE = 0x1E4CFF;
    private static final int ENCRE_VIOLETTE = 0x4426FF;
    private static final int PASSES_RUNES = 3;

    private static final float DUREE = Transition.duree(9);
    private static final float CERCLE = 2.7F;
    private static final float ANNEAUX = 3.1F;
    private static final float SPHERE = 3.6F;
    private static final float BRIS = 4.1F;
    private static final float FAILLE = 5.6F;
    private static final float ASPIRATION = 7.7F;
    /** Le joueur est caché de l'entrée dans la première faille à la sortie de la seconde. */
    private static final float ENTREE = 8.15F;
    private static final float FLASH = 8.6F;
    private static final float SORTIE = 8.95F;
    private static final float FERMETURE = 10.05F;
    /** La seconde faille, réduite à un trait, claque. */
    private static final float CLAQUEMENT = 10.5F;
    private static final float POSE = 10.9F;

    /** Là où le joueur a glissé quand la première faille s'ouvre. */
    private static final Vector3f DEPART = new Vector3f(3.3F, 1.4F, 0);
    private static final Vector3f CENTRE_CERCLE = new Vector3f(1.7F, .6F, 0);
    private static final float SURVOL = .32F;
    private static final float RAYON_CERCLE = 5.8F;
    private static final float RAYON_SPHERE = 1.42F;
    private static final float RAYON_DOME = 10.5F;
    /** Rayon d'où la lentille repousse les lignes de l'espace. */
    private static final float RAYON_LENTILLE = 1.35F;

    private static final int VERTICALES = 11;
    private static final int HORIZONTALES = 7;
    private static final int POINTS_LIGNE = 16;
    private static final int NB_ONDULATIONS = 3;
    private static final int COTES_RIDE = 26;
    private static final int COTES_ONDE = 36;
    private static final int NB_FISSURES = 12;
    private static final int POINTS_FISSURE = 8;
    private static final int NB_ECLATS = 56;
    private static final int COLONNES_DOME = 9;
    private static final int RANGS_DOME = 3;
    private static final int NB_HEXAGONES = 7;
    private static final int NB_ASPIRES = 75;
    private static final int NB_JAILLIS = 72;
    private static final int NB_REMANENCES = 4;
    private static final int TRANCHES = 6;
    private static final int NB_ECLATS_AURA = 26;
    private static final int COTES_GAINE = 14;
    private static final int RANGS_GAINE = 5;

    private static final int RANGS_FAILLE = 18;
    private static final int COLONNES_FAILLE = 4;
    private static final int NB_ETOILES = 80;
    private static final int NB_BRAS = 3;
    private static final int POINTS_BRAS = 18;
    private static final int NB_DEBRIS = 7;
    private static final int NB_FILAMENTS = 12;

    /** Anneaux polygonaux : côtés, rayon, inclinaison, vitesse de rotation propre, vitesse de précession. */
    private static final float[][] ANNEAU = {{6, 1.75F, 1.15F, .8F, .45F}, {8, 2.05F, .5F, -.55F, -.6F}, {5, 2.4F, 1.45F, .5F, .35F},
        {4, 2.6F, .3F, -.4F, .5F}};

    private static final Membre[] MEMBRES = {Membre.TETE, Membre.TORSE, Membre.BRAS_DROIT, Membre.BRAS_GAUCHE, Membre.JAMBE_DROITE,
        Membre.JAMBE_GAUCHE};
    /** Volume de chaque membre, en pixels du modèle : bornes en x puis en y, demi-épaisseur. */
    private static final float[][] VOLUMES = {{-4, 4, -8, 0, 4}, {-4, 4, 0, 12, 2}, {-3, 1, -2, 10, 2}, {-1, 3, -2, 10, 2}, {-2, 2, 0, 12, 2},
        {-2, 2, 0, 12, 2}};

    private static final Map<Integer, Son> SONS = Map.of(
        4, new Son(SoundEvents.AMETHYST_BLOCK_RESONATE, .8F, .5F),
        54, new Son(SoundEvents.END_PORTAL_FRAME_FILL, .9F, .5F),
        82, new Son(SoundEvents.GLASS_BREAK, .5F, .5F),
        112, new Son(SoundEvents.END_GATEWAY_SPAWN, .6F, .6F),
        164, new Son(SoundEvents.ENDERMAN_TELEPORT, 1, .6F),
        177, new Son(SoundEvents.CHORUS_FRUIT_TELEPORT, .9F, 1.1F),
        210, new Son(SoundEvents.AMETHYST_CLUSTER_BREAK, .9F, .7F),
        222, new Son(SoundEvents.AMETHYST_BLOCK_CHIME, .8F, 1.3F));

    /** Déchirure passagère : ligne brisée {@code trace} autour de {@code centre}, ouverte de {@code debut} pendant {@code vie}. */
    private record Fissure(float debut, float vie, Vector3f centre, Vector3f[] trace, float[] largeurs) {
    }

    /** Petit losange d'espace ou de lumière ; {@code axe} : direction de départ, {@code tour} : orientation et vitesse. */
    private record Eclat(Vector3f axe, float rayon, float debut, float vie, float taille, float tour, int rgb) {
    }

    /** Morceau de l'arrière-plan : triangle du dôme, avec son glissement et son basculement. */
    private record Verre(Vector3f[] coins, float[] presence, Vector3f centre, Vector3f glissement, Vector3f axe,
        float angle, float retard, float reflet) {
    }

    private final List<Fissure> fissures = new ArrayList<>();
    /** Celle qui s'ouvre au-dessus de sa main, dans la pose finale. */
    private final Fissure petite;
    private final List<Eclat> eclats = new ArrayList<>();
    private final List<Eclat> aspires = new ArrayList<>();
    private final List<Eclat> jaillis = new ArrayList<>();
    private final List<Eclat> eclatsAura = new ArrayList<>();
    private final List<Verre> verres = new ArrayList<>();
    private final List<Vector3f> sommets = new ArrayList<>();
    private final List<int[]> facettes = new ArrayList<>();
    private final float[] reflets;
    private final Faille premiere = new Faille(new Vector3f(4.75F, -.1F, 2.05F), -.35F, .86F, 1.95F);
    private final Faille seconde = new Faille(new Vector3f(0, 1.15F, 1.85F), 0, .8F, 1.7F);

    /** Vrai pendant le passage sombre qui donne du corps aux lignes de lumière sur un fond clair. */
    private boolean contreJour;

    private final Vector3f[] verticale = points(POINTS_LIGNE);
    private final Vector3f[] coins = points(3);
    private final Vector3f[] hypercube = points(16);
    private final Vector3f milieu = new Vector3f();
    private final Vector3f lieu = new Vector3f();
    private final Vector3f p = new Vector3f();
    private final Vector3f q = new Vector3f();
    private final Vector3f u = new Vector3f();
    private final Vector3f v = new Vector3f();
    private final Vector3f vue = new Vector3f();
    private final Vector3f cote = new Vector3f();

    PerceeAscension(Player joueur, long graine) {
        super(joueur, graine);
        creerFissures();
        petite = fissure(0, 0, new Vector3f(), new Vector3f(.05F, 0, .4F));
        semerEclats();
        creerDome();
        creerSphere();
        reflets = new float[facettes.size()];
        for (int i = 0; i < reflets.length; i++) {
            reflets[i] = hasard.nextFloat();
        }
    }

    private void creerFissures() {
        for (int i = 0; i < NB_FISSURES; i++) {
            float a = Mth.TWO_PI * (i * 5 % NB_FISSURES + entre(-.25F, .25F)) / NB_FISSURES;
            float r = entre(1.7F, 2.7F);
            Vector3f centre = new Vector3f(r * cos(a), .7F * r * sin(a) + .3F, entre(.7F, 2.9F));
            if (centre.y < .4F && Math.abs(centre.x) < 1.35F) {
                // jamais devant son visage
                centre.x = Math.copySign(1.35F, centre.x);
            }
            float debut = .75F + .24F * i + entre(0, .15F);
            centre.add(p.set(DEPART).mul(glissement(debut + .6F)));
            Vector3f sens = new Vector3f(entre(-.7F, .7F), entre(-.4F, .4F), 1).normalize(entre(.45F, .85F));
            fissures.add(fissure(debut, entre(1.1F, 1.6F), centre, sens));
        }
    }

    /** Ligne brisée irrégulière le long de {@code sens} : de longs traits, et des cassures plus vives. */
    private Fissure fissure(float debut, float vie, Vector3f centre, Vector3f sens) {
        float longueur = sens.length();
        Vector3f[] trace = points(POINTS_FISSURE);
        float[] largeurs = new float[POINTS_FISSURE];
        float ecart = 0;
        for (int j = 0; j < POINTS_FISSURE; j++) {
            float k = 2F * j / (POINTS_FISSURE - 1) - 1;
            boolean bout = j == 0 || j == POINTS_FISSURE - 1;
            k += bout ? 0 : entre(-.1F, .1F);
            ecart = (j % 2 == 0 ? 1 : -1) * (hasard.nextInt(3) == 0 ? .26F : .1F) * entre(.35F, 1) * longueur;
            trace[j].set(sens).mul(k).add(ecart, .4F * ecart, 0);
            largeurs[j] = bout ? 0 : .15F * longueur * (1 - k * k) * entre(.5F, 1.3F);
        }
        return new Fissure(debut, vie, centre, trace, largeurs);
    }

    private static int teinteDEclat(int i) {
        return i % 9 == 0 ? OR : i % 3 == 0 ? VIOLET_PALE : i % 3 == 1 ? CYAN : VIOLET;
    }

    private Vector3f direction() {
        float z = entre(-1, 1);
        float a = entre(0, Mth.TWO_PI);
        float r = Mth.sqrt(1 - z * z);
        return new Vector3f(r * cos(a), r * sin(a), z);
    }

    private void semerEclats() {
        for (int i = 0; i < NB_ECLATS; i++) {
            eclats.add(new Eclat(direction(), entre(1.3F, 4.2F), entre(.5F, 2), 0, entre(.035F, .085F), entre(-3, 3), teinteDEclat(i)));
        }
        for (int i = 0; i < NB_ASPIRES; i++) {
            aspires.add(new Eclat(direction(), entre(1.8F, 4.6F), entre(FAILLE + .35F, FERMETURE - 1.75F), entre(.8F, 1.3F),
                entre(.018F, .042F), entre(1.2F, 2.6F), teinteDEclat(i)));
        }
        for (int i = 0; i < NB_JAILLIS; i++) {
            Vector3f axe = direction();
            axe.y = -Math.abs(axe.y) * .7F;
            jaillis.add(new Eclat(axe, entre(.7F, 2.6F), SORTIE + entre(-.05F, .5F), entre(.9F, 1.9F), entre(.03F, .085F),
                entre(-4, 4), teinteDEclat(i)));
        }
        for (int i = 0; i < NB_ECLATS_AURA; i++) {
            eclatsAura.add(new Eclat(direction(), entre(.55F, 1), entre(0, 3), entre(1.6F, 2.6F), entre(.028F, .062F), entre(-2, 2),
                teinteDEclat(i)));
        }
    }

    /** Pavage irrégulier de la voûte, derrière la scène et sur ses côtés : les morceaux ont leurs bords en commun. */
    private void creerDome() {
        Vector3f[][] grille = new Vector3f[COLONNES_DOME + 1][RANGS_DOME + 1];
        for (int i = 0; i <= COLONNES_DOME; i++) {
            for (int j = 0; j <= RANGS_DOME; j++) {
                float a = Mth.PI * (-.2F + 1.4F * (i + (j % 2) * .4F + entre(-.3F, .3F)) / COLONNES_DOME);
                float h = j == 0 ? -.03F : .42F * (j + entre(-.28F, .28F));
                grille[i][j] = new Vector3f(cos(a) * cos(h), sin(a) * cos(h), sin(h)).mul(RAYON_DOME).add(CENTRE_CERCLE);
            }
        }
        for (int i = 0; i < COLONNES_DOME; i++) {
            for (int j = 0; j < RANGS_DOME; j++) {
                Vector3f a = grille[i][j];
                Vector3f b = grille[i + 1][j];
                Vector3f c = grille[i + 1][j + 1];
                Vector3f e = grille[i][j + 1];
                boolean sens = hasard.nextBoolean();
                verres.add(verre(a, b, sens ? c : e));
                verres.add(verre(sens ? a : b, c, e));
            }
        }
    }

    private Verre verre(Vector3f a, Vector3f b, Vector3f c) {
        Vector3f centre = new Vector3f(a).add(b).add(c).div(3);
        Vector3f glissement = direction().mul(entre(.25F, .7F));
        return new Verre(new Vector3f[] {new Vector3f(a).sub(centre), new Vector3f(b).sub(centre), new Vector3f(c).sub(centre)},
            new float[] {presence(a), presence(b), presence(c)}, centre,
            glissement, direction(), entre(-.2F, .2F), entre(0, .5F), hasard.nextFloat());
    }

    /** Opacité d'un point du dôme, nulle sur ses deux bords. */
    private static float presence(Vector3f a) {
        return lisse(1.1F + (a.y - CENTRE_CERCLE.y) / Mth.sqrt(Mth.square(a.x - CENTRE_CERCLE.x) + Mth.square(a.y - CENTRE_CERCLE.y)) * 1.8F);
    }

    /** Icosaèdre dont chaque face est coupée en quatre. */
    private void creerSphere() {
        float o = (1 + Mth.sqrt(5)) / 2;
        for (int i = 0; i < 4; i++) {
            float a = (i & 1) == 0 ? 1 : -1;
            float b = (i & 2) == 0 ? o : -o;
            sommets.add(new Vector3f(a, b, 0).normalize());
            sommets.add(new Vector3f(0, a, b).normalize());
            sommets.add(new Vector3f(b, 0, a).normalize());
        }
        for (int i = 0; i < 12; i++) {
            for (int j = i + 1; j < 12; j++) {
                for (int k = j + 1; k < 12; k++) {
                    if (voisins(i, j) && voisins(j, k) && voisins(i, k)) {
                        int a = entreDeux(i, j);
                        int b = entreDeux(j, k);
                        int c = entreDeux(i, k);
                        facettes.add(new int[] {i, a, c});
                        facettes.add(new int[] {j, b, a});
                        facettes.add(new int[] {k, c, b});
                        facettes.add(new int[] {a, b, c});
                    }
                }
            }
        }
    }

    private boolean voisins(int i, int j) {
        return sommets.get(i).dot(sommets.get(j)) > .4F;
    }

    private int entreDeux(int i, int j) {
        Vector3f m = new Vector3f(sommets.get(i)).add(sommets.get(j)).normalize();
        for (int k = 12; k < sommets.size(); k++) {
            if (sommets.get(k).distanceSquared(m) < 1e-4F) {
                return k;
            }
        }
        sommets.add(m);
        return sommets.size() - 1;
    }

    private static Vector3f[] points(int n) {
        Vector3f[] points = new Vector3f[n];
        for (int i = 0; i < n; i++) {
            points[i] = new Vector3f();
        }
        return points;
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

    /** Suit le glissement, s'élève devant le cercle, tourne vers la faille, puis s'élargit pour montrer les deux lieux. */
    @Override
    Cadre cadre(float t) {
        float fin = finScene();
        return new Cadre(
            doux(t, 0, 0, 1.6F, -12, 3.6F, -14, 6.3F, 24, 8.3F, 28, 9.4F, 16, fin, 0),
            doux(t, 0, 8, 1.8F, 7, 3.7F, 21, 5, 19, 6.4F, 8, 8.4F, 9, fin, 7),
            doux(t, 0, 4, 1.4F, 4.6F, 2.6F, 4.7F, 3.9F, 7.4F, 5, 7, 6.4F, 5, 7.6F, 4.8F, 8.3F, 5, 8.85F, 6.4F, 9.1F, 6.3F, 10.6F, 4.3F, fin, 3.8F),
            doux(t, 0, 1.1F, 1.6F, 1.45F, 3.8F, 1.5F, 6.4F, 1.85F, 8.6F, 1.7F, 10.4F, 1.3F, fin, 1.15F));
    }

    @Override
    void viser(float t, Vector3f sortie) {
        sortie.set(doux(t, .9F, 0, 3.6F, 1.7F, 5.2F, 3, 6.4F, 4, 8.2F, 4, 8.9F, 2.2F, 9.9F, .3F, 10.6F, 0),
            doux(t, .9F, 0, 5.2F, .9F, 6.4F, .5F, 8.7F, .4F, 10.6F, 0), 0);
    }

    /** Part du chemin déjà parcourue vers {@link #DEPART}. */
    private static float glissement(float t) {
        return doux(t, .7F, 0, 5.5F, 1);
    }

    /** Glisse jusqu'à {@link #DEPART}, est entraîné vers la première faille, puis ressort de la seconde. */
    @Override
    void deplacer(float t, Vector3f sortie) {
        if (t < FLASH) {
            sortie.set(DEPART).mul(glissement(t));
            float k = puis(borne((t - ASPIRATION) / (ENTREE - ASPIRATION)), 2) * .3F;
            sortie.lerp(p.set(premiere.centre.x, premiere.centre.y, 0), k);
        } else {
            sortie.set(0, seconde.centre.y * (1 - lisse((t - SORTIE) / 1.2F)), 0);
        }
    }

    @Override
    boolean visible(float t) {
        return t < ENTREE || t >= SORTIE;
    }

    @Override
    float elevation(float t) {
        float souffle = .04F * sin(2.2F * t) * lin(t, 1, 0, 2, 1, 9.4F, 1, 10.4F, 0);
        return souffle + SURVOL * doux(t, .5F, 0, 1.9F, 1, ASPIRATION, 1, ENTREE, 1.7F, SORTIE, 1.1F, 9.6F, .7F, 10.7F, 0);
    }

    @Override
    void poser(PlayerModel<?> m, float t) {
        // L'espace lui résiste : bras écartés, tête baissée.
        poser(m, doux(t, .3F, 0, 1.4F, 1, 2.8F, 1, 3.8F, 0), .22F, -.35F, .5F, -.35F, -.5F);
        // Il comprend l'espace : tête levée, paumes ouvertes.
        poser(m, doux(t, 2.8F, 0, 4, 1, 5.4F, 1, 6.4F, 0), -.25F, -.5F, .95F, -.5F, -.95F);
        jambes(m, doux(t, .5F, 0, 2, 1, 8, 1, 9, 0), .12F, -.05F);
        // Il tend la main vers la faille.
        poser(m, doux(t, 5.7F, 0, 6.8F, 1, 9, 1, 9.4F, 0), -.05F, .25F, .3F, -1.45F, -.35F);
        // Il ressort en marchant.
        float marche = lin(t, SORTIE - .2F, 0, SORTIE, 1, 10, 1, 10.4F, 0);
        float pas = .65F * sin(6.5F * (t - SORTIE) + .9F);
        jambes(m, marche, pas, -pas);
        poser(m, marche, .1F, -.7F * pas, .1F, .7F * pas, -.1F);
        // Pose finale : une main tendue sur le côté, l'autre le long du corps.
        float pose = doux(t, 10.2F, 0, POSE + .1F, 1, 13.6F, 1, 14.4F, 0);
        poser(m, pose, 0, .12F, .16F, -.35F, -1.42F);
        m.head.yRot = Mth.lerp(pose, m.head.yRot, -.38F);
    }

    /** Rapproche la tête et les bras de la pose donnée : inclinaison de la tête, puis avancée et écart de chaque bras. */
    private static void poser(PlayerModel<?> m, float force, float tete, float dx, float dz, float gx, float gz) {
        m.head.xRot = Mth.lerp(force, m.head.xRot, tete);
        incliner(m.rightArm, force, dx, dz);
        incliner(m.leftArm, force, gx, gz);
    }

    private static void jambes(PlayerModel<?> m, float force, float droite, float gauche) {
        incliner(m.rightLeg, force, droite, .04F);
        incliner(m.leftLeg, force, gauche, -.04F);
    }

    private static void incliner(ModelPart membre, float force, float x, float z) {
        membre.xRot = Mth.lerp(force, membre.xRot, x);
        membre.zRot = Mth.lerp(force, membre.zRot, z);
    }

    @Override
    int brume(float t) {
        return argb(0x160A34, doux(t, 0, 0, 2.5F, .5F, 4.5F, .8F, 8.5F, .85F, 10.5F, .5F, 12, .3F, 14.2F, 0));
    }

    @Override
    int voile(float t) {
        return argb(CYAN, lin(t, FLASH - .1F, 0, FLASH, .2F, FLASH + .4F, 0));
    }

    @Override
    float secousse(float t) {
        float ouverture = lin(t, FAILLE, 0, FAILLE + .2F, .3F, FAILLE + 1, .06F, ASPIRATION, .1F, ENTREE, .25F, FLASH + .3F, 0);
        return Math.max(Math.max(choc(t, BRIS, .2F), ouverture), Math.max(choc(t, SORTIE - .15F, .3F), choc(t, CLAQUEMENT, .25F)));
    }

    private static float choc(float t, float debut, float force) {
        return lin(t, debut - .02F, 0, debut + .06F, force, debut + .45F, 0);
    }

    // ------------------------------------------------------------------ rendu

    @Override
    void dessiner(float t) {
        corps.point(d, Membre.TORSE, 0, 7, 0, milieu);
        premiere.preparer(t, ouvertureLongue(t, FAILLE, .5F, 8.75F, .4F), ouvertureLarge(t, FAILLE + .25F, .8F, 8.65F, .4F));
        seconde.preparer(t, ouvertureLongue(t, SORTIE - .3F, .12F, CLAQUEMENT - .05F, .14F),
            ouvertureLarge(t, SORTIE - .22F, .25F, FERMETURE, .42F));

        Dessin.translucide();
        d.debutCouleur();
        verres(t);
        d.fin();
        Dessin.additif();
        anneauxDeRunes(t);

        Dessin.absorbant();
        contreJour = true;
        d.debut("halo");
        lignes(t);
        d.fin();
        contreJour = false;
        Dessin.additif();
        d.debut("halo");
        aretesDesVerres(t);
        lignes(t);
        d.fin();

        sphere(t);
        fissures(t);
        premiere.dessiner(t);
        seconde.dessiner(t);
        corpsDeLumiere(t);
        aura(t);
        d.debutCouleur();
        eclats(t);
        d.fin();
        d.debut("halo");
        aspires(t);
        d.fin();
        main(t);
        flash(t);
    }

    private static float ouvertureLongue(float t, float debut, float montee, float fin, float chute) {
        return lisse((t - debut) / montee) * (1 - lisse((t - fin) / chute));
    }

    /** S'écarte d'un coup, dépasse un peu, puis se stabilise. */
    private static float ouvertureLarge(float t, float debut, float montee, float fin, float chute) {
        float k = (t - debut) / montee;
        return lisse(k) * (1 + .22F * lin(k, .5F, 0, 1, 1, 1.6F, 0)) * (1 - lisse((t - fin) / chute));
    }

    /** Lignes de lumière, tracées deux fois : en ombre, puis en lumière. */
    private void lignes(float t) {
        cercleGeometrique(t);
        grille(t);
        ondulations(t);
        anneauxPolygonaux(t);
        ondeFinale(t);
    }

    /** Efface ce qui passe tout près de la caméra : de 0 (collé) à 1. */
    private float recul(Vector3f a) {
        return lisse((d.camera.distance(a) - 1.2F) / .8F);
    }

    private int teinte(int rgb, float alpha) {
        if (contreJour) {
            return Dessin.ombre((rgb >> 2 & 0x3F3F3F) + (rgb >> 4 & 0x0F0F0F), .8F * alpha);
        }
        return argb(rgb, alpha);
    }

    /** Trait droit tourné vers la caméra. */
    private void trait(Vector3f a, Vector3f b, float largeur, int ca, int cb) {
        vue.set(d.camera).sub(a);
        cote.set(b).sub(a).cross(vue);
        bande(a, b, largeur, ca, cb);
    }

    /** Trait posé à plat, pour les figures du sol. */
    private void traitPlat(Vector3f a, Vector3f b, float largeur, int ca, int cb) {
        cote.set(a.y - b.y, b.x - a.x, 0);
        bande(a, b, largeur, ca, cb);
    }

    private void bande(Vector3f a, Vector3f b, float largeur, int ca, int cb) {
        if (cote.lengthSquared() < 1e-10F || (ca >>> 24 | cb >>> 24) == 0) {
            return;
        }
        cote.normalize(largeur);
        d.point(a.x - cote.x, a.y - cote.y, a.z - cote.z, 0, .5F, ca);
        d.point(b.x - cote.x, b.y - cote.y, b.z - cote.z, 0, .5F, cb);
        d.point(b.x + cote.x, b.y + cote.y, b.z + cote.z, 1, .5F, cb);
        d.point(a.x + cote.x, a.y + cote.y, a.z + cote.z, 1, .5F, ca);
    }

    /** Losange qui tourne dans l'espace, avec une moitié plus claire. */
    private void losange(Vector3f c, float taille, float tour, int rgb, float alpha) {
        float a = alpha * recul(c);
        if (a <= .004F) {
            return;
        }
        u.set(cos(tour), sin(tour), .3F * sin(1.7F * tour)).mul(.55F * taille);
        v.set(-.5F * sin(tour), .3F * cos(1.3F * tour), 1).mul(taille);
        int vif = argb(rgb, a);
        int pale = argb(rgb, .35F * a);
        d.point(c.x - v.x, c.y - v.y, c.z - v.z, pale);
        d.point(c.x + u.x, c.y + u.y, c.z + u.z, vif);
        d.point(c.x + v.x, c.y + v.y, c.z + v.z, vif);
        d.point(c.x - u.x, c.y - u.y, c.z - u.z, pale);
    }

    // ---- 1. distorsion de l'espace

    /** Quadrillage de l'espace, derrière le joueur et refermé sur les côtés, courbé autour de lui comme par une lentille. */
    private void grille(float t) {
        float force = doux(t, .15F, 0, 1.3F, 1, 2.7F, .9F, 3.7F, 0);
        if (force <= 0) {
            return;
        }
        for (int i = 0; i < VERTICALES; i++) {
            float x = -5.2F + 1.1F * i;
            ligne(t, x, .03F, 0, 5.4F / (POINTS_LIGNE - 1), i, force);
        }
        for (int j = 0; j < HORIZONTALES; j++) {
            ligne(t, -5.2F, .03F + .9F * j, 11F / (POINTS_LIGNE - 1), 0, j + .5F, force);
        }
    }

    private void ligne(float t, float x, float z, float pasX, float pasZ, float rang, float force) {
        for (int i = 0; i < POINTS_LIGNE; i++) {
            float bx = x + pasX * i;
            verticale[i].set(bx, 2 - .1F * (bx - .3F) * (bx - .3F), z + pasZ * i);
            courber(verticale[i], t, force);
        }
        float impulsion = 1.6F * fract(.38F * t + .37F * rang) - .3F;
        d.ruban(verticale, k -> .045F + .025F * lisse(1 - Math.abs(impulsion - k) * 5), k -> {
            float vif = lisse(1 - Math.abs(impulsion - k) * 5);
            Vector3f a = verticale[Math.round(k * (POINTS_LIGNE - 1))];
            float portee = 1 - lisse((a.distance(milieu) - 2.2F) / 4.5F);
            return teinte(vif > .35F ? CYAN_PALE : rang % 1 == 0 ? CYAN : VIOLET, force * portee * recul(a) * (.75F + .25F * vif));
        });
    }

    /** Écarte un point du corps du joueur, avec une onde qui s'éloigne et une torsion quand il glisse. */
    private void courber(Vector3f a, float t, float force) {
        p.set(a).sub(milieu);
        float r = Math.max(.05F, p.length());
        float lentille = RAYON_LENTILLE * force;
        float ecarte = (float) Math.cbrt(r * r * r + lentille * lentille * lentille) + .13F * force * sin(4 * r - 6 * t) * Math.min(1, 2 / r);
        float torsion = .55F * force * lin(t, .7F, 0, 2, 1) * (float) Math.exp(-r * r / 5) + .05F * sin(1.4F * t + r);
        p.mul(ecarte / r);
        a.set(p.x * cos(torsion) - p.z * sin(torsion), p.y, p.x * sin(torsion) + p.z * cos(torsion)).add(milieu);
        a.z = Math.max(a.z, .03F);
    }

    /** Rides de l'air : anneaux pâles qui s'élargissent autour de lui, chacun bordé d'un creux violet. */
    private void ondulations(float t) {
        float force = lin(t, .1F, 0, .6F, 1, 3, .8F, 4, 0);
        if (force <= 0) {
            return;
        }
        for (int i = 0; i < NB_ONDULATIONS; i++) {
            float k = fract(.42F * t + (float) i / NB_ONDULATIONS);
            float a = force * lisse(4 * k) * puis(1 - k, 1.5F);
            anneauDAir(.5F + 3 * k, .2F, CYAN_PALE, .34F * a, t);
            anneauDAir(.32F + 3 * k, .16F, VIOLET, .4F * a, t);
        }
    }

    private void anneauDAir(float r, float largeur, int rgb, float alpha, float t) {
        for (int i = 0; i < COTES_RIDE; i++) {
            pointDAir(i, r, t, p);
            pointDAir(i + 1, r, t, q);
            trait(p, q, largeur, teinte(rgb, alpha * recul(p)), teinte(rgb, alpha * recul(q)));
        }
    }

    private void pointDAir(int i, float r, float t, Vector3f sortie) {
        float a = Mth.TWO_PI * (i % COTES_RIDE) / COTES_RIDE;
        float rr = r * (1 + .05F * sin(3 * a + 2.3F * t) + .03F * sin(5 * a - 3.1F * t));
        sortie.set(d.ecranX).mul(rr * cos(a)).add(milieu);
        sortie.add(d.ecranY.x * rr * sin(a), d.ecranY.y * rr * sin(a), d.ecranY.z * rr * sin(a));
    }

    private static float ouverture(Fissure f, float t) {
        float k = (t - f.debut) / f.vie;
        return k <= 0 || k >= 1 ? 0 : lisse(k / .22F) * (1 - lisse((k - .68F) / .32F));
    }

    /** Petites déchirures : un cœur noir, bordé de cyan et de violet. */
    private void fissures(float t) {
        if (t > SPHERE + 2) {
            return;
        }
        Dessin.translucide();
        d.debutCouleur();
        for (Fissure f : fissures) {
            coeurDeFissure(f, ouverture(f, t));
        }
        d.fin();
        Dessin.additif();
        d.debut("halo");
        for (Fissure f : fissures) {
            bordsDeFissure(f, ouverture(f, t));
        }
        d.fin();
    }

    /** Bord d'une fissure au point {@code j}, du côté {@code signe}, élargi de {@code marge}. */
    private void bordDeFissure(Fissure f, int j, float signe, float ouverte, float marge, Vector3f sortie) {
        Vector3f[] trace = f.trace;
        cote.set(trace[Math.min(j + 1, trace.length - 1)]).sub(trace[Math.max(j - 1, 0)]);
        vue.set(d.camera).sub(f.centre);
        cote.cross(vue).normalize(signe * (f.largeurs[j] * ouverte + marge));
        sortie.set(trace[j]).mul(.35F + .65F * Math.min(1, 1.6F * ouverte)).add(f.centre).add(cote);
    }

    private void coeurDeFissure(Fissure f, float ouverte) {
        if (ouverte <= 0) {
            return;
        }
        int c = argb(VIDE, .97F * lisse(3 * ouverte) * recul(f.centre));
        for (int j = 0; j + 1 < f.trace.length; j++) {
            bordDeFissure(f, j, -1, ouverte, 0, p);
            d.point(p, c);
            bordDeFissure(f, j, 1, ouverte, 0, p);
            d.point(p, c);
            bordDeFissure(f, j + 1, 1, ouverte, 0, p);
            d.point(p, c);
            bordDeFissure(f, j + 1, -1, ouverte, 0, p);
            d.point(p, c);
        }
    }

    private void bordsDeFissure(Fissure f, float ouverte) {
        if (ouverte <= 0) {
            return;
        }
        float a = lisse(2.5F * ouverte) * recul(f.centre);
        for (int j = 0; j + 1 < f.trace.length; j++) {
            for (int signe = -1; signe <= 1; signe += 2) {
                bordDeFissure(f, j, signe, ouverte, .045F, u);
                bordDeFissure(f, j + 1, signe, ouverte, .045F, v);
                trait(u, v, .13F, argb(VIOLET, .75F * a), argb(VIOLET, .75F * a));
                bordDeFissure(f, j, signe, ouverte, .006F, u);
                bordDeFissure(f, j + 1, signe, ouverte, .006F, v);
                trait(u, v, .035F, argb(CYAN, a), argb(CYAN, a));
            }
        }
    }

    /** Fragments de lumière : ils flottent autour du joueur, puis sont avalés par la première faille. */
    private void eclats(float t) {
        for (Eclat e : eclats) {
            float a = lisse((t - e.debut) / .8F) * (1 - lisse((t - 7.7F) / .7F));
            if (a > 0) {
                float r = e.rayon + .12F * (t - e.debut);
                lieu.set(e.axe).mul(r).add(milieu.x + .15F * sin(e.tour + .9F * t), milieu.y, milieu.z + .4F + .2F * sin(.8F * t + 5 * e.tour));
                float k = lisse((t - FAILLE - .4F - .25F * Math.abs(e.tour)) / 1.6F);
                lieu.z = Math.max(lieu.z, .12F);
                lieu.lerp(premiere.centre, k);
                losange(lieu, e.taille * (1 - .6F * k), e.tour * (1 + .5F * t), e.rgb, .85F * a);
            }
        }
        jaillis(t);
        eclatsAura(t);
    }

    // ---- 2. compréhension de l'espace

    private static float forceCercle(float t) {
        return doux(t, CERCLE, 0, CERCLE + .9F, 1, FAILLE, .95F, 7, .6F, 8.6F, .6F, 10.4F, 0);
    }

    private static float croissance(float t, float retard) {
        return 1 - puis(1 - borne((t - CERCLE - retard) / 1.1F), 3);
    }

    private void anneauxDeRunes(float t) {
        anneauDeRunes("runes_mille", RAYON_CERCLE, .1F * t, .024F, ENCRE_BLEUE, forceCercle(t) * croissance(t, 0), t);
        anneauDeRunes("dao_rayons", 4.75F, -.14F * t, .02F, ENCRE_VIOLETTE, forceCercle(t) * croissance(t, .1F), t);
    }

    private void anneauDeRunes(String texture, float rayon, float rotation, float z, int encre, float alpha, float t) {
        if (alpha <= .004F) {
            return;
        }
        float r = rayon * (.3F + .7F * croissance(t, 0));
        lieu.set(CENTRE_CERCLE.x, CENTRE_CERCLE.y, z);
        u.set(r * cos(rotation), r * sin(rotation), 0);
        v.set(-u.y, u.x, 0);
        Dessin.absorbant();
        d.debut(texture);
        d.plaque(lieu, u, v, 0, 0, 1, 1, Dessin.ombre(encre, .85F * alpha));
        d.fin();
        Dessin.additif();
        d.debut(texture);
        for (int i = 0; i < PASSES_RUNES; i++) {
            d.plaque(lieu, u, v, 0, 0, 1, 1, argb(encre, alpha));
        }
        d.fin();
    }

    /** Dodécagone, puits d'hexagones emboîtés et, au centre, un hypercube filaire qui tourne dans ses quatre dimensions. */
    private void cercleGeometrique(float t) {
        float force = forceCercle(t);
        if (force <= 0) {
            return;
        }
        polygone(12, 4.55F * croissance(t, .15F), -.1F * t, .055F, OR, .7F * force);
        for (int i = 0; i < NB_HEXAGONES; i++) {
            float r = 4.4F * (float) Math.pow(.905F, i) * croissance(t, .2F + .06F * i);
            polygone(6, r, -.1F * t + .13F * i * (1 + .4F * sin(.7F * t)), .045F, i % 2 == 0 ? CYAN : VIOLET, (.95F - .06F * i) * force);
        }
        hypercube(t, force);
    }

    private void polygone(int cotes, float r, float rotation, float largeur, int rgb, float alpha) {
        int c = teinte(rgb, alpha);
        for (int i = 0; i < cotes; i++) {
            sommetAuSol(r, rotation + Mth.TWO_PI * i / cotes, p);
            sommetAuSol(r, rotation + Mth.TWO_PI * (i + 1) / cotes, q);
            traitPlat(p, q, largeur, c, c);
        }
    }

    private static void sommetAuSol(float r, float a, Vector3f sortie) {
        sortie.set(CENTRE_CERCLE.x + r * cos(a), CENTRE_CERCLE.y + r * sin(a), .03F);
    }

    private void hypercube(float t, float force) {
        float ouvert = croissance(t, .5F);
        for (int i = 0; i < 16; i++) {
            float x = (i & 1) * 2 - 1;
            float y = (i & 2) - 1;
            float z = (i & 4) / 2F - 1;
            float w = (i & 8) / 4F - 1;
            float a = .55F * t;
            float x1 = x * cos(a) - w * sin(a);
            float w1 = x * sin(a) + w * cos(a);
            float b = .4F * t;
            float y1 = y * cos(b) - z * sin(b);
            float z1 = y * sin(b) + z * cos(b);
            float proche = 1 / (2.9F - w1) * 3.4F / (4 - z1);
            hypercube[i].set(CENTRE_CERCLE.x + 2.1F * ouvert * x1 * proche, CENTRE_CERCLE.y + 2.1F * ouvert * y1 * proche, .035F);
        }
        for (int i = 0; i < 16; i++) {
            for (int axe = 1; axe < 16; axe <<= 1) {
                if ((i & axe) == 0) {
                    int c = teinte(axe == 8 ? VIOLET : CYAN_PALE, .95F * force * ouvert);
                    traitPlat(hypercube[i], hypercube[i | axe], .05F, c, c);
                }
            }
        }
    }

    /** Anneaux géométriques : polygones doubles qui tournent autour de lui, chacun sur son axe. */
    private void anneauxPolygonaux(float t) {
        if (premierePersonne) {
            return;
        }
        for (int i = 0; i < ANNEAU.length; i++) {
            float[] a = ANNEAU[i];
            float ouvert = 1 - puis(1 - borne((t - ANNEAUX - .25F * i) / .9F), 3);
            float force = ouvert * (1 - lisse((t - ASPIRATION + .1F) / .5F));
            if (force > 0) {
                float r = a[1] * (.4F + .6F * ouvert) * (1 - .7F * lisse((t - ASPIRATION) / .5F));
                anneauPolygonal((int) a[0], r, a[2], a[3] * t, a[4] * t + 1.6F * i, i % 2 == 0 ? CYAN : VIOLET, force);
            }
        }
    }

    private void anneauPolygonal(int cotes, float r, float inclinaison, float rotation, float precession, int rgb, float force) {
        // axes du plan : l'un reste horizontal, l'autre est incliné
        u.set(cos(precession), sin(precession), 0);
        v.set(-sin(precession) * cos(inclinaison), cos(precession) * cos(inclinaison), sin(inclinaison));
        for (int i = 0; i < cotes; i++) {
            float a0 = rotation + Mth.TWO_PI * i / cotes;
            float a1 = rotation + Mth.TWO_PI * (i + 1) / cotes;
            coteDAnneau(a0, a1, r, .05F, rgb, force);
            coteDAnneau(a0, a1, .91F * r, .022F, CYAN_PALE, .7F * force);
            surAnneau(a0, .91F * r, p);
            surAnneau(a0, 1.09F * r, q);
            trait(p, q, .045F, teinte(OR, .9F * force * recul(p)), teinte(OR, .2F * force * recul(q)));
        }
    }

    private void coteDAnneau(float a0, float a1, float r, float largeur, int rgb, float alpha) {
        surAnneau(a0, r, p);
        surAnneau(a1, r, q);
        trait(p, q, largeur, teinte(rgb, alpha * recul(p)), teinte(rgb, alpha * recul(q)));
    }

    private void surAnneau(float a, float r, Vector3f sortie) {
        sortie.set(u).mul(r * cos(a)).add(milieu);
        sortie.add(v.x * r * sin(a), v.y * r * sin(a), v.z * r * sin(a));
    }

    /** Sphère translucide à facettes ; elle se défait vers la faille, facette par facette. */
    private void sphere(float t) {
        float force = lisse((t - SPHERE) / 1.2F) * (1 - lisse((t - ASPIRATION - .1F) / .65F));
        if (force <= 0 || premierePersonne) {
            return;
        }
        Dessin.translucide();
        d.debutCouleur();
        for (int i = 0; i < facettes.size(); i++) {
            float fond = facette(i, t);
            int c = argb(reflets[i] > .5F ? 0x5E2BD0 : 0x1F8FD8, force * (.07F + .3F * fond));
            triangle(c, c, c);
        }
        d.fin();
        Dessin.additif();
        d.debut("halo");
        for (int i = 0; i < facettes.size(); i++) {
            float a = force * (.12F + .6F * facette(i, t)) * recul(coins[0]);
            int c = argb(reflets[i] > .5F ? VIOLET : CYAN, a);
            trait(coins[0], coins[1], .022F, c, c);
            trait(coins[1], coins[2], .022F, c, c);
        }
        d.fin();
    }

    /** Place les {@link #coins} d'une facette ; rend son éclat, plus fort sur les contours et quand un reflet passe. */
    private float facette(int i, float t) {
        int[] f = facettes.get(i);
        float ouvert = 1 - puis(1 - borne((t - SPHERE) / .9F), 3);
        float k = puis(borne((t - ASPIRATION - .25F * reflets[i]) / .55F), 2);
        float a = .25F * t;
        for (int j = 0; j < 3; j++) {
            Vector3f s = sommets.get(f[j]);
            coins[j].set(s.x * cos(a) - s.y * sin(a), s.x * sin(a) + s.y * cos(a), s.z).mul(RAYON_SPHERE * (.6F + .4F * ouvert)).add(milieu);
            coins[j].z = Math.max(coins[j].z, .02F);
        }
        p.set(coins[0]).add(coins[1]).add(coins[2]).div(3);
        vue.set(d.camera).sub(p).normalize();
        float face = Math.abs(vue.dot(q.set(p).sub(milieu).normalize()));
        for (Vector3f coin : coins) {
            coin.lerp(premiere.centre, k);
        }
        float reflet = lisse(1 - 9 * Math.abs(fract(.35F * t + reflets[i]) - .5F));
        return Math.min(1, puis(1 - face, 1.6F) + .4F * reflet);
    }

    private void triangle(int a, int b, int c) {
        d.point(coins[0], a);
        d.point(coins[1], b);
        d.point(coins[2], c);
        d.point(coins[2], c);
    }

    private static float forceVerres(float t) {
        return doux(t, BRIS - .35F, 0, BRIS + .1F, 1, FAILLE, .85F, 9.6F, .75F, 10.1F, .9F, 10.8F, 0);
    }

    /** L'arrière-plan se brise comme un miroir : ses morceaux se décalent à peine, puis se recollent. */
    private void verres(float t) {
        float force = forceVerres(t);
        if (force <= 0) {
            return;
        }
        for (Verre m : verres) {
            placer(m, t);
            float reflet = fract(m.reflet + .06F * t);
            float eclat = .5F + .5F * sin(Mth.TWO_PI * reflet);
            float fonce = force * (.2F + .3F * m.reflet);
            triangle(argb(VIOLET_SOMBRE, fonce * m.presence[0] * recul(coins[0])),
                argb(m.reflet > .5F ? 0x7A5BE8 : 0x3FA8E0, force * (.08F + .22F * eclat) * m.presence[1] * recul(coins[1])),
                argb(VIOLET_SOMBRE, fonce * m.presence[2] * recul(coins[2])));
        }
    }

    private void aretesDesVerres(float t) {
        float force = forceVerres(t);
        if (force <= 0) {
            return;
        }
        for (Verre m : verres) {
            placer(m, t);
            int teinte = m.reflet > .5F ? VIOLET_PALE : CYAN;
            int c0 = argb(teinte, .55F * force * m.presence[0] * recul(coins[0]));
            int c1 = argb(CYAN_PALE, .8F * force * m.presence[1] * recul(coins[1]));
            int c2 = argb(teinte, .55F * force * m.presence[2] * recul(coins[2]));
            trait(coins[0], coins[1], .045F, c0, c1);
            trait(coins[1], coins[2], .045F, c1, c2);
            trait(coins[2], coins[0], .045F, c2, c0);
        }
    }

    private void placer(Verre m, float t) {
        float k = doux(t, BRIS + .4F * m.retard, 0, BRIS + .5F + .4F * m.retard, .7F, 8.6F, 1, 9.2F + m.retard, .8F, 9.8F + .4F * m.retard, 0);
        for (int i = 0; i < 3; i++) {
            coins[i].set(m.coins[i]).rotateAxis(m.angle * k, m.axe.x, m.axe.y, m.axe.z).add(m.centre)
                .add(m.glissement.x * k, m.glissement.y * k, m.glissement.z * k);
        }
    }

    // ---- 3. faille dimensionnelle

    /**
     * Grande déchirure verticale en amande, ouverte sur un vide profond. Ce qui est derrière elle est projeté sur son
     * plan depuis la caméra : la profondeur se voit sous tous les angles, sans rien déborder.
     */
    private final class Faille {

        final Vector3f centre;
        private final float orientation;
        private final float largeur;
        private final float hauteur;
        private final float[] dents = new float[2 * RANGS_FAILLE + 2];
        private final float[][] etoiles = new float[NB_ETOILES][];
        private final float[][] debris = new float[NB_DEBRIS][];
        private final Vector3f[] bordDroit = points(RANGS_FAILLE + 1);
        private final Vector3f[] bordGauche = points(RANGS_FAILLE + 1);
        private final float[] droite = new float[RANGS_FAILLE + 1];
        private final float[] gauche = new float[RANGS_FAILLE + 1];
        private final Vector3f[] bras = points(POINTS_BRAS);
        private final float[] presence = new float[POINTS_BRAS];
        /** Axe horizontal de son plan, puis sa normale du côté de la caméra. */
        private final Vector3f axe = new Vector3f();
        private final Vector3f normale = new Vector3f();
        private final Vector3f a = new Vector3f();
        private final Vector3f b = new Vector3f();
        private float longue;
        private float large;
        private float camX;
        private float camZ;
        private float camD;

        Faille(Vector3f centre, float orientation, float largeur, float hauteur) {
            this.centre = centre;
            this.orientation = orientation;
            this.largeur = largeur;
            this.hauteur = hauteur;
            for (int i = 0; i < dents.length; i++) {
                // surtout de petites cassures, parfois une grande entaille
                dents[i] = i % 4 == hasard.nextInt(2) ? entre(.12F, .3F) : entre(-.09F, .06F);
            }
            for (int i = 0; i < NB_ETOILES; i++) {
                float profondeur = .6F + 11 * puis(hasard.nextFloat(), 1.5F);
                float champ = 1 + profondeur / 5.5F;
                etoiles[i] = new float[] {1.7F * largeur * champ * entre(-1, 1), hauteur * champ * entre(-1, 1), profondeur,
                    entre(.018F, .04F), entre(0, 6)};
            }
            for (int i = 0; i < NB_DEBRIS; i++) {
                debris[i] = new float[] {entre(.5F, 1.3F), Mth.TWO_PI * i / NB_DEBRIS + entre(-.3F, .3F), entre(1, 3), entre(.1F, .22F),
                    entre(-2, 2)};
            }
        }

        /** Oriente la faille, un peu tournée vers qui la regarde, et trace ses bords. */
        void preparer(float t, float longue, float large) {
            this.longue = longue;
            this.large = large;
            vue.set(d.camera).sub(centre);
            float versCamera = (float) Math.atan2(vue.x, -vue.y);
            float angle = orientation + .42F * sin(2 * (versCamera - orientation));
            normale.set(sin(angle), -cos(angle), 0);
            if (normale.dot(vue) < 0) {
                normale.negate();
            }
            axe.set(-normale.y, normale.x, 0);
            camX = vue.dot(axe);
            camZ = vue.z;
            camD = Math.max(.6F, vue.dot(normale));
            for (int i = 0; i <= RANGS_FAILLE; i++) {
                float s = 2F * i / RANGS_FAILLE - 1;
                float w = largeur * large * puis(1 - s * s, 1.15F);
                float courbure = .16F * sin(2.6F * s + centre.x) * (1 - s * s) + .05F * sin(9 * s) * (1 - s * s);
                float vie = .035F * sin(4.1F * t + 1.9F * i);
                float dechirure = (.25F + .75F * Math.min(1, large)) * lisse(6 * (1 - Math.abs(s)));
                droite[i] = courbure + w + (dents[i] + vie) * dechirure * Math.min(1, 2.5F * large);
                gauche[i] = courbure - w * .9F - (dents[i + RANGS_FAILLE + 1] - vie) * dechirure * Math.min(1, 2.5F * large);
                sur(droite[i], z(i), bordDroit[i]);
                sur(gauche[i], z(i), bordGauche[i]);
            }
        }

        private float z(int i) {
            return hauteur * longue * (2F * i / RANGS_FAILLE - 1);
        }

        private Vector3f sur(float x, float z, Vector3f sortie) {
            return sortie.set(axe).mul(x).add(centre).add(0, 0, z);
        }

        /** Projette sur la faille un point situé à {@code profondeur} derrière elle ; rend sa présence, nulle hors des bords. */
        private float percer(float x, float z, float profondeur, Vector3f sortie) {
            float k = camD / (camD + profondeur);
            float px = camX + (x - camX) * k;
            float pz = camZ + (z - camZ) * k;
            sur(px, pz, sortie);
            float rang = (pz / (hauteur * longue) + 1) * RANGS_FAILLE / 2;
            if (rang <= 0 || rang >= RANGS_FAILLE) {
                return 0;
            }
            int i = (int) rang;
            float g = Mth.lerp(rang - i, gauche[i], gauche[i + 1]);
            float r = Mth.lerp(rang - i, droite[i], droite[i + 1]);
            return lisse((px - g - .02F) / .14F) * lisse((r - px - .02F) / .14F);
        }

        void dessiner(float t) {
            if (longue <= .01F) {
                return;
            }
            Dessin.translucide();
            d.debutCouleur();
            halo(VIOLET_SOMBRE, .75F, .75F);
            vide();
            d.fin();
            Dessin.additif();
            d.debut("bruit");
            nebuleuse(5, .11F, .02F * t, 0x6A2CFF, .5F);
            d.fin();
            d.debut("energie");
            nebuleuse(2.2F, .13F, -.03F * t, 0x3A1E9C, .55F);
            d.fin();
            d.debutCouleur();
            halo(VIOLET, .5F, .6F);
            etoiles(t);
            debris(t);
            d.fin();
            d.debut("halo");
            for (int i = 0; i < NB_BRAS; i++) {
                bras(i, t);
            }
            bords();
            filaments(t);
            d.fin();
            coeur();
        }

        /** Bande qui s'étend autour de l'ouverture et s'y éteint. */
        private void halo(int rgb, float etendue, float alpha) {
            float e = etendue * (.35F + .65F * Math.min(1, large));
            int c = argb(rgb, alpha * longue);
            int bout = argb(rgb, 0);
            for (int i = 0; i < RANGS_FAILLE; i++) {
                bandeDeHalo(bordDroit, droite, i, e, c, bout);
                bandeDeHalo(bordGauche, gauche, i, -e, c, bout);
            }
        }

        private void bandeDeHalo(Vector3f[] bord, float[] xs, int i, float e, int c, int bout) {
            d.point(bord[i], c);
            d.point(bord[i + 1], c);
            d.point(auDehors(xs, i + 1, e), bout);
            d.point(auDehors(xs, i, e), bout);
        }

        private Vector3f auDehors(float[] xs, int i, float e) {
            float s = 2F * i / RANGS_FAILLE - 1;
            return sur(xs[i] + e * Mth.sqrt(1 - .96F * s * s), z(i) + .7F * Math.abs(e) * s * Math.abs(s), a);
        }

        private float x(int i, int j) {
            return Mth.lerp((float) j / COLONNES_FAILLE, gauche[i], droite[i]);
        }

        private void vide() {
            for (int i = 0; i < RANGS_FAILLE; i++) {
                for (int j = 0; j < COLONNES_FAILLE; j++) {
                    d.point(sur(x(i, j), z(i), a), teinteDuVide(j));
                    d.point(sur(x(i, j + 1), z(i), a), teinteDuVide(j + 1));
                    d.point(sur(x(i + 1, j + 1), z(i + 1), a), teinteDuVide(j + 1));
                    d.point(sur(x(i + 1, j), z(i + 1), a), teinteDuVide(j));
                }
            }
        }

        private static int teinteDuVide(int j) {
            return argb(j == 0 || j == COLONNES_FAILLE ? 0x12053A : VIDE, .98F);
        }

        /** Brume de l'autre dimension, lue à la profondeur donnée : elle glisse derrière les bords quand la caméra bouge. */
        private void nebuleuse(float profondeur, float echelle, float defile, int rgb, float alpha) {
            for (int i = 0; i < RANGS_FAILLE; i++) {
                for (int j = 0; j < COLONNES_FAILLE; j++) {
                    pointDeBrume(i, j, profondeur, echelle, defile, rgb, alpha);
                    pointDeBrume(i, j + 1, profondeur, echelle, defile, rgb, alpha);
                    pointDeBrume(i + 1, j + 1, profondeur, echelle, defile, rgb, alpha);
                    pointDeBrume(i + 1, j, profondeur, echelle, defile, rgb, alpha);
                }
            }
        }

        private void pointDeBrume(int i, int j, float profondeur, float echelle, float defile, int rgb, float alpha) {
            float x = x(i, j);
            float z = z(i);
            sur(x, z, a);
            float bord = Math.abs(2F * j / COLONNES_FAILLE - 1);
            d.point(a.x, a.y, a.z, .5F + echelle * (x + (x - camX) * profondeur / camD) + defile,
                .5F - echelle * (z + (z - camZ) * profondeur / camD), argb(rgb, alpha * longue * (.45F + .55F * bord)));
        }

        private void etoiles(float t) {
            for (float[] e : etoiles) {
                float presente = percer(e[0], e[1], e[2], a);
                if (presente > 0) {
                    float scintille = .65F + .35F * sin(2.5F * t + e[4]);
                    d.pixel(a.x, a.y, a.z, e[3], 1, argb(e[4] < 2 ? CYAN_PALE : e[4] < 4 ? VIOLET_PALE : 0xFFFFFF, presente * scintille));
                }
            }
        }

        /** Morceaux d'un autre monde, qui tournent lentement dans la profondeur. */
        private void debris(float t) {
            for (float[] e : debris) {
                float r = e[0] * (1 + e[2] / 5);
                float x = r * cos(e[1] + .25F * t);
                float z = 1.5F * r * sin(e[1] + .25F * t);
                float tour = e[4] * t;
                int fonce = argb(0x4A2AA8, .9F * percer(x, z, e[2], a));
                int clair = argb(CYAN, .8F * percer(x, z, e[2], a));
                float dx = e[3] * cos(tour);
                float dz = e[3] * sin(tour);
                for (int i = 0; i < 4; i++) {
                    float cx = i == 0 ? dx : i == 1 ? -.5F * dz : i == 2 ? -dx : .5F * dz;
                    float cz = i == 0 ? dz : i == 1 ? .5F * dx : i == 2 ? -dz : -.5F * dx;
                    percer(x + cx, z + 1.3F * cz, e[2], a);
                    d.point(a, i < 2 ? clair : fonce);
                }
            }
        }

        /** Bras d'une spirale qui s'enfonce : large au bord, serrée au fond. */
        private void bras(int rang, float t) {
            for (int i = 0; i < POINTS_BRAS; i++) {
                float k = i / (POINTS_BRAS - 1F);
                float r = 2.1F * puis(1 - k, 1.25F) + .04F;
                float angle = Mth.TWO_PI * rang / NB_BRAS + 6.5F * k + .8F * t;
                presence[i] = percer(r * cos(angle), 1.35F * r * sin(angle), .3F + 5 * k, bras[i]);
            }
            d.ruban(bras, k -> .17F - .12F * k, k -> argb(k > .6F ? CYAN_PALE : rang == 0 ? CYAN : VIOLET,
                presence[Math.round(k * (POINTS_BRAS - 1))] * longue * (.35F + .5F * k)));
        }

        /** Liseré cyan, vif et déchiqueté. */
        private void bords() {
            for (Vector3f[] bord : List.of(bordDroit, bordGauche)) {
                d.ruban(bord, k -> .16F, k -> argb(CYAN, .55F * longue));
                d.ruban(bord, k -> .045F, k -> argb(CYAN_PALE, longue));
            }
        }

        /** Langues d'énergie cyan qui s'échappent des bords, dans toutes les directions. */
        private void filaments(float t) {
            for (int i = 0; i < NB_FILAMENTS; i++) {
                float k = fract(.55F * t + .381F * i);
                float force = lisse(4 * k) * (1 - lisse(1.6F * k - .6F)) * Math.min(1, large) * longue;
                boolean aDroite = i % 2 == 0;
                int rang = 2 + (i * 7 + (aDroite ? 0 : 3)) % (RANGS_FAILLE - 3);
                a.set(aDroite ? bordDroit[rang] : bordGauche[rang]);
                float signe = aDroite ? 1 : -1;
                float hors = .3F * sin(2.4F * i);
                for (int j = 0; j < 4; j++) {
                    float pas = .17F * (.5F + k);
                    float zig = .12F * sin(5.3F * i + 2.6F * j + 3 * t);
                    b.set(a).add(axe.x * signe * pas + normale.x * hors * pas, axe.y * signe * pas + normale.y * hors * pas,
                        zig + .05F * (rang - RANGS_FAILLE / 2F) * pas);
                    trait(a, b, .05F - .01F * j, argb(j < 2 ? CYAN_PALE : CYAN, force * (1 - j / 4F)),
                        argb(j < 1 ? CYAN_PALE : VIOLET, force * (1 - (j + 1) / 4F)));
                    a.set(b);
                }
            }
        }

        /** Lumière au fond de la spirale. */
        private void coeur() {
            float presente = percer(0, 0, 5.3F, a) * longue * Math.min(1, large);
            d.debut("lueur");
            d.lueur(a.x, a.y, a.z, .55F, argb(VIOLET, .7F * presente));
            d.lueur(a.x, a.y, a.z, .2F, argb(CYAN_PALE, .9F * presente));
            d.fin();
        }
    }

    /** Traits de lumière qui tournoient vers le centre de la première faille. */
    private void aspires(float t) {
        for (Eclat e : aspires) {
            float k = (t - e.debut) / e.vie;
            if (k > 0 && k < 1.12F) {
                surSpirale(e, Math.min(k, 1), u);
                surSpirale(e, borne(k - .12F), v);
                float a = lisse(5 * k) * (1 - lisse((k - .85F) / .27F)) * recul(u);
                trait(u, v, e.taille, argb(e.rgb, a), argb(e.rgb, 0));
            }
        }
    }

    private void surSpirale(Eclat e, float k, Vector3f sortie) {
        float r = e.rayon * (1 - puis(k, 1.8F));
        float a = e.tour * k * k;
        sortie.set(e.axe).mul(r);
        sortie.set(sortie.x * cos(a) - sortie.z * sin(a), sortie.y, sortie.x * sin(a) + sortie.z * cos(a)).add(premiere.centre);
        sortie.z = Math.max(sortie.z, .05F);
    }

    // ---- 4. passage

    /** Silhouettes du joueur : contour spatial, corps étiré vers la faille, puis images rémanentes à la sortie. */
    private void corpsDeLumiere(float t) {
        if (premierePersonne) {
            return;
        }
        float contour = lin(t, SPHERE, 0, SPHERE + 1, .28F, ASPIRATION, .3F, ENTREE, 1, ENTREE + .01F, 0, SORTIE - .01F, 0, SORTIE, 1,
            SORTIE + .7F, .35F, 10.8F, .22F, 13, .2F, 14.3F, 0);
        float eclairage = lin(t, .5F, 0, 2, .28F, ENTREE, .28F, ENTREE + .01F, 0, SORTIE - .01F, 0, SORTIE, .3F, 13, .28F, 14.3F, 0);
        deplacer(t, lieu);
        float echelle = 1.03F;
        lieu.set((1 - echelle) * lieu.x, (1 - echelle) * lieu.y, (1 - echelle) * (elevation(t) + .9F));
        corps.silhouette(d, lieu, echelle, true, argb(0xFFFFFF, eclairage));
        corps.silhouette(d, lieu, echelle, false, argb(CYAN, contour));
        etirement(t);
        remanences(t);
    }

    /** Silhouette dont les pieds sont posés en {@code pieds}. */
    private void silhouetteEn(Vector3f pieds, float t, int couleur) {
        deplacer(t, q);
        q.z = elevation(t);
        corps.silhouette(d, new Vector3f(pieds).sub(q), 1, false, couleur);
    }

    /** Son corps se file jusqu'au centre de la faille : chaque point part d'autant plus tôt qu'il en est proche. */
    private void etirement(float t) {
        if (t < ENTREE || t >= FLASH) {
            return;
        }
        float avance = (t - ENTREE) / (FLASH - ENTREE);
        Dessin.translucide();
        d.debutCouleur();
        for (int i = 0; i < MEMBRES.length; i++) {
            float[] b = VOLUMES[i];
            // du dos vers l'avant, que montre la caméra
            for (int face : new int[] {2, 3, 1, 0}) {
                int rgb = face == 0 ? CYAN_PALE : face == 2 ? VIOLET : CYAN;
                for (int j = 0; j < TRANCHES; j++) {
                    float haut = Mth.lerp((float) j / TRANCHES, b[2], b[3]);
                    float bas = Mth.lerp((j + 1F) / TRANCHES, b[2], b[3]);
                    pointFile(MEMBRES[i], b, face, haut, avance, rgb);
                    pointFile(MEMBRES[i], b, face + 1, haut, avance, rgb);
                    pointFile(MEMBRES[i], b, face + 1, bas, avance, rgb);
                    pointFile(MEMBRES[i], b, face, bas, avance, rgb);
                }
            }
        }
        d.fin();
        Dessin.additif();
    }

    /** Coin {@code coin} de la coupe d'un membre à la hauteur {@code y}, filé vers la faille. */
    private void pointFile(Membre membre, float[] volume, int coin, float y, float avance, int rgb) {
        float x = coin % 4 == 0 || coin % 4 == 3 ? volume[0] : volume[1];
        float z = coin % 4 < 2 ? -volume[4] : volume[4];
        corps.point(d, membre, x, y, z, p);
        float loin = borne((p.distance(premiere.centre) - .4F) / 1.6F);
        float k = puis(borne(2.1F * avance - 1.1F * loin), 1.8F);
        p.lerp(premiere.centre, k);
        d.point(p, argb(rgb, .85F * (1 - lisse((k - .85F) / .15F))));
    }

    private void remanences(float t) {
        float force = lin(t, SORTIE, 0, SORTIE + .15F, 1, 9.8F, .8F, 10.5F, 0);
        if (force <= 0) {
            return;
        }
        for (int i = 1; i <= NB_REMANENCES; i++) {
            float avant = t - .16F * i;
            float naissance = lisse((avant - SORTIE) / .15F);
            deplacer(Math.max(avant, SORTIE), lieu);
            float cotes = (i % 2 == 0 ? 1 : -1) * (.24F + .14F * i) * lisse((t - SORTIE) / .8F);
            lieu.add(cotes, .06F * i, elevation(Math.max(avant, SORTIE)));
            silhouetteEn(lieu, t, argb(i % 2 == 0 ? CYAN : VIOLET, force * naissance * (.8F - .13F * i)));
        }
    }

    /** Particules dimensionnelles qui sortent avec lui et flottent autour de son corps. */
    private void jaillis(float t) {
        for (Eclat e : jaillis) {
            float k = (t - e.debut) / e.vie;
            if (k > 0 && k < 1) {
                float r = e.rayon * (1 - puis(1 - k, 3));
                float a = .5F * e.tour * k;
                lieu.set(e.axe.x * cos(a) - e.axe.z * sin(a), e.axe.y, e.axe.x * sin(a) + e.axe.z * cos(a)).mul(r);
                lieu.add(0, Mth.lerp(lisse(2 * k), seconde.centre.y, .1F), 1.3F);
                lieu.z = Math.max(lieu.z, .08F);
                losange(lieu, e.taille, e.tour * t, e.rgb, lisse(8 * k) * (1 - lisse((k - .5F) / .5F)));
            }
        }
    }

    /** Éclair cyan au centre de la faille qui l'avale, puis à celle qui le rend. */
    private void flash(float t) {
        eclair(premiere.centre, lin(t, FLASH - .2F, 0, FLASH - .02F, 1, FLASH + .5F, 0), 3.4F);
        eclair(seconde.centre, lin(t, SORTIE - .2F, 0, SORTIE - .02F, .75F, SORTIE + .35F, 0), 2.4F);
        eclair(seconde.centre, lin(t, CLAQUEMENT - .12F, 0, CLAQUEMENT + .02F, .7F, CLAQUEMENT + .35F, 0), 1.1F);
    }

    private void eclair(Vector3f c, float force, float rayon) {
        if (force <= 0) {
            return;
        }
        float r = rayon * (.5F + .5F * force);
        d.debut("lueur");
        d.lueur(c.x, c.y, c.z, r, argb(CYAN, .85F * force));
        d.lueur(c.x, c.y, c.z, .4F * r, argb(CYAN_PALE, force));
        d.fin();
        d.debut("halo");
        int vif = argb(CYAN_PALE, force);
        int bout = argb(CYAN, 0);
        for (int i = 0; i < 2; i++) {
            float x = i == 0 ? 1.5F * r : 0;
            float y = i == 0 ? 0 : .8F * r;
            for (int signe = -1; signe <= 1; signe += 2) {
                p.set(d.ecranX).mul(signe * x).add(d.ecranY.x * signe * y, d.ecranY.y * signe * y, d.ecranY.z * signe * y).add(c);
                trait(c, p, .09F * force, vif, bout);
            }
        }
        d.fin();
    }

    /** Petite onde circulaire laissée par la faille refermée. */
    private void ondeFinale(float t) {
        float k = (t - CLAQUEMENT) / 1.1F;
        if (k <= 0 || k >= 1) {
            return;
        }
        float r = .1F + 2.6F * (1 - puis(1 - k, 2.4F));
        float a = puis(1 - k, 1.3F);
        for (int i = 0; i < COTES_ONDE; i++) {
            surOnde(i, r, p);
            surOnde(i + 1, r, q);
            trait(p, q, .1F + .2F * k, teinte(VIOLET, .7F * a), teinte(VIOLET, .7F * a));
            trait(p, q, .05F, teinte(CYAN_PALE, a), teinte(CYAN_PALE, a));
        }
    }

    private void surOnde(int i, float r, Vector3f sortie) {
        float a = Mth.TWO_PI * (i % COTES_ONDE) / COTES_ONDE;
        sortie.set(seconde.axe).mul(r * cos(a)).add(seconde.centre).add(0, 0, r * sin(a));
    }

    // ---- pose finale et aura

    private static float forceAura(float t) {
        return doux(t, 10.05F, 0, 10.9F, .85F, POSE + .3F, 1, 12.6F, .8F, DUREE - .05F, 0);
    }

    /** Voiles violet et cyan autour du corps : d'abord en ombre, puis en lumière. */
    private void aura(float t) {
        float force = forceAura(t);
        if (force <= 0 || premierePersonne) {
            return;
        }
        Dessin.absorbant();
        contreJour = true;
        d.debut("energie");
        voiles(t, force);
        d.fin();
        contreJour = false;
        Dessin.additif();
        d.debut("energie");
        voiles(t, force);
        d.fin();
    }

    private void voiles(float t, float force) {
        gaine(VIOLET, .82F, 2.45F, .7F * t, .75F * force);
        gaine(CYAN, .6F, 2.15F, 1.1F * t + .4F, .5F * force);
    }

    /** Surface de révolution autour du joueur, plus dense sur ses contours, où la texture monte. */
    private void gaine(int rgb, float ampleur, float hauteur, float defile, float force) {
        for (int j = 0; j < RANGS_GAINE; j++) {
            for (int i = 0; i < COTES_GAINE; i++) {
                pointDeGaine(i, j, rgb, ampleur, hauteur, defile, force);
                pointDeGaine(i + 1, j, rgb, ampleur, hauteur, defile, force);
                pointDeGaine(i + 1, j + 1, rgb, ampleur, hauteur, defile, force);
                pointDeGaine(i, j + 1, rgb, ampleur, hauteur, defile, force);
            }
        }
    }

    private void pointDeGaine(int i, int j, int rgb, float ampleur, float hauteur, float defile, float force) {
        float k = (float) j / RANGS_GAINE;
        float a = Mth.TWO_PI * i / COTES_GAINE;
        float r = ampleur * (.45F + .55F * sin(Math.PI * puis(k, .7F))) * (1 - .6F * k * k * k);
        p.set(milieu.x + r * cos(a), milieu.y + r * sin(a), .03F + hauteur * k);
        vue.set(d.camera).sub(p).normalize();
        float face = Math.abs(vue.x * cos(a) + vue.y * sin(a));
        d.point(p.x, p.y, p.z, 2F * i / COTES_GAINE, defile - .5F * p.z, teinte(rgb, force * (1 - k * k) * (1 - .9F * face) * recul(p)));
    }

    /** Minuscules éclats d'espace qui tournent lentement autour du corps. */
    private void eclatsAura(float t) {
        float force = forceAura(t);
        if (force <= 0 || premierePersonne) {
            return;
        }
        for (Eclat e : eclatsAura) {
            float k = fract((t + e.debut) / e.vie);
            float a = .5F * t * Math.signum(e.tour);
            lieu.set(e.axe.x, e.axe.y, 0).normalize(e.rayon);
            lieu.set(lieu.x * cos(a) - lieu.y * sin(a) + milieu.x, lieu.x * sin(a) + lieu.y * cos(a) + milieu.y,
                1.1F + e.axe.z + .5F * (k - .5F));
            losange(lieu, e.taille, e.tour * t, e.rgb, force * lisse(4 * k) * lisse(4 * (1 - k)));
        }
    }

    /** Petite fissure au-dessus de la paume, reliée au bout des doigts ouverts : elle s'ouvre, se referme, puis recommence. */
    private void main(float t) {
        if (t < POSE || premierePersonne) {
            return;
        }
        float ouverte = doux(t, POSE + .05F, 0, POSE + .45F, 1, 12.1F, 1, 12.5F, 0, 12.7F, 0, 13.1F, 1, 13.7F, .9F, 14.2F, 0);
        if (ouverte <= 0) {
            return;
        }
        corps.point(d, Membre.BRAS_GAUCHE, 1, 11, 0, lieu);
        petite.centre.set(lieu).add(.03F, 0, .55F);
        d.debut("lueur");
        d.lueur(petite.centre.x, petite.centre.y, petite.centre.z, .6F, argb(CYAN, .35F * ouverte));
        d.fin();
        Dessin.translucide();
        d.debutCouleur();
        coeurDeFissure(petite, ouverte);
        d.fin();
        Dessin.additif();
        d.debut("halo");
        bordsDeFissure(petite, ouverte);
        doigts(t, petite.centre, ouverte);
        d.fin();
    }

    /** Cinq filets de lumière, des doigts à la fissure. */
    private void doigts(float t, Vector3f cible, float force) {
        for (int i = 0; i < 5; i++) {
            float ecart = i - 2;
            corps.point(d, Membre.BRAS_GAUCHE, 1 + .4F * Math.abs(ecart), 11.5F - .3F * Math.abs(ecart), .9F * ecart, u);
            v.set(u).add(.05F * Math.abs(ecart), .05F * ecart, .16F + .02F * sin(3 * t + i));
            p.set(cible).sub(0, 0, .3F);
            trait(u, v, .022F, argb(CYAN_PALE, .9F * force), argb(CYAN, .7F * force));
            trait(v, p, .018F, argb(CYAN, .7F * force), argb(VIOLET, .15F * force));
        }
    }
}
