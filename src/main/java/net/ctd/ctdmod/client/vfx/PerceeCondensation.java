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

import java.util.Map;
import net.ctd.ctdmod.tribulation.Transition;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector3f;

/**
 * Transition vers le royaume 3 : Qi Gathering. Le Qi du monde devient visible, comme suspendu autour du joueur ; il
 * converge vers son dantian et s'y condense en une sphère, qui s'ouvre en une onde circulaire. Ses yeux s'allument, une
 * aura l'enveloppe et une première flamme de Qi danse dans sa main.
 * <p>
 * Les textures sont opaques sur fond noir : elles ne conviennent qu'au mélange additif et à {@link Dessin#absorbant()},
 * qui donne du corps aux éléments sur un fond clair.
 */
final class PerceeCondensation extends Percee {

    private static final int NUIT = 0x0E3A66;
    private static final int BLEU = 0x2F7FE0;
    private static final int CYAN = 0x45D8F5;
    private static final int CYAN_PALE = 0xB5F3FF;
    private static final int BLANC = 0xF2FCFF;
    private static final int OR = 0xFFC94D;
    private static final int BRUME_FROIDE = 0xA9C6D6;
    private static final int[] TEINTES_QI = {CYAN, CYAN, CYAN, BLEU, CYAN_PALE, OR, OR, OR};
    /** Les runes sont dorées dans la texture : cette teinte les rend cyan, en plusieurs passages. */
    private static final int TEINTE_RUNES = 0x1C78FF;

    private static final float ABSORPTION = 1.7F;
    private static final float ONDE = 3.8F;
    private static final float FIN_SCENE = Transition.duree(3) - AURA;
    private static final float FIN_FLAMME = 5.6F;

    private static final int NB_GRAINS = 360;
    private static final int NB_EMBRUNS = 130;
    private static final int NB_FILAMENTS = 8;
    private static final int NB_VOLUTES = 20;
    private static final int NB_BRUMES = 18;
    private static final int NB_LUCIOLES = 14;
    private static final int COTES_ANNEAU = 64;
    private static final int FACETTES_SPHERE = 14;
    private static final float RAYON_ONDE = 6;
    private static final float RAYON_SPHERE = .24F;
    private static final float HAUTEUR_FLAMME = .6F;

    /** Méridiens de l'abdomen, en pixels du modèle : départ (x, y) et flèche de la courbe jusqu'au dantian. */
    private static final float[][] MERIDIENS = {
        {-3.7F, 4.5F, 1.4F}, {3.7F, 4.5F, 1.4F}, {-3.8F, 8, 1}, {3.8F, 8, 1}, {-3.2F, 11.6F, -.9F}, {3.2F, 11.6F, -.9F}, {0, 3.2F, 0}};
    private static final float DANTIAN_Y = 9;
    /** Devant une éventuelle armure. */
    private static final float DEVANT_TORSE = -3.1F;

    private static final Map<Integer, Son> SONS = Map.of(
        3, new Son(SoundEvents.AMETHYST_BLOCK_RESONATE, .7F, .6F),
        16, new Son(SoundEvents.AMETHYST_BLOCK_CHIME, .6F, 1.3F),
        33, new Son(SoundEvents.BREEZE_INHALE, .6F, .6F),
        40, new Son(SoundEvents.ENCHANTMENT_TABLE_USE, .5F, .8F),
        58, new Son(SoundEvents.BEACON_POWER_SELECT, .4F, 1.5F),
        76, new Son(SoundEvents.CONDUIT_ACTIVATE, .8F, 1.1F),
        84, new Son(SoundEvents.AMETHYST_BLOCK_CHIME, .9F, .7F),
        97, new Son(SoundEvents.FIRECHARGE_USE, .25F, 1.7F));

    /** Particule de Qi : suspendue autour du joueur, puis aspirée à partir de {@code depart}. */
    private record Grain(float angle, float rayon, float hauteur, float naissance, float depart, float trajet,
                         float taille, float phase, int rgb) {
    }

    /** Particule projetée par l'onde. */
    private record Embrun(float angle, float vitesse, float montee, float hauteur, float vie, float taille, int rgb) {
    }

    /** Courant de Qi, d'un point éloigné jusqu'au dantian, qu'il aborde de face. */
    private record Filament(float arrivee, float tours, float rayon, float hauteur, float debut, float phase, int rgb) {
    }

    /** Langue de l'aura, qui monte le long du corps. */
    private record Volute(float angle, float ecart, float base, float montee, float periode, float phase) {
    }

    private final Grain[] grains = new Grain[NB_GRAINS];
    private final Embrun[] embruns = new Embrun[NB_EMBRUNS];
    private final Filament[] filaments = new Filament[NB_FILAMENTS];
    private final Volute[] volutes = new Volute[NB_VOLUTES];

    /** Nappes de brume au ras du sol : angle, distance, hauteur. */
    private final Vector3f[] brumes = new Vector3f[NB_BRUMES];

    private final Vector3f[] courant = points(25);
    private final Vector3f[] langue = points(9);
    private final Vector3f[] meridien = points(8);
    private final Vector3f dantian = new Vector3f();
    private final Vector3f sphere = new Vector3f();
    private final Vector3f paume = new Vector3f();
    private final Vector3f centre = new Vector3f();
    private final Vector3f avant = new Vector3f();
    private final Vector3f axeU = new Vector3f();
    private final Vector3f axeV = new Vector3f();

    PerceeCondensation(Player joueur, long graine) {
        super(joueur, graine);
        for (int i = 0; i < NB_GRAINS; i++) {
            float rayon = 3.7F * Mth.sqrt(entre(.05F, 1));
            grains[i] = new Grain(entre(0, Mth.TWO_PI), rayon, entre(.1F, 2.9F), entre(0, .8F),
                ABSORPTION + .3F * rayon / 3.7F + entre(0, 1.1F), entre(.55F, .8F), entre(.028F, .058F),
                entre(0, Mth.TWO_PI), teinteQi());
        }
        for (int i = 0; i < NB_EMBRUNS; i++) {
            embruns[i] = new Embrun(entre(0, Mth.TWO_PI), entre(2.2F, 6), entre(-.1F, 1.9F), entre(.5F, 1.3F),
                entre(.7F, 1.4F), entre(.03F, .06F), teinteQi());
        }
        for (int i = 0; i < NB_FILAMENTS; i++) {
            float part = (i + .5F) / NB_FILAMENTS;
            filaments[i] = new Filament(-Mth.HALF_PI + 2.6F * (.5F - part), .8F + 3.6F * part, entre(2.4F, 3.3F),
                .2F + 2.5F * fract(i * .618F + .1F), ABSORPTION + .1F + .7F * fract(i * .382F), entre(0, 1),
                i % 4 == 1 ? OR : CYAN);
        }
        for (int i = 0; i < NB_BRUMES; i++) {
            brumes[i] = new Vector3f(Mth.TWO_PI * (i + entre(-.3F, .3F)) / NB_BRUMES, entre(1, 3.2F), entre(.1F, .5F));
        }
        for (int i = 0; i < NB_VOLUTES; i++) {
            volutes[i] = new Volute(Mth.TWO_PI * (i + entre(-.3F, .3F)) / NB_VOLUTES, entre(.95F, 1.15F),
                entre(0, 1.1F), entre(.75F, 1.1F), entre(1, 1.5F), entre(0, 1));
        }
    }

    private int teinteQi() {
        return TEINTES_QI[hasard.nextInt(TEINTES_QI.length)];
    }

    private static Vector3f[] points(int n) {
        Vector3f[] p = new Vector3f[n];
        for (int i = 0; i < n; i++) {
            p[i] = new Vector3f();
        }
        return p;
    }

    @Override
    float duree() {
        return FIN_SCENE + AURA;
    }

    @Override
    Map<Integer, Son> sons() {
        return SONS;
    }

    // ------------------------------------------------------------------ mise en scène

    /** Glisse lentement, plonge vers le cercle de runes, s'approche des yeux puis recule pour montrer la main. */
    @Override
    Cadre cadre(float t) {
        return new Cadre(
            doux(t, 0, -30, 3.6F, 16, 4.6F, 6, FIN_SCENE, 0),
            doux(t, 0, 5, 1.5F, 8, 2.7F, 21, 3.7F, 14, 4.5F, 3, FIN_SCENE, 5),
            doux(t, 0, 3.9F, 1.5F, 3, 2.6F, 3.8F, 3.9F, 3.9F, 4.6F, 1.9F, 4.9F, 1.9F, 5.4F, 2.6F, FIN_SCENE, 2.9F),
            doux(t, 0, 1.15F, 2.6F, .9F, 3.8F, 1, 4.6F, 1.55F, 4.9F, 1.55F, 5.4F, 1.35F, FIN_SCENE, 1.25F));
    }

    /** Il se recueille pendant l'absorption, se redresse avec l'onde, puis tend la main droite, paume vers le haut. */
    @Override
    void poser(PlayerModel<?> m, float t) {
        float ouvert = doux(t, .4F, 0, 1.8F, .5F, 3.5F, .55F, ONDE + .1F, 1, 4.6F, .35F, FIN_SCENE, .3F, 7.2F, 0);
        float main = doux(t, 4.4F, 0, 5, 1, FIN_SCENE, 1, 7.2F, 0);
        orienter(m.leftArm, ouvert, .1F, 0, -.75F);
        orienter(m.rightArm, ouvert * (1 - main), .1F, 0, .75F);
        orienter(m.rightArm, main, -1.15F, .5F, 0);
        orienter(m.head, doux(t, .6F, 0, 2, 1, ONDE - .25F, 1, ONDE + .3F, 0), .38F, 0, 0);
        orienter(m.head, doux(t, ONDE - .1F, 0, ONDE + .4F, 1, FIN_SCENE, 1, 7, 0), -.02F,
            doux(t, 4.9F, 0, 5.4F, .22F), 0);
    }

    private static void orienter(ModelPart membre, float part, float x, float y, float z) {
        membre.xRot = Mth.lerp(part, membre.xRot, x);
        membre.yRot = Mth.lerp(part, membre.yRot, y);
        membre.zRot = Mth.lerp(part, membre.zRot, z);
    }

    @Override
    int brume(float t) {
        return argb(BRUME_FROIDE, doux(t, 0, 0, .8F, .5F, 1.6F, .5F, 2.6F, .25F, ONDE, .25F, 5.2F, 0));
    }

    @Override
    int voile(float t) {
        float onde = doux(t, ONDE - .12F, 0, ONDE + .08F, .16F, ONDE + .7F, 0);
        float froid = doux(t, 0, 0, .6F, .14F, 1.5F, .13F, 2.3F, 0);
        return onde > 0 ? argb(CYAN_PALE, onde) : argb(BRUME_FROIDE, froid);
    }

    @Override
    float secousse(float t) {
        return .2F * doux(t, ONDE - .1F, 0, ONDE + .05F, 1, ONDE + .5F, 0);
    }

    // ------------------------------------------------------------------ rendu

    @Override
    void dessiner(float t) {
        corps.point(d, Corps.Membre.TORSE, 0, DANTIAN_Y, DEVANT_TORSE, dantian);
        corps.point(d, Corps.Membre.TORSE, 0, DANTIAN_Y, DEVANT_TORSE - 3.5F, sphere);
        corps.point(d, Corps.Membre.BRAS_DROIT, -1, 9, -2.6F, paume);

        Dessin.absorbant();
        runes(t, true);
        if (!premierePersonne) {
            aureole(t, true);
        }
        lumieres(t, true);
        Dessin.additif();
        nappes(t);
        runes(t, false);
        if (!premierePersonne) {
            aureole(t, false);
            enveloppe(t);
        }
        lumieres(t, false);
        halos(t);

        Dessin.translucide();
        d.debutCouleur();
        grains(t);
        embruns(t);
        if (!premierePersonne) {
            lucioles(t);
            etincelles(t);
            bulle(t);
            yeux(t);
        }
        d.fin();

        Dessin.additif();
        if (!premierePersonne) {
            orbites(t);
            regard(t);
        }
    }

    /** Tous les rubans, d'abord en ombre pour ressortir de jour, puis en lumière. */
    private void lumieres(float t, boolean ombre) {
        d.debut("halo");
        filaments(t, ombre);
        onde(t, ombre);
        if (!premierePersonne) {
            meridiens(t, ombre);
            aura(t, ombre);
            flamme(t, ombre);
        }
        d.fin();
    }

    /** Efface ce qui passe contre la caméra. */
    private float recul(Vector3f p) {
        return lisse((p.distance(d.camera) - 1) / .9F);
    }

    private static int teinte(boolean ombre, int rgb, float force) {
        return ombre ? Dessin.ombre(NUIT, force) : argb(rgb, force);
    }

    // ------------------------------------------------------------------ 1. le Qi devient visible

    /**
     * Position d'un grain. Son élan du début s'amortit jusqu'à une quasi-immobilité, comme si le monde ralentissait ;
     * puis il se met à tourner, et finit aspiré en spirale.
     */
    private void position(Grain g, float t, Vector3f p) {
        float u = borne((t - g.depart) / g.trajet);
        float chute = u * u * (1.6F - .6F * u);
        float elan = 1 - (float) Math.exp(-3.5F * Math.max(0, t));
        float tour = .35F * elan + .16F * puis(Math.max(0, t - .7F), 2) + 1.7F * chute;
        float a = g.angle + tour;
        float r = g.rayon * (1.12F - .12F * elan);
        float z = g.hauteur + .35F * (elan - 1) + .05F * sin(1.1F * t + g.phase);
        p.set(r * cos(a), r * sin(a), z).lerp(dantian, chute);
    }

    private void grains(float t) {
        for (Grain g : grains) {
            float u = (t - g.depart) / g.trajet;
            if (t <= g.naissance || u >= 1) {
                continue;
            }
            position(g, t, centre);
            position(g, t - .05F, avant);
            float scintille = .8F + .2F * sin(2.2F * t + g.phase);
            float force = lisse((t - g.naissance) / .5F) * lisse((1 - u) / .12F) * scintille * recul(centre);
            trait(centre, avant, g.taille, borne(u * 4), argb(g.rgb, .95F * force));
        }
    }

    /** Petit carré qui s'étire vers sa position précédente, selon {@code vitesse} (0 à 1). */
    private void trait(Vector3f p, Vector3f precedent, float taille, float vitesse, int c) {
        axeV.set(p).sub(precedent).mul(.5F * vitesse).fma(taille / 2 * (1 - .6F * vitesse), d.ecranY);
        axeU.set(d.camera).sub(p).cross(axeV);
        if (axeU.lengthSquared() < 1e-10F) {
            axeU.set(d.ecranX);
        }
        axeU.normalize(taille / 2 * (1 - .35F * vitesse));
        d.point(p.x - axeU.x - axeV.x, p.y - axeU.y - axeV.y, p.z - axeU.z - axeV.z, c);
        d.point(p.x + axeU.x - axeV.x, p.y + axeU.y - axeV.y, p.z + axeU.z - axeV.z, c);
        d.point(p.x + axeU.x + axeV.x, p.y + axeU.y + axeV.y, p.z + axeU.z + axeV.z, c);
        d.point(p.x - axeU.x + axeV.x, p.y - axeU.y + axeV.y, p.z - axeU.z + axeV.z, c);
    }

    /** Brume froide et presque immobile au ras du sol, bue par le dantian au début de l'absorption. */
    private void nappes(float t) {
        float force = doux(t, 0, 0, .8F, 1, 1.8F, .9F, 2.8F, 0);
        if (force <= 0) {
            return;
        }
        float bue = lisse((t - ABSORPTION) / 1.1F);
        d.debut("lueur");
        for (Vector3f b : brumes) {
            float r = b.y * (1 - .7F * bue);
            float a = b.x + .06F * t + 1.2F * bue;
            centre.set(r * cos(a), r * sin(a), b.z + .3F * bue);
            float f = force * recul(centre);
            d.plaque(centre, axeU.set(1.7F, 0, 0), axeV.set(0, 1.7F, 0), 0, 0, 1, 1, argb(BRUME_FROIDE, .13F * f));
        }
        d.fin();
    }

    /** Fines lignes qui se tracent sur l'abdomen, des flancs jusqu'au dantian. */
    private void meridiens(float t, boolean ombre) {
        float force = doux(t, .6F, 0, 1.1F, 1, 3.4F, .9F, ONDE + .1F, 0);
        if (force <= 0) {
            return;
        }
        for (int i = 0; i < MERIDIENS.length; i++) {
            float[] m = MERIDIENS[i];
            for (int k = 0; k < meridien.length; k++) {
                float u = k / (meridien.length - 1F);
                float y = Mth.lerp(u, m[1], DANTIAN_Y) + m[2] * sin(Math.PI * u);
                corps.point(d, Corps.Membre.TORSE, m[0] * (1 - u), y, DEVANT_TORSE, meridien[k]);
            }
            float trace = 1.2F * lisse((t - .6F - .07F * i) / .7F);
            float phase = i * .21F;
            Dessin.Couleur large = u -> teinte(ombre, CYAN, (ombre ? .8F : .55F) * force * lisse((trace - u) / .2F));
            d.ruban(meridien, u -> .038F, large);
            if (!ombre) {
                d.ruban(meridien, u -> .013F, u -> argb(BLANC, force * lisse((trace - u) / .2F) * flux(u, t, phase)));
            }
        }
    }

    /** Ondes de Qi qui courent vers le dantian. */
    private static float flux(float u, float t, float phase) {
        return .65F + .35F * cos(Mth.TWO_PI * (1.4F * u - 1.3F * t + phase));
    }

    // ------------------------------------------------------------------ 2. absorption

    private void filaments(float t, boolean ombre) {
        for (Filament f : filaments) {
            float tete = 1.15F * lisse((t - f.debut) / .9F);
            float queue = 1.3F * lisse((t - ONDE + 1.05F - .1F * f.phase) / .95F);
            if (tete <= 0 || queue >= 1.3F) {
                continue;
            }
            tracerFilament(f, t);
            float proximite = premierePersonne ? .35F : 1;
            Dessin.Largeur largeur = u -> .3F * puis(1.02F - u, .8F) + .025F;
            Dessin.Couleur fond = u -> teinte(ombre, f.rgb == OR ? OR : BLEU, (ombre ? .6F : .5F) * proximite * visible(u, tete, queue));
            d.ruban(courant, largeur, fond);
            if (!ombre) {
                d.ruban(courant, u -> .3F * largeur.a(u), u -> argb(f.rgb == OR ? OR : CYAN_PALE,
                    .75F * proximite * visible(u, tete, queue) * flux(u, t, f.phase)));
            }
        }
    }

    private static float visible(float u, float tete, float queue) {
        return lisse(u / .3F) * lisse((tete - u) / .15F) * lisse((u - queue + .3F) / .3F);
    }

    private void tracerFilament(Filament f, float t) {
        float lacet = .35F * (t - ONDE);
        for (int k = 0; k < courant.length; k++) {
            float u = k / (courant.length - 1F);
            float reste = 1 - u;
            float r = f.rayon * puis(reste, 1.25F);
            float a = f.arrivee - f.tours * reste + lacet * reste;
            float z = Mth.lerp(lisse(u), f.hauteur, dantian.z) + .08F * sin(6 * u + 2.5F * t + 6 * f.phase) * reste;
            courant[k].set(dantian.x + r * cos(a), dantian.y + r * sin(a), z);
        }
    }

    /** Deux couronnes de caractères chinois sous ses pieds, tracées l'une après l'autre, qui tournent en sens opposés. */
    private void runes(float t, boolean ombre) {
        float force = doux(t, ABSORPTION, 0, ABSORPTION + .15F, 1, 5, .9F, FIN_SCENE, 0);
        if (force <= 0) {
            return;
        }
        float eclat = force * lin(t, ONDE - .3F, 1, ONDE, 1.5F, ONDE + .6F, 1);
        couronne("runes_mille", 1.9F, .02F, .16F * t, lisse((t - ABSORPTION) / 1.1F), ombre, eclat);
        couronne("runes_branches", 1.2F, .03F, -.22F * t, lisse((t - ABSORPTION - .4F) / 1), ombre, eclat);
    }

    private void couronne(String texture, float rayon, float hauteur, float rotation, float trace, boolean ombre, float force) {
        if (trace <= 0) {
            return;
        }
        centre.set(0, 0, hauteur);
        d.debut(texture);
        for (int passage = ombre ? 2 : 0; passage < 3; passage++) {
            int rgb = ombre ? Dessin.ombre(NUIT, .85F * force) : TEINTE_RUNES;
            float alpha = ombre ? 1 : .8F * force;
            if (trace < 1) {
                d.disque(centre, axeU.set(-rayon, 0, 0), axeV.set(0, rayon, 0), rotation, trace, rgb, alpha);
            } else {
                axeU.set(-rayon * cos(rotation), -rayon * -sin(rotation), 0);
                axeV.set(rayon * sin(rotation), rayon * cos(rotation), 0);
                d.plaque(centre, axeU, axeV, 0, 0, 1, 1, argb(rgb, alpha));
            }
        }
        d.fin();
    }

    private static float tailleSphere(float t) {
        return doux(t, 2.75F, 0, 3.45F, 1, ONDE - .12F, .7F, ONDE + .04F, 1.7F);
    }

    private static float forceSphere(float t) {
        return doux(t, 2.75F, 0, 3.1F, 1, ONDE - .08F, 1, ONDE + .1F, 0);
    }

    /** Sphère de Qi au niveau du ventre : cœur clair, bord cyan. */
    private void bulle(float t) {
        float force = forceSphere(t);
        if (force <= 0) {
            return;
        }
        float r = RAYON_SPHERE * tailleSphere(t);
        for (int i = 0; i < FACETTES_SPHERE; i++) {
            d.point(sphere, argb(BLEU, .35F * force));
            for (int k = 0; k <= 2; k++) {
                float a = Mth.TWO_PI * (i + k / 2F) / FACETTES_SPHERE;
                centre.set(sphere).fma(r * cos(a), d.ecranX).fma(r * sin(a), d.ecranY);
                d.point(centre, argb(CYAN, .85F * force));
            }
        }
    }

    /** Deux anneaux d'or et de lumière qui tournent autour de la sphère, et son cœur. */
    private void orbites(float t) {
        float force = forceSphere(t);
        if (force <= 0) {
            return;
        }
        float r = RAYON_SPHERE * tailleSphere(t);
        d.debut("halo");
        for (int i = 0; i < 2; i++) {
            float tour = (i == 0 ? 3 : -3.6F) * t;
            axeU.set(cos(tour), sin(tour), .35F).normalize(1.35F * r);
            axeV.set(-sin(tour) * .3F, cos(tour) * .3F, i == 0 ? 1 : -1).normalize(1.35F * r);
            for (int k = 0; k < courant.length; k++) {
                float a = Mth.TWO_PI * k / (courant.length - 1);
                courant[k].set(sphere).fma(cos(a), axeU).fma(sin(a), axeV);
            }
            int c = argb(i == 0 ? OR : CYAN_PALE, .8F * force);
            d.ruban(courant, u -> .018F, u -> c);
        }
        d.fin();
        d.debut("lueur");
        d.lueur(sphere.x, sphere.y, sphere.z, .8F * r, argb(BLANC, .75F * force));
        d.fin();
    }

    /** Lueurs douces : sol, sphère, souffle de l'onde et contour de l'aura. */
    private void halos(float t) {
        d.debut("lueur");
        float sol = lin(t, ABSORPTION, 0, 2.6F, .22F, ONDE - .1F, .25F, ONDE + .05F, .5F, 5, .12F, duree(), 0);
        d.plaque(centre.set(0, 0, .01F), axeU.set(3, 0, 0), axeV.set(0, 3, 0), 0, 0, 1, 1, argb(BLEU, sol));
        if (!premierePersonne) {
            float force = forceSphere(t);
            float r = RAYON_SPHERE * tailleSphere(t);
            d.lueur(sphere.x, sphere.y, sphere.z, 3 * r, argb(CYAN, .45F * force));
            float souffle = lin(t, ONDE - .06F, 0, ONDE + .04F, .8F, ONDE + .5F, 0);
            d.lueur(sphere.x, sphere.y, sphere.z, 1.3F, argb(CYAN_PALE, souffle));
            float main = forceFlamme(t);
            d.lueur(paume.x, paume.y, paume.z + .16F, .42F, argb(BLEU, .55F * main));
        }
        d.fin();
    }

    // ------------------------------------------------------------------ 3. éveil

    private static float rayonOnde(float t) {
        return .3F + (RAYON_ONDE - .3F) * (1 - puis(1 - borne((t - ONDE) / 1.3F), 2));
    }

    private static float forceOnde(float t) {
        return lin(t, ONDE - .02F, 0, ONDE + .08F, 1, ONDE + .45F, .85F, ONDE + 1.1F, 0);
    }

    /** Anneau de Qi à hauteur du dantian, suivi d'une ride et d'un cercle au sol. */
    private void onde(float t, boolean ombre) {
        float force = forceOnde(t);
        if (force > 0) {
            float r = rayonOnde(t);
            float ampleur = Math.min(1, r / 3);
            float vague = .07F * Math.min(1, r / 1.5F);
            cercle(r, dantian.z, t, vague, u -> .3F * ampleur, u -> teinte(ombre, CYAN, (ombre ? .8F : .55F) * force));
            cercle(.9F * r, .06F, t, 0, u -> .2F * ampleur, u -> teinte(ombre, BLEU, .7F * force));
            if (!ombre) {
                cercle(r, dantian.z, t, vague, u -> .09F * ampleur * crete(u, t), u -> argb(BLANC, .85F * force * crete(u, t)));
            }
        }
        float ride = .7F * forceOnde(t - .16F);
        if (ride > 0) {
            float r = .8F * rayonOnde(t - .16F);
            cercle(r, dantian.z, t + 1, .04F, u -> .12F * Math.min(1, r), u -> teinte(ombre, CYAN_PALE, .6F * ride));
        }
    }

    /** Reflets inégaux qui glissent sur la crête de l'onde. */
    private static float crete(float u, float t) {
        return .55F + .3F * sin(Mth.TWO_PI * 3 * u + 5 * t) + .15F * sin(Mth.TWO_PI * 7 * u - 8 * t);
    }

    /**
     * Bande circulaire tournée vers la caméra (texture « halo »). Elle s'oriente d'après la tangente du cercle parfait :
     * avec celle des vagues, un {@link Dessin#ruban} se hérisse là où l'anneau est vu par la tranche.
     */
    private void cercle(float r, float hauteur, float t, float vague, Dessin.Largeur largeur, Dessin.Couleur couleur) {
        for (int i = 0; i < COTES_ANNEAU; i++) {
            bordsCercle(r, hauteur, t, vague, i, largeur, couleur, -1);
            bordsCercle(r, hauteur, t, vague, i + 1, largeur, couleur, 1);
        }
    }

    private void bordsCercle(float r, float hauteur, float t, float vague, int i, Dessin.Largeur largeur, Dessin.Couleur couleur, float sens) {
        float u = (float) i / COTES_ANNEAU;
        float a = Mth.TWO_PI * u;
        float houle = vague * (sin(5 * a + 4 * t) + .6F * sin(8 * a - 6 * t));
        centre.set(r * cos(a), r * sin(a), hauteur + houle);
        axeV.set(d.camera).sub(centre);
        axeU.set(-sin(a), cos(a), 0).cross(axeV).normalize(largeur.a(u) * sens * recul(centre));
        int c = couleur.a(u);
        d.point(centre.x + axeU.x, centre.y + axeU.y, centre.z + axeU.z, .5F + sens / 2, .5F, c);
        d.point(centre.x - axeU.x, centre.y - axeU.y, centre.z - axeU.z, .5F - sens / 2, .5F, c);
    }

    private void embruns(float t) {
        for (Embrun e : embruns) {
            float s = t - ONDE;
            float u = s / e.vie;
            if (u <= 0 || u >= 1) {
                continue;
            }
            position(e, s, centre);
            position(e, s - .05F, avant);
            float force = (1 - lisse((u - .4F) / .6F)) * recul(centre);
            trait(centre, avant, e.taille, 1 - lisse(u * 1.6F), argb(e.rgb, .95F * force));
        }
    }

    private static void position(Embrun e, float s, Vector3f p) {
        float freine = (1 - (float) Math.exp(-2.2F * Math.max(0, s))) / 2.2F;
        float r = .25F + e.vitesse * freine;
        p.set(r * cos(e.angle), r * sin(e.angle), e.hauteur + e.montee * freine);
    }

    private float forceAura(float t) {
        return doux(t, ONDE, 0, ONDE + .5F, 1, FIN_SCENE - .3F, .85F, FIN_SCENE + .8F, .45F, duree(), 0);
    }

    /** Fine coque de lumière, plus vive sur les contours, qui épouse le corps. */
    private void enveloppe(float t) {
        float echelle = 1.045F + .01F * sin(3 * t);
        // agrandie autour du milieu du corps, pas des pieds
        centre.set(0, 0, .95F * (1 - echelle));
        corps.silhouette(d, centre, echelle, false, argb(BLEU, .38F * forceAura(t)));
    }

    /** Halo bleu en amande, derrière le corps vu de la caméra. */
    private void aureole(float t, boolean ombre) {
        float force = forceAura(t) * (.92F + .08F * sin(4 * t));
        if (force <= 0) {
            return;
        }
        centre.set(d.camera).mul(-1, -1, 0).normalize(.45F).add(0, 0, 1.05F);
        d.debut("lueur");
        axeV.set(0, 0, 1.75F);
        d.plaque(centre, axeU.set(d.ecranX).mul(1.15F), axeV, 0, 0, 1, 1, teinte(ombre, BLEU, (ombre ? .55F : .7F) * force));
        if (!ombre) {
            d.plaque(centre, axeU.set(d.ecranX).mul(.75F), axeV.set(0, 0, 1.4F), 0, 0, 1, 1, argb(CYAN_PALE, .5F * force));
        }
        d.fin();
    }

    /** Langues bleues et blanches qui montent le long du corps et l'enveloppent. */
    private void aura(float t, boolean ombre) {
        float force = forceAura(t);
        if (force <= 0) {
            return;
        }
        float versCamera = (float) Math.atan2(d.camera.y, d.camera.x);
        for (Volute v : volutes) {
            // plus discrètes devant le corps, qui doit rester lisible
            float devant = lisse(cos(v.angle - versCamera));
            float cycle = fract((t - ONDE) / v.periode + v.phase);
            float vie = force * (1 - .65F * devant) * sin(Math.PI * cycle);
            tracerLangue(v, cycle, t);
            Dessin.Largeur largeur = u -> .24F * sin(Math.PI * puis(.04F + .96F * u, .65F)) + .004F;
            d.ruban(langue, largeur, u -> teinte(ombre, BLEU, (ombre ? .5F : .8F) * vie * (1 - u * u)));
            if (!ombre) {
                d.ruban(langue, u -> .35F * largeur.a(u), u -> argb(CYAN_PALE, .4F * vie * (1 - u)));
            }
        }
    }

    private void tracerLangue(Volute v, float cycle, float t) {
        float bas = v.base + .5F * cycle;
        for (int k = 0; k < langue.length; k++) {
            float u = k / (langue.length - 1F);
            float z = bas + v.montee * u;
            float a = v.angle + .25F * sin(4 * u - 5 * t + 6 * v.phase) * u;
            // le corps est plus large que profond, et l'aura se resserre au-dessus de la tête
            float serre = v.ecart * (1 - .75F * lisse((z - 1.5F) / .9F));
            langue[k].set(.5F * serre * cos(a), .3F * serre * sin(a), z);
        }
    }

    /** Quelques grains de Qi qui tournent encore autour du joueur. */
    private void lucioles(float t) {
        float force = doux(t, 4.6F, 0, 5.6F, 1, FIN_SCENE + 1, .9F, duree(), 0);
        for (int i = 0; i < NB_LUCIOLES && force > 0; i++) {
            float a = Mth.TWO_PI * i / NB_LUCIOLES + .7F * t;
            float r = .65F + .3F * fract(i * .618F);
            float z = .25F + 1.7F * fract(i * .382F) + .1F * sin(1.5F * t + i);
            centre.set(r * cos(a), r * sin(a), z);
            d.pixel(centre.x, centre.y, centre.z, .035F, 1, argb(i % 3 == 0 ? OR : CYAN_PALE, .9F * force * recul(centre)));
        }
    }

    private static float forceYeux(float t) {
        return doux(t, ONDE + .1F, 0, ONDE + .45F, 1, 4.9F, 1, 5.5F, 0);
    }

    private Vector3f oeil(int cote, float x, float y, Vector3f sortie) {
        return corps.point(d, Corps.Membre.TETE, cote * x, y, -4.65F, sortie);
    }

    /** Iris : une plaque cyan posée sur chaque œil. */
    private void yeux(float t) {
        float force = forceYeux(t);
        for (int cote = -1; cote <= 1 && force > 0; cote += 2) {
            int c = argb(CYAN, .95F * force);
            d.point(oeil(cote, 1, -4, centre), c);
            d.point(oeil(cote, 3, -4, centre), c);
            d.point(oeil(cote, 3, -3, centre), c);
            d.point(oeil(cote, 1, -3, centre), c);
        }
    }

    /** Éclat des yeux et fine traînée vers les tempes. */
    private void regard(float t) {
        float force = forceYeux(t);
        if (force <= 0) {
            return;
        }
        d.debut("lueur");
        for (int cote = -1; cote <= 1; cote += 2) {
            oeil(cote, 2, -3.5F, centre);
            d.lueur(centre.x, centre.y, centre.z, .16F, argb(CYAN, .6F * force));
            d.lueur(centre.x, centre.y, centre.z, .055F, argb(BLANC, .9F * force));
        }
        d.fin();
        d.debut("halo");
        for (int cote = -1; cote <= 1; cote += 2) {
            for (int k = 0; k < langue.length; k++) {
                float u = k / (langue.length - 1F);
                oeil(cote, 2.2F + 6.5F * u, -3.5F - 2.4F * u * u + .35F * sin(5 * u - 9 * t) * u, langue[k]);
            }
            d.ruban(langue, u -> .035F * (1 - u) + .003F, u -> argb(CYAN, .85F * force * (1 - u)));
        }
        d.fin();
    }

    private static float forceFlamme(float t) {
        return doux(t, 4.8F, 0, 5.2F, 1, FIN_FLAMME, 1, FIN_SCENE - .05F, 0);
    }

    /** Petite flamme de Qi dans la paume : trois langues tressées, qui s'étirent et s'effilent en se dissipant. */
    private void flamme(float t, boolean ombre) {
        float force = forceFlamme(t);
        if (force <= 0) {
            return;
        }
        float fuite = lisse((t - FIN_FLAMME) / (FIN_SCENE - FIN_FLAMME));
        float hauteur = HAUTEUR_FLAMME * (lisse((t - 4.8F) / .4F) + .5F * fuite);
        for (int i = 0; i < 3; i++) {
            float taille = 1 - .25F * i;
            for (int k = 0; k < langue.length; k++) {
                float u = k / (langue.length - 1F);
                float a = i * Mth.TWO_PI / 3 + 5 * u - 6 * t;
                float r = (.05F + .06F * fuite) * u * (1.4F - u) * 2;
                langue[k].set(paume.x + r * cos(a), paume.y + r * sin(a), paume.z + .35F * fuite * hauteur + hauteur * taille * u);
            }
            Dessin.Largeur largeur = u -> .12F * (1 - .5F * fuite) * sin(Math.PI * puis(.06F + .94F * u, .55F)) + .004F;
            d.ruban(langue, largeur, u -> teinte(ombre, u < .5F ? BLEU : CYAN, .7F * force));
            if (!ombre) {
                d.ruban(langue, u -> .4F * largeur.a(u), u -> argb(CYAN_PALE, .8F * force * (1 - u)));
            }
        }
    }

    /** Étincelles qui montent de la paume, plus nombreuses quand la flamme se dissipe. */
    private void etincelles(float t) {
        for (int i = 0; i < 18; i++) {
            float debut = i < 6 ? 5 + .1F * i : FIN_FLAMME + .03F * (i - 6);
            float u = (t - debut) / .75F;
            if (u <= 0 || u >= 1) {
                continue;
            }
            float a = i * 2.4F + 2 * u;
            float r = .05F + .22F * u * fract(i * .618F + .3F);
            d.pixel(paume.x + r * cos(a), paume.y + r * sin(a), paume.z + .1F + .7F * u, .028F * (1 - .5F * u), 1,
                argb(i % 3 == 0 ? OR : CYAN_PALE, sin(Math.PI * Math.min(1, u + .2F))));
        }
    }
}
