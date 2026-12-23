package net.ctd.ctdmod.client.vfx;

import static net.ctd.ctdmod.client.vfx.Courbe.borne;
import static net.ctd.ctdmod.client.vfx.Courbe.cos;
import static net.ctd.ctdmod.client.vfx.Courbe.lin;
import static net.ctd.ctdmod.client.vfx.Courbe.lisse;
import static net.ctd.ctdmod.client.vfx.Courbe.puis;
import static net.ctd.ctdmod.client.vfx.Courbe.sin;
import static net.ctd.ctdmod.client.vfx.Dessin.argb;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

/**
 * Transition vers le royaume 2 : Body Refining. Les impuretés suintent du corps, les méridiens s'allument des pieds
 * à la tête, puis le corps se durcit comme un bronze forgé et une onde basse brûle les impuretés tombées au sol.
 */
final class PerceeCorps extends Percee {

    private static final int ENCRE = 0x0E090A;
    private static final int BRAISE = 0xC8552B;
    private static final int AMBRE = 0xE89A4A;
    private static final int OR_PALE = 0xFFD9A0;

    private static final float DUREE = 4.6F;
    /** Instant où le corps se durcit et où part l'onde. */
    private static final float IMPACT = 3;
    private static final float DUREE_ONDE = .95F;
    private static final float RAYON_ONDE = 5.5F;
    private static final float RAYON_DEPART = .3F;
    private static final float FREIN_ONDE = 2.5F;

    private static final float GRAVITE = 7;
    /** Temps pendant lequel une goutte perle sur la peau avant de se détacher. */
    private static final float PERLE = .25F;
    private static final float HAUTEUR_DANTIAN = .95F;
    private static final int NB_GOUTTES = 90;
    private static final int GOUTTES_PAR_TACHE = 5;
    private static final int NB_FUMEES = 36;
    private static final int NB_VEINES = 9;
    private static final int NB_BRAISES = 46;
    private static final int SEGMENTS_MERIDIEN = 8;
    private static final int SEGMENTS_COURONNE = 40;
    private static final float[] HAUTEURS_CERCLES = {.35F, .92F, 1.34F};

    private static final Map<Integer, Son> SONS = Map.of(
        4, new Son(SoundEvents.HONEY_BLOCK_SLIDE, .8F, .6F),
        26, new Son(SoundEvents.RESPAWN_ANCHOR_CHARGE, .45F, .8F),
        38, new Son(SoundEvents.WARDEN_HEARTBEAT, 1, .9F),
        53, new Son(SoundEvents.ARMOR_EQUIP_NETHERITE.value(), .9F, .7F),
        60, new Son(SoundEvents.MACE_SMASH_GROUND_HEAVY, .9F, .75F));

    /** Une goutte noire : elle perle en {@code depart}, puis tombe au sol en {@code chute} secondes. */
    private record Goutte(float debut, Vector3f depart, Vector3f vitesse, float chute, float taille) {
    }

    private record Tache(float debut, float x, float y, float rayon) {
    }

    private record Fumee(float debut, float vie, Vector3f depart, Vector3f arrivee, float rayon, float phase) {
    }

    /** Une ligne de lumière qui se trace du premier au dernier point entre {@code debut} et {@code fin}. */
    private record Trace(Vector3f[] points, float debut, float fin) {
    }

    private record Escarbille(float debut, float vie, float angle, float rayon, float hauteur, float taille, int rgb) {
    }

    private final List<Goutte> gouttes = new ArrayList<>();
    private final List<Tache> taches = new ArrayList<>();
    private final List<Fumee> fumees = new ArrayList<>();
    private final List<Trace> meridiens = new ArrayList<>();
    private final List<Trace> veines = new ArrayList<>();
    private final List<Escarbille> escarbilles = new ArrayList<>();
    private final Vector3f[] traceTournee = new Vector3f[SEGMENTS_MERIDIEN + 1];
    private float lacetInitial = Float.NaN;

    PerceeCorps(Player joueur, long graine) {
        super(joueur, graine);
        for (int i = 0; i < traceTournee.length; i++) {
            traceTournee[i] = new Vector3f();
        }
        preparerImpuretes();
        preparerMeridiens();
        preparerVeines();
        preparerEscarbilles();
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
        return t < 2.8F
            ? argb(ENCRE, lin(t, .2F, 0, .9F, .10F, 1.8F, .08F, 2.7F, 0))
            : argb(BRAISE, lin(t, 2.95F, 0, 3.05F, .13F, 3.6F, 0));
    }

    @Override
    float secousse(float t) {
        return lin(t, 2.95F, 0, 3.03F, .42F, 3.2F, .22F, 3.6F, 0);
    }

    // ------------------------------------------------------------------ préparation

    private void preparerImpuretes() {
        for (int i = 0; i < NB_GOUTTES; i++) {
            Vector3f depart = pointDePeau();
            Vector3f vitesse = projection(i % 2 == 0);
            float chute = (vitesse.z + Mth.sqrt(vitesse.z * vitesse.z + 2 * GRAVITE * depart.z)) / GRAVITE;
            float debut = entre(.15F, 1.6F);
            gouttes.add(new Goutte(debut, depart, vitesse, chute, entre(.03F, .055F)));
            if (i % GOUTTES_PAR_TACHE == 0) {
                taches.add(new Tache(debut + PERLE + chute, depart.x + vitesse.x * chute, depart.y + vitesse.y * chute, entre(.22F, .5F)));
            }
        }
        for (int i = 0; i < NB_FUMEES; i++) {
            Vector3f depart = pointDePeau();
            Vector3f derive = projection(i % 5 < 2).mul(.6F);
            Vector3f arrivee = new Vector3f(depart.x + derive.x, depart.y + derive.y, entre(.12F, .4F));
            fumees.add(new Fumee(entre(.1F, 1.6F), entre(1.1F, 1.6F), depart, arrivee, entre(.3F, .55F), entre(0, Mth.TWO_PI)));
        }
    }

    /** Point au hasard sur la silhouette : devant, derrière ou sur les côtés. */
    private Vector3f pointDePeau() {
        float cote = hasard.nextBoolean() ? 1 : -1;
        float z = entre(.3F, 1.5F);
        if (hasard.nextInt(3) == 0) {
            return new Vector3f(cote * (z < .7F ? .27F : .5F), entre(-.1F, .1F), z);
        }
        return new Vector3f(entre(-1, 1) * (z < .7F ? .22F : .42F), cote * .17F, z);
    }

    /** Vitesse d'éjection : franchement vers l'avant pour rester lisible à la première personne, ou tout autour. */
    private Vector3f projection(boolean devant) {
        if (devant) {
            return new Vector3f(entre(-1.3F, 1.3F), entre(-4.4F, -1.9F), entre(.4F, 1.2F));
        }
        float a = entre(0, Mth.TWO_PI);
        float v = entre(.3F, 1.4F);
        return new Vector3f(v * cos(a), v * sin(a), entre(.1F, 1));
    }

    private void preparerMeridiens() {
        for (int face = -1; face <= 1; face += 2) {
            float y = .2F * face;
            float yTete = .31F * face;
            for (int cote = -1; cote <= 1; cote += 2) {
                meridien(1.3F, 1.9F, new Vector3f(.15F * cote, y, .03F), new Vector3f(.11F * cote, y, .35F),
                    new Vector3f(.14F * cote, y, .68F), new Vector3f(0, y, HAUTEUR_DANTIAN));
                meridien(2, 2.6F, new Vector3f(0, y, HAUTEUR_DANTIAN), new Vector3f(.12F * cote, y, 1.24F),
                    new Vector3f(.35F * cote, y, 1.3F), new Vector3f(.34F * cote, y, .74F));
            }
            meridien(1.95F, 2.65F, new Vector3f(0, y, HAUTEUR_DANTIAN), new Vector3f(0, y, 1.35F),
                new Vector3f(0, yTete, 1.47F), new Vector3f(0, yTete, 1.82F));
        }
    }

    private void meridien(float debut, float fin, Vector3f... cles) {
        Vector3f[] points = new Vector3f[SEGMENTS_MERIDIEN + 1];
        int troncons = cles.length - 1;
        for (int i = 0; i < points.length; i++) {
            float u = (float) i / SEGMENTS_MERIDIEN * troncons;
            int k = Math.min((int) u, troncons - 1);
            points[i] = new Vector3f(
                Mth.catmullrom(u - k, cles[Math.max(k - 1, 0)].x, cles[k].x, cles[k + 1].x, cles[Math.min(k + 2, troncons)].x),
                Mth.lerp(u - k, cles[k].y, cles[k + 1].y),
                Mth.lerp(u - k, cles[k].z, cles[k + 1].z));
        }
        meridiens.add(new Trace(points, debut, fin));
    }

    /** Veines du sol, dont l'énergie converge vers les pieds : deux sur trois partent de l'avant. */
    private void preparerVeines() {
        for (int i = 0; i < NB_VEINES; i++) {
            boolean devant = i < 6;
            float angle = devant ? -Mth.HALF_PI + (i - 2.5F) * .3F + entre(-.08F, .08F) : Mth.HALF_PI + (i - 7) * .9F + entre(-.2F, .2F);
            float longueur = devant ? entre(3, 4) : entre(1.8F, 2.8F);
            float phase = entre(0, Mth.TWO_PI);
            Vector3f[] points = new Vector3f[SEGMENTS_MERIDIEN + 2];
            for (int k = 0; k < points.length; k++) {
                float u = (float) k / (points.length - 1);
                float r = Mth.lerp(u, longueur, .15F);
                float a = angle + .13F * sin(u * 8 + phase) * (1 - u);
                points[k] = new Vector3f(r * cos(a), r * sin(a), .05F);
            }
            float debut = entre(1, 1.35F);
            veines.add(new Trace(points, debut, debut + entre(.6F, .8F)));
        }
    }

    private void preparerEscarbilles() {
        for (int i = 0; i < NB_BRAISES; i++) {
            float rayon = entre(.6F, 4);
            float passage = 1 - puis(1 - (rayon - RAYON_DEPART) / (RAYON_ONDE - RAYON_DEPART), 1 / FREIN_ONDE);
            escarbilles.add(new Escarbille(IMPACT + DUREE_ONDE * passage, entre(.6F, 1.05F), entre(0, Mth.TWO_PI), rayon,
                entre(.4F, 1.3F), entre(.03F, .07F), i % 3 == 0 ? OR_PALE : i % 3 == 1 ? AMBRE : BRAISE));
        }
    }

    // ------------------------------------------------------------------ monde

    /** Poussière du sol soulevée au passage de l'onde. */
    @Override
    void tick(int tick) {
        float t = tick / 20F;
        if (t < IMPACT || t > IMPACT + .4F) {
            return;
        }
        BlockState sol = joueur.level().getBlockState(joueur.getOnPos());
        if (sol.getRenderShape() == RenderShape.INVISIBLE) {
            return;
        }
        BlockParticleOption poussiere = new BlockParticleOption(ParticleTypes.BLOCK, sol);
        float rayon = rayonOnde(t);
        for (int i = 0; i < 10; i++) {
            float a = entre(0, Mth.TWO_PI);
            joueur.level().addParticle(poussiere, joueur.getX() + rayon * cos(a), joueur.getY() + .1, joueur.getZ() + rayon * sin(a),
                .12 * cos(a), entre(.08F, .2F), .12 * sin(a));
        }
    }

    // ------------------------------------------------------------------ rendu

    @Override
    void dessiner(float t) {
        float lacet = joueur.getPreciseBodyRotation(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        if (Float.isNaN(lacetInitial)) {
            lacetInitial = joueur.yBodyRot;
        }
        float tour = (lacet - lacetInitial) * Mth.DEG_TO_RAD;

        absorbant();
        taches(t);
        fumees(t);
        ombreMeridiens(t, tour);
        ombreOnde(t);
        Dessin.translucide();
        gouttes(t);
        Dessin.additif();
        veines(t);
        meridiens(t, tour);
        cercles(t);
        onde(t);
        lueurs(t, tour);
        escarbilles(t);
    }

    /**
     * Mélange qui assombrit le fond selon la clarté de la texture : « halo » et « lueur » sont opaques sur fond noir,
     * le mélange translucide y laisserait voir des rectangles.
     */
    private static void absorbant() {
        RenderSystem.blendFuncSeparate(SourceFactor.ZERO, DestFactor.ONE_MINUS_SRC_COLOR, SourceFactor.ZERO, DestFactor.ONE);
    }

    /** Couleur à donner en mélange absorbant pour retirer la part {@code force} de lumière, en gardant un reste brun. */
    private static int ombre(float force) {
        float f = borne(force);
        return FastColor.ARGB32.color(255, (int) (225 * f), (int) (243 * f), (int) (255 * f));
    }

    private static int melange(int a, int b, float u) {
        return FastColor.ARGB32.lerp(borne(u), a, b);
    }

    private static float rayonOnde(float t) {
        return Mth.lerp(1 - puis(1 - borne((t - IMPACT) / DUREE_ONDE), FREIN_ONDE), RAYON_DEPART, RAYON_ONDE);
    }

    /** Efface ce qui passe tout près de la caméra : de 0 (collé) à 1. */
    private float recul(float x, float y, float z) {
        return lisse((d.camera.distance(x, y, z) - .6F) / .6F);
    }

    /** Part d'une tache déjà brûlée par l'onde. */
    private static float brulure(Tache tache, float t) {
        return t < IMPACT ? 0 : lisse((rayonOnde(t) - Mth.sqrt(tache.x * tache.x + tache.y * tache.y)) / .8F);
    }

    private void plaqueAuSol(float x, float y, float z, float rayon, int couleur) {
        d.plaque(new Vector3f(x, y, z), new Vector3f(rayon, 0, 0), new Vector3f(0, rayon, 0), 0, 0, 1, 1, couleur);
    }

    private void taches(float t) {
        d.debut("lueur");
        for (Tache tache : taches) {
            float force = lisse((t - tache.debut) / .25F) * (1 - brulure(tache, t));
            if (force > 0) {
                plaqueAuSol(tache.x, tache.y, .03F, tache.rayon * (.6F + .4F * lisse((t - tache.debut) / .6F)), ombre(.85F * force));
            }
        }
        d.fin();
    }

    private void fumees(float t) {
        float souffle = 1 - lisse((t - IMPACT) / .25F);
        d.debut("lueur");
        for (Fumee f : fumees) {
            float k = (t - f.debut) / f.vie;
            if (k <= 0 || k >= 1 || souffle <= 0) {
                continue;
            }
            float ecart = 1 - puis(1 - k, 1.8F);
            float x = Mth.lerp(ecart, f.depart.x, f.arrivee.x) + .06F * sin(t * 2.4F + f.phase);
            float y = Mth.lerp(ecart, f.depart.y, f.arrivee.y) + .06F * cos(t * 2.1F + f.phase);
            float z = Mth.lerp(lisse(k), f.depart.z, f.arrivee.z);
            float force = .34F * lisse(k / .25F) * (1 - lisse((k - .5F) / .5F)) * souffle * recul(x, y, z);
            d.lueur(x, y, z, f.rayon * (.45F + .55F * k), ombre(force));
        }
        d.fin();
    }

    private void gouttes(float t) {
        d.debutCouleur();
        for (Goutte g : gouttes) {
            float perle = t - g.debut;
            float vol = Math.max(0, perle - PERLE);
            float force = lisse(perle / PERLE) * (1 - lisse((vol - g.chute) / .15F));
            if (force <= 0) {
                continue;
            }
            float v = Math.min(vol, g.chute);
            float x = g.depart.x + g.vitesse.x * v;
            float y = g.depart.y + g.vitesse.y * v;
            float z = Math.max(.03F, g.depart.z + g.vitesse.z * v - GRAVITE / 2 * v * v);
            d.pixel(x, y, z, g.taille * lisse(perle / PERLE), 1.01F + 1.6F * borne(vol / .3F), argb(ENCRE, .92F * force * recul(x, y, z)));
        }
        d.fin();
    }

    /** Lumière aspirée du sol vers les pieds : la part du méridien visible à la première personne. */
    private void veines(float t) {
        d.debut("halo");
        for (Trace v : veines) {
            float avance = (t - v.debut) / (v.fin - v.debut) * 1.7F;
            if (avance <= 0 || avance >= 1.7F) {
                continue;
            }
            for (int passe = 0; passe < 2; passe++) {
                boolean coeur = passe == 1;
                d.ruban(v.points, u -> (coeur ? .035F : .13F) * (.5F + .5F * u),
                    u -> argb(coeur ? OR_PALE : BRAISE, .9F * lisse(u * 4) * lisse((avance - u) / .15F) * (1 - lisse((avance - u - .15F) / .5F))));
            }
        }
        d.fin();
    }

    private static float forceMeridiens(float t) {
        return lin(t, 1.3F, 0, 1.45F, .8F, 2.8F, .85F, 3.03F, 1, 3.3F, .75F, 4.4F, 0);
    }

    /** Avancée de la lumière dans un méridien ; elle dépasse 1 pour que le bout soit pleinement allumé. */
    private static float avance(Trace m, float t) {
        return borne((t - m.debut) / (m.fin - m.debut)) * 1.2F;
    }

    /** Le méridien, tourné avec le corps du joueur depuis le début de la transition. */
    private Vector3f[] suivreCorps(Trace m, float tour) {
        for (int i = 0; i < traceTournee.length; i++) {
            tourner(m.points[i].x, m.points[i].y, m.points[i].z, tour, traceTournee[i]);
        }
        return traceTournee;
    }

    private static void tourner(float x, float y, float z, float tour, Vector3f sortie) {
        sortie.set(x * cos(tour) + y * sin(tour), y * cos(tour) - x * sin(tour), z);
    }

    /** Liseré sombre sous les méridiens, pour qu'ils ressortent en plein jour. */
    private void ombreMeridiens(float t, float tour) {
        float force = .6F * forceMeridiens(t);
        if (force <= 0) {
            return;
        }
        d.debut("halo");
        for (Trace m : meridiens) {
            float avance = avance(m, t);
            Vector3f[] p = suivreCorps(m, tour);
            d.ruban(p, u -> .12F, u -> ombre(force * lisse((avance - u) / .15F) * reculTrace(p, u)));
        }
        d.fin();
    }

    private void meridiens(float t, float tour) {
        float force = forceMeridiens(t);
        if (force <= 0) {
            return;
        }
        // le métal refroidit : or pâle à l'impact, braise à la fin
        float froid = lisse((t - 3.2F) / 1);
        d.debut("halo");
        for (Trace m : meridiens) {
            float avance = avance(m, t);
            Vector3f[] p = suivreCorps(m, tour);
            for (int passe = 0; passe < 2; passe++) {
                boolean coeur = passe == 1;
                int teinte = coeur ? melange(OR_PALE, AMBRE, froid) : melange(AMBRE, BRAISE, froid);
                d.ruban(p, u -> coeur ? .03F : .085F, u -> {
                    float tete = borne(1 - (avance - u) / .2F);
                    float flux = .82F + .18F * sin(u * 6 - t * 9);
                    return argb(melange(teinte, OR_PALE, tete), force * flux * lisse((avance - u) / .15F) * reculTrace(p, u));
                });
            }
        }
        d.fin();
    }

    private float reculTrace(Vector3f[] p, float u) {
        Vector3f v = p[Math.round(u * (p.length - 1))];
        return recul(v.x, v.y, v.z);
    }

    /** Trois cercles de bronze qui se resserrent sur le corps juste avant l'impact. */
    private void cercles(float t) {
        if (t < 2.4F || t > 3.3F) {
            return;
        }
        d.debut("halo");
        for (int k = 0; k < HAUTEURS_CERCLES.length; k++) {
            float debut = 2.4F + .1F * k;
            float serre = borne((t - debut) / .4F);
            float rayon = Mth.lerp(serre * serre, 1.35F, .56F);
            float force = lin(t, debut, 0, debut + .15F, .7F, IMPACT, 1, 3.28F, 0);
            float z = HAUTEURS_CERCLES[k];
            couronne(rayon, z - .06F, rayon, z + .06F, melange(BRAISE, OR_PALE, serre), 0, force, true, false);
        }
        d.fin();
    }

    private static float forceOnde(float t) {
        return t < IMPACT ? 0 : lin(t, IMPACT, 0, IMPACT + .05F, 1, IMPACT + .4F, .8F, IMPACT + DUREE_ONDE, 0);
    }

    /** Poussière sombre poussée devant l'onde. */
    private void ombreOnde(float t) {
        float force = forceOnde(t);
        if (force > 0) {
            float r = rayonOnde(t);
            d.debut("halo");
            couronne(Math.max(0, r - .6F), .04F, r + .6F, .04F, 0, 2, .6F * force, false, true);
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
        couronne(Math.max(0, r - .7F), .05F, r + .15F, .05F, BRAISE, 0, force, false, false);
        couronne(Math.max(0, r - .3F), .06F, r + .05F, .06F, OR_PALE, 1, force, false, false);
        // la moitié basse est sous le sol : la lumière est la plus vive à ras de terre
        couronne(r, -.5F, r + .12F, .5F, AMBRE, 2, .85F * force, false, false);
        couronne(Math.max(0, r * .55F - .4F), .05F, r * .55F + .1F, .05F, BRAISE, 3, .6F * force, false, false);
        d.fin();
    }

    /**
     * Couronne autour du joueur, entre deux cercles, avec le dégradé de « halo » d'un bord à l'autre.
     *
     * @param reguliere intensité régulière ; sinon elle varie avec l'angle
     * @param sombre couleur pour le mélange absorbant
     */
    private void couronne(float r0, float z0, float r1, float z1, int rgb, float phase, float force, boolean reguliere, boolean sombre) {
        float xAvant = 0;
        float yAvant = 0;
        int cAvant = 0;
        for (int i = 0; i <= SEGMENTS_COURONNE; i++) {
            float a = Mth.TWO_PI * i / SEGMENTS_COURONNE;
            float x = cos(a);
            float y = sin(a);
            float relief = reguliere ? 1 : .75F + .25F * sin(5 * a + phase) * sin(3 * a - phase * 2);
            float f = force * relief * recul(x * r1, y * r1, z1);
            int c = sombre ? ombre(f) : argb(rgb, f);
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

    private void lueurs(float t, float tour) {
        d.debut("lueur");
        float sol = lin(t, 1.2F, 0, 1.9F, .3F, 2.9F, .35F, 3.05F, .9F, 3.5F, .4F, 4.5F, 0);
        plaqueAuSol(0, 0, .04F, 2.4F, argb(BRAISE, sol));
        float aura = lin(t, 2.85F, 0, 3.05F, .5F, 3.4F, .25F, 4.4F, 0);
        d.lueur(0, 0, .95F, 1.1F, argb(BRAISE, aura * recul(0, 0, .95F)));
        dantian(t, tour);
        for (Tache tache : taches) {
            float b = brulure(tache, t);
            if (b > 0 && b < 1) {
                plaqueAuSol(tache.x, tache.y, .05F, tache.rayon * 1.2F, argb(AMBRE, 4 * b * (1 - b)));
            }
        }
        d.fin();
    }

    /** Le dantian s'allume quand la lumière des jambes l'atteint, et bat deux fois. */
    private void dantian(float t, float tour) {
        float force = lin(t, 1.75F, 0, 1.95F, 1, 2.15F, .55F, 2.35F, .9F, 2.6F, .6F, 3.03F, 1, 4.3F, 0);
        Vector3f p = new Vector3f();
        for (int face = -1; face <= 1; face += 2) {
            tourner(0, .24F * face, HAUTEUR_DANTIAN, tour, p);
            float f = force * recul(p.x, p.y, p.z);
            d.lueur(p.x, p.y, p.z, .34F, argb(AMBRE, .7F * f));
            d.lueur(p.x, p.y, p.z, .13F, argb(OR_PALE, .9F * f));
        }
    }

    private void escarbilles(float t) {
        d.debutCouleur();
        for (Escarbille e : escarbilles) {
            float k = (t - e.debut) / e.vie;
            if (k <= 0 || k >= 1) {
                continue;
            }
            float a = e.angle + .25F * k;
            float r = e.rayon + .3F * k;
            float x = r * cos(a);
            float y = r * sin(a);
            float z = .05F + e.hauteur * (1 - puis(1 - k, 1.6F));
            float force = lisse(k * 8) * (1 - lisse((k - .4F) / .6F));
            d.pixel(x, y, z, e.taille * (1 - .5F * k), 1, argb(e.rgb, force * recul(x, y, z)));
        }
        d.fin();
    }
}
