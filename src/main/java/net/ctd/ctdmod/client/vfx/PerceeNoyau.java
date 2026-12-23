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
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.joml.Vector3f;

/**
 * Transition vers le royaume 5 : Golden Core. L'or du monde se lève, tourne en disque d'accrétion et s'effondre en un
 * point ; après un silence naît le noyau, scellé par neuf révolutions. Son onde révèle les minerais, puis il entre
 * dans le corps.
 */
final class PerceeNoyau extends Percee {

    private static final int OMBRE = 0x2A1804;
    private static final int OR_SOMBRE = 0x8A5A12;
    private static final int OR = 0xE0A526;
    private static final int OR_CLAIR = 0xFFD766;
    private static final int BLANC = 0xFFF6D8;
    /** Dégradé du métal, de l'ombre au reflet. */
    private static final int[] METAL = {OMBRE, OR_SOMBRE, OR, OR_CLAIR, BLANC};

    private static final float DUREE = 7.8F;
    private static final float COMPRESSION = 1.9F;
    /** Fin de la compression et début du silence. */
    private static final float SILENCE = 3.35F;
    private static final float NAISSANCE = 3.85F;
    private static final float PREMIER_ANNEAU = 4.1F;
    private static final float ECART_ANNEAUX = .115F;
    private static final float FERMETURE = .45F;
    private static final float ONDE = 5.5F;
    private static final float DUREE_ONDE = 1.15F;
    private static final float RETOUR = 6.25F;
    private static final float ENTREE = 7;

    private static final int TICK_ONDE = Math.round(ONDE * 20);
    private static final int TICK_FIN_POUSSIERE = 36;

    /** Point où l'or se condense, assez loin et haut pour rester visible à la première personne. */
    private static final float NOYAU_Y = -1.6F;
    private static final float NOYAU_Z = 1.2F;
    private static final float DANTIAN = .95F;
    private static final float RAYON_NOYAU = .18F;
    private static final float RAYON_DISQUE = 3.4F;
    private static final float RAYON_ONDE = 5.2F;
    private static final float PORTEE_MINERAIS = 5;
    private static final float SOL = .06F;

    private static final int NB_FILAMENTS = 20;
    private static final int NB_POUSSIERES = 260;
    private static final int NB_PAILLETTES = 70;
    private static final int NB_ANNEAUX = 9;
    private static final int NB_MINERAIS = 22;
    private static final int SECTEURS_DISQUE = 40;
    private static final int COURONNES_DISQUE = 3;
    private static final int SECTEURS_NOYAU = 28;
    private static final int COURONNES_NOYAU = 7;
    private static final int COTES_ANNEAU = 48;
    /** Côtés d'un anneau une fois gravé sur le noyau. */
    private static final int COTES_GRAVURE = 28;
    private static final int SECTEURS_ONDE = 20;
    private static final int COURONNES_ONDE = 8;
    private static final int COTES_CONTOUR = 40;

    private static final Map<Integer, Son> SONS = Map.of(
        3, new Son(SoundEvents.AMETHYST_BLOCK_RESONATE, .8F, .6F),
        33, new Son(SoundEvents.TRIDENT_RETURN, .7F, 1.25F),
        77, new Son(SoundEvents.BELL_BLOCK, .8F, .7F),
        84, new Son(SoundEvents.ENCHANTMENT_TABLE_USE, .5F, 1.3F),
        TICK_ONDE, new Son(SoundEvents.BEACON_ACTIVATE, .9F, 1.15F),
        138, new Son(SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, .5F, .8F));

    /**
     * Grain d'or : il se lève à {@code rayon} du joueur, rejoint l'orbite {@code disque} autour du noyau, puis tombe au
     * centre à l'instant {@code chute}.
     */
    private record Grain(float angle, float rayon, float hauteur, float naissance, float montee, float disque,
                         float epaisseur, float vitesse, float chute, float taille, int rgb) {
    }

    /** Révolution du noyau : cercle porté par deux axes perpendiculaires. */
    private record Anneau(Vector3f u, Vector3f v, float debut, float phase) {
    }

    /** Éclat d'or laissé par l'onde, qui retombe en scintillant. */
    private record Paillette(float angle, float rayon, float hauteur, float naissance, float duree, float chute,
                             float phase, float taille) {
    }

    private record Minerai(Vec3 centre, float distance) {
    }

    private final Grain[] filaments = new Grain[NB_FILAMENTS];
    private final Grain[] poussieres = new Grain[NB_POUSSIERES];
    private final Anneau[] anneaux = new Anneau[NB_ANNEAUX];
    private final Paillette[] paillettes = new Paillette[NB_PAILLETTES];
    private final List<Minerai> minerais = new ArrayList<>();

    private final Vector3f[] sillage = new Vector3f[19];
    /** Axes du disque d'accrétion, incliné. */
    private final Vector3f disqueU = new Vector3f();
    private final Vector3f disqueV = new Vector3f();
    private final Vector3f noyau = new Vector3f();
    /** Centre de l'onde, et direction de là vers la caméra. */
    private final Vector3f centre = new Vector3f();
    private final Vector3f regard = new Vector3f();
    /** Repère du noyau tourné vers la caméra ; {@code vue} pointe vers elle. */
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

    PerceeNoyau(Player joueur, long graine) {
        super(joueur, graine);
        for (int i = 0; i < sillage.length; i++) {
            sillage[i] = new Vector3f();
        }
        for (int i = 0; i < NB_FILAMENTS; i++) {
            float angle = Mth.TWO_PI * (i + entre(-.3F, .3F)) / NB_FILAMENTS;
            filaments[i] = grain(angle, entre(0, .6F), entre(.05F, .09F), OR);
        }
        for (int i = 0; i < NB_POUSSIERES; i++) {
            int rgb = i % 5 == 0 ? BLANC : i % 5 < 3 ? OR_CLAIR : OR;
            poussieres[i] = grain(entre(0, Mth.TWO_PI), entre(0, 1.1F), entre(.022F, .05F), rgb);
        }
        for (int i = 0; i < NB_ANNEAUX; i++) {
            anneaux[i] = anneau(i);
        }
        for (int i = 0; i < NB_PAILLETTES; i++) {
            float rayon = entre(1.2F, 4.8F);
            paillettes[i] = new Paillette(entre(0, Mth.TWO_PI), rayon, entre(.4F, 2.8F), ONDE + passageOnde(rayon),
                entre(.9F, 1.4F), entre(.25F, .6F), entre(0, Mth.TWO_PI), entre(.025F, .045F));
        }
    }

    private Grain grain(float angle, float naissance, float taille, int rgb) {
        float part = Mth.sqrt(entre(.02F, 1));
        float hauteur = hasard.nextInt(3) == 0 ? entre(.5F, 2.4F) : 0;
        float disque = .35F + (RAYON_DISQUE - .35F) * part;
        return new Grain(angle, 1.5F + 3.5F * part, hauteur, naissance, entre(1.1F, 1.6F), disque, entre(-.07F, .07F),
            .8F + 1.5F / (disque + .3F), SILENCE - entre(0, .3F), taille, rgb);
    }

    /** Les normales des neuf anneaux sont réparties sur la sphère par l'angle d'or. */
    private Anneau anneau(int i) {
        float z = 1 - (i + .5F) / NB_ANNEAUX;
        float r = Mth.sqrt(1 - z * z);
        float a = i * 2.39996F + entre(-.2F, .2F);
        Vector3f n = new Vector3f(r * cos(a), r * sin(a), z);
        Vector3f u = new Vector3f(n).cross(1, 0, .01F).normalize();
        return new Anneau(u, new Vector3f(n).cross(u), PREMIER_ANNEAU + i * ECART_ANNEAUX, entre(0, Mth.TWO_PI));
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
        if (t < NAISSANCE + .3F) {
            return argb(OMBRE, .18F * doux(t, 2.6F, 0, SILENCE, 1, NAISSANCE, 1, NAISSANCE + .25F, 0));
        }
        return argb(OR, doux(t, ONDE, 0, ONDE + .12F, .09F, 6.4F, 0, ENTREE - .15F, 0, ENTREE + .1F, .08F, DUREE - .1F, 0));
    }

    @Override
    float secousse(float t) {
        return lin(t, 2.3F, 0, SILENCE - .1F, .22F, SILENCE + .05F, 0, NAISSANCE, 0, NAISSANCE + .05F, .14F, 4.2F, 0,
            ONDE, 0, ONDE + .06F, .42F, 6.1F, 0);
    }

    @Override
    void tick(int tick) {
        if (tick < TICK_FIN_POUSSIERE && tick % 2 == 0) {
            float a = entre(0, Mth.TWO_PI);
            float r = entre(1.5F, PORTEE_MINERAIS);
            joueur.level().addParticle(new DustParticleOptions(new Vector3f(.88F, .65F, .15F), .5F),
                joueur.getX() + r * cos(a), joueur.getY() + .1, joueur.getZ() + r * sin(a), 0, .05, 0);
        } else if (tick == TICK_ONDE) {
            chercherMinerais();
        }
    }

    private void chercherMinerais() {
        Vec3 centre = joueur.position().add(0, DANTIAN, 0);
        BlockPos origine = BlockPos.containing(centre);
        int portee = Mth.ceil(PORTEE_MINERAIS);
        for (BlockPos pos : BlockPos.betweenClosed(origine.offset(-portee, -portee, -portee), origine.offset(portee, portee, portee))) {
            float distance = (float) pos.getCenter().distanceTo(centre);
            if (distance <= PORTEE_MINERAIS && joueur.level().getBlockState(pos).is(Tags.Blocks.ORES)) {
                minerais.add(new Minerai(pos.getCenter(), distance));
            }
        }
        minerais.sort(Comparator.comparingDouble(Minerai::distance));
        if (minerais.size() > NB_MINERAIS) {
            minerais.subList(NB_MINERAIS, minerais.size()).clear();
        }
    }

    // ------------------------------------------------------------------ rendu

    @Override
    void dessiner(float t) {
        placerDisque(t);
        placerNoyau(t);

        Dessin.absorbant();
        solDore(t, true);
        disque(t, true);
        filaments(t, true);
        penombre(t);

        Dessin.additif();
        solDore(t, false);
        disque(t, false);
        filaments(t, false);
        coeur(t);

        Dessin.translucide();
        d.debutCouleur();
        poussieres(t);
        paillettes(t);
        d.fin();
        minerais(t);
        noyau(t);
        anneaux(t, true);

        Dessin.absorbant();
        onde(t, true);
        contourOnde(t, true);
        lueurFinale(t, true);

        Dessin.additif();
        anneaux(t, false);
        reflet(t);
        onde(t, false);
        contourOnde(t, false);
        lueurFinale(t, false);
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

    /** Le sol se dore quand l'or se lève, s'assombrit pendant le silence, puis se réchauffe à l'entrée du noyau. */
    private void solDore(float t, boolean corps) {
        float or = lin(t, .1F, 0, 1.2F, .5F, 2.4F, .35F, SILENCE - .1F, 0, ENTREE - .3F, 0, ENTREE + .1F, .55F, DUREE - .05F, 0);
        float vide = corps ? ombreSilence(t) : 0;
        if (or <= 0 && vide <= 0) {
            return;
        }
        d.debut("lueur");
        plaqueSol(0, 5, corps ? Dessin.ombre(OR_SOMBRE, .8F * or) : argb(OR, .5F * or));
        plaqueSol(NOYAU_Y, 4.5F, corps ? Dessin.ombre(OMBRE, .6F * vide) : 0);
        d.fin();
    }

    private void plaqueSol(float y, float rayon, int c) {
        d.plaque(p.set(0, y, SOL), axeU.set(rayon, 0, 0), axeV.set(0, rayon, 0), 0, 0, 1, 1, c);
    }

    // ------------------------------------------------------------------ tourbillon

    private void placerDisque(float t) {
        float roulis = -.3F + .08F * sin(t * 1.1F);
        float tangage = .22F + .06F * cos(t * .9F);
        disqueU.set(cos(roulis), 0, sin(roulis));
        disqueV.set(0, cos(tangage), -sin(tangage));
    }

    /** Position dans le plan du disque, jamais sous le sol. */
    private void surDisque(float r, float a, float ecart, Vector3f sortie) {
        sortie.set(0, NOYAU_Y, NOYAU_Z + ecart).fma(r * cos(a), disqueU).fma(r * sin(a), disqueV);
        sortie.z = Math.max(sortie.z, SOL);
    }

    /** Avancée de la chute vers le centre, de 0 à 1 ; l'intérieur du disque part le premier. */
    private static float effondrement(Grain g, float t) {
        float debut = COMPRESSION + .5F * g.disque / RAYON_DISQUE;
        return borne((t - debut) / (g.chute - debut));
    }

    private void suivre(Grain g, float t, Vector3f sortie) {
        float age = Math.max(0, t - g.naissance);
        float c = effondrement(g, t);
        float a = g.angle + g.vitesse * age * age / (age + 1) + 7 * c * c * c;
        surDisque(g.disque * (1 - puis(c, 2.2F)), a, g.epaisseur * g.disque * (1 - c), sortie);
        float s = lisse(age / g.montee);
        if (s < 1) {
            sortie.lerp(q.set(g.rayon * cos(a), g.rayon * sin(a), Math.max(SOL, g.hauteur)), 1 - s);
        }
    }

    private static float presence(Grain g, float t) {
        return lisse((t - g.naissance) / .5F) * (1 - lisse((effondrement(g, t) - .85F) / .15F));
    }

    private void filaments(float t, boolean corps) {
        float duree = doux(t, 1.2F, .8F, 2.6F, .4F, 3.1F, .22F);
        d.debut("halo");
        for (Grain g : filaments) {
            float force = presence(g, t);
            if (force <= 0) {
                continue;
            }
            for (int k = 0; k < sillage.length; k++) {
                suivre(g, t - duree * k / (sillage.length - 1), sillage[k]);
            }
            float vif = force * recul(sillage[0], .7F, 1.6F);
            if (corps) {
                d.ruban(sillage, u -> 1.5F * g.taille * fuseau(u), u -> Dessin.ombre(OR_SOMBRE, .75F * vif * (1 - u)));
            } else {
                d.ruban(sillage, u -> g.taille * fuseau(u), u -> argb(u < .12F ? OR_CLAIR : OR, .6F * vif * (1 - u)));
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
            if (force <= 0) {
                continue;
            }
            suivre(g, t, p);
            float scintille = .8F + .2F * sin(9 * t + g.angle * 7);
            d.pixel(p.x, p.y, p.z, tailleVue(g.taille * force), 1, argb(g.rgb, scintille * force * recul(p, .7F, 1.4F)));
        }
    }

    private static float rayonDisque(float t) {
        return RAYON_DISQUE * 1.1F * (1 - puis(borne((t - COMPRESSION - .3F) / (SILENCE - COMPRESSION - .3F)), 2.2F));
    }

    /** Nappe de gaz doré qui file entre les filaments. */
    private void disque(float t, boolean corps) {
        float force = lin(t, .9F, 0, COMPRESSION, .75F, 2.9F, 1, SILENCE - .08F, 1, SILENCE, 0);
        if (force <= 0) {
            return;
        }
        d.debut("energie");
        for (int j = 0; j < COURONNES_DISQUE; j++) {
            for (int i = 0; i < SECTEURS_DISQUE; i++) {
                pointDisque(t, i, j, force, corps);
                pointDisque(t, i + 1, j, force, corps);
                pointDisque(t, i + 1, j + 1, force, corps);
                pointDisque(t, i, j + 1, force, corps);
            }
        }
        d.fin();
    }

    private void pointDisque(float t, int i, int j, float force, boolean corps) {
        float tour = (float) i / SECTEURS_DISQUE;
        float k = (float) j / COURONNES_DISQUE;
        surDisque(rayonDisque(t) * (.06F + .94F * k), Mth.TWO_PI * tour, 0, p);
        float a = force * puis(1 - k, 1.2F) * recul(p, .9F, 2);
        float u = 2 * tour + 1.5F * k - .35F * t - .12F * t * t;
        int c = corps ? Dessin.ombre(OR_SOMBRE, .85F * a) : argb(j == 0 ? OR_CLAIR : OR, .5F * a);
        d.point(p.x, p.y, p.z, u, .9F * k + .25F * t, c);
    }

    /** Lumière du centre : elle enfle avec la compression, puis s'éteint d'un coup ; à la naissance, un éclair bref. */
    private void coeur(float t) {
        float braise = lin(t, 1.2F, 0, 2.4F, .3F, SILENCE - .15F, .75F, SILENCE + .02F, 0);
        float eclair = lin(t, NAISSANCE - .02F, 0, NAISSANCE + .06F, .8F, NAISSANCE + .6F, 0);
        float point = lin(t, SILENCE - .2F, 0, SILENCE, .9F, NAISSANCE - .15F, .5F, NAISSANCE, 1, NAISSANCE + .1F, 0);
        float aura = presenceNoyau(t) * (.32F + .3F * pulsation(t));
        d.debut("lueur");
        lueurNoyau(doux(t, 1.2F, .6F, 2.6F, 1.3F, SILENCE, .15F), OR, braise);
        lueurNoyau(doux(t, 1.2F, .2F, 2.6F, .45F, SILENCE, .08F), BLANC, braise * .8F);
        lueurNoyau(.4F + 1.6F * lisse((t - NAISSANCE) / .5F), OR, eclair);
        lueurNoyau(.08F, BLANC, point);
        lueurNoyau(rayonNoyau(t) * 3.6F, OR, aura);
        d.fin();
    }

    private void lueurNoyau(float rayon, int rgb, float force) {
        if (force > 0) {
            d.lueur(noyau.x, noyau.y, noyau.z, rayon, argb(rgb, force * recul(noyau, .6F, 1.4F)));
        }
    }

    private static float ombreSilence(float t) {
        return doux(t, SILENCE - .4F, 0, SILENCE + .05F, 1, NAISSANCE - .05F, 1, NAISSANCE + .3F, 0);
    }

    /** Ombre brune autour du centre pendant le silence, puis derrière le noyau pour que son or se détache du ciel. */
    private void penombre(float t) {
        float braise = lin(t, 1.2F, 0, 2.4F, .5F, SILENCE - .1F, 0);
        float ecrin = presenceNoyau(t) * .6F;
        d.debut("lueur");
        d.lueur(noyau.x, noyau.y, noyau.z, 1.3F, Dessin.ombre(OR_SOMBRE, braise));
        d.lueur(noyau.x, noyau.y, noyau.z, 1.9F, Dessin.ombre(OMBRE, .85F * ombreSilence(t)));
        d.lueur(noyau.x, noyau.y, noyau.z, rayonNoyau(t) * 3.2F, Dessin.ombre(OR_SOMBRE, ecrin * recul(noyau, .6F, 1.4F)));
        d.fin();
    }

    // ------------------------------------------------------------------ noyau

    /** Au retour, le noyau plonge d'abord : à la première personne, il sort par le bas de l'écran avant d'être trop près. */
    private void placerNoyau(float t) {
        float retour = lisse((t - RETOUR) / (ENTREE - RETOUR));
        noyau.set(0, NOYAU_Y * (1 - retour), Mth.lerp(retour, NOYAU_Z, DANTIAN) - .25F * sin(Mth.PI * retour) * (1 - retour));
        vue.set(d.camera).sub(noyau).normalize();
        cote.set(d.ecranY).cross(vue).normalize();
        haut.set(vue).cross(cote);
        lumiere.set(vue).mul(.55F).fma(.75F, haut).fma(-.5F, cote).normalize();
    }

    private static float presenceNoyau(float t) {
        return lisse((t - NAISSANCE) / .15F) * (1 - lisse((t - ENTREE + .15F) / .15F));
    }

    /** Battement : une contraction, puis la libération de l'onde. */
    private static float pulsation(float t) {
        return lin(t, ONDE - .3F, 0, ONDE - .06F, -.6F, ONDE + .06F, 1, ONDE + .55F, 0);
    }

    private static float rayonNoyau(float t) {
        float croissance = doux(t, NAISSANCE, 0, NAISSANCE + .18F, 1.2F, NAISSANCE + .4F, 1, RETOUR, 1, ENTREE, .6F);
        return RAYON_NOYAU * croissance * (1 + .28F * pulsation(t));
    }

    /** Sphère d'or : corps opaque ombré, puis veines sombres qui coulent à sa surface. */
    private void noyau(float t) {
        float force = presenceNoyau(t) * recul(noyau, .75F, 1.1F);
        if (force <= 0) {
            return;
        }
        float eclat = .16F * Math.max(0, pulsation(t)) + .25F * (1 - lisse((t - NAISSANCE) / .5F));
        RenderSystem.depthMask(true);
        d.debutCouleur();
        calotte(t, force, eclat, false);
        d.fin();
        RenderSystem.depthMask(false);
        Dessin.absorbant();
        d.debut("energie");
        calotte(t, force, eclat, true);
        d.fin();
        Dessin.translucide();
    }

    /** Demi-sphère tournée vers la caméra : la moitié cachée n'est pas tracée et le contour reste rond. */
    private void calotte(float t, float force, float eclat, boolean veines) {
        float r = rayonNoyau(t) * (veines ? 1.006F : 1);
        for (int j = 0; j < COURONNES_NOYAU; j++) {
            for (int i = 0; i < SECTEURS_NOYAU; i++) {
                pointNoyau(t, r, i, j, force, eclat, veines);
                pointNoyau(t, r, i + 1, j, force, eclat, veines);
                pointNoyau(t, r, i + 1, j + 1, force, eclat, veines);
                pointNoyau(t, r, i, j + 1, force, eclat, veines);
            }
        }
    }

    private void pointNoyau(float t, float r, int i, int j, float force, float eclat, boolean veines) {
        float a = Mth.TWO_PI * i / SECTEURS_NOYAU;
        float b = Mth.HALF_PI * j / COURONNES_NOYAU;
        normale.set(vue).mul(cos(b)).fma(sin(b) * cos(a), cote).fma(sin(b) * sin(a), haut);
        p.set(noyau).fma(r, normale);
        if (veines) {
            float tour = .7F * t;
            float x = normale.x * cos(tour) - normale.y * sin(tour);
            float y = normale.x * sin(tour) + normale.y * cos(tour);
            float veine = normale.z + .18F * sin(4 * x + 1.5F * t) + .3F * y;
            d.point(p.x, p.y, p.z, .12F * x + .05F * t, .55F * veine, Dessin.ombre(OR_SOMBRE, .5F * force));
        } else {
            float jour = Math.max(0, normale.dot(lumiere));
            float bord = puis(sin(b), 5);
            d.point(p, argb(metal(.2F + .58F * jour + .16F * bord + eclat), force));
        }
    }

    /** Reflet net sur le métal. */
    private void reflet(float t) {
        float force = presenceNoyau(t) * recul(noyau, .75F, 1.1F);
        if (force <= 0) {
            return;
        }
        float r = rayonNoyau(t);
        p.set(lumiere).add(vue).normalize().mul(r).add(noyau).fma(.15F * r, vue);
        d.debut("lueur");
        d.lueur(p.x, p.y, p.z, r * .6F, argb(OR_CLAIR, .55F * force));
        d.lueur(p.x, p.y, p.z, r * .28F, argb(BLANC, force));
        d.fin();
    }

    // ------------------------------------------------------------------ révolutions

    /** Les neuf anneaux : fil de métal ombré, ou sa lueur. Fermés, ils restent gravés sur le noyau. */
    private void anneaux(float t, boolean corps) {
        if (t < PREMIER_ANNEAU || t >= ENTREE) {
            return;
        }
        if (corps) {
            d.debutCouleur();
        } else {
            d.debut("halo");
        }
        for (Anneau n : anneaux) {
            float u = (t - n.debut) / FERMETURE;
            float scelle = lin(u, .9F, 0, 1, 1, 1.7F, 0);
            float force = lisse(u / .4F) * presenceNoyau(t);
            if (force <= 0 || !corps && u >= 1.7F) {
                continue;
            }
            float ferme = puis(borne(u), 2.4F);
            float r = Mth.lerp(ferme, .85F, rayonNoyau(t) * 1.015F);
            float largeur = corps ? Mth.lerp(ferme, .011F, .0045F) : Mth.lerp(ferme, .045F, .03F);
            float tour = .7F * t + 1.6F * (1 - ferme);
            tournerAnneau(n, tour);
            int cotes = ferme < 1 ? COTES_ANNEAU : COTES_GRAVURE;
            for (int i = 0; i < cotes; i++) {
                if (ferme < 1 || faceCamera((i + .5F) / cotes)) {
                    bordAnneau(n, t, r, (float) i / cotes, largeur, force, scelle, corps, false);
                    bordAnneau(n, t, r, (i + 1F) / cotes, largeur, force, scelle, corps, true);
                }
            }
        }
        d.fin();
    }

    private void tournerAnneau(Anneau n, float tour) {
        axeU.set(n.u).rotateZ(tour);
        axeV.set(n.v).rotateZ(tour);
    }

    /** Vrai si ce point d'un anneau gravé ({@code tour} de 0 à 1) est du côté visible du noyau. */
    private boolean faceCamera(float tour) {
        float a = Mth.TWO_PI * tour;
        return cos(a) * axeU.dot(vue) + sin(a) * axeV.dot(vue) > -.05F;
    }

    private void bordAnneau(Anneau n, float t, float r, float tour, float largeur, float force, float scelle, boolean corps,
                            boolean retour) {
        float a = Mth.TWO_PI * tour;
        normale.set(axeU).mul(cos(a)).fma(sin(a), axeV);
        p.set(noyau).fma(r, normale);
        axe.set(axeU).mul(-sin(a)).fma(cos(a), axeV).cross(q.set(d.camera).sub(p));
        axe.normalize(largeur);
        float opacite = force * recul(p, .75F, 1.2F);
        float brillance = .56F + .24F * sin(2 * a + 5 * t + n.phase) + .4F * scelle;
        int c = corps ? argb(metal(brillance), opacite) : argb(OR, opacite * (.25F + .5F * scelle));
        float sens = retour ? 1 : -1;
        bande(sens, retour ? 1 : 0, c, corps);
        bande(-sens, retour ? 0 : 1, c, corps);
    }

    /** Un bord de bande, à {@code sens} fois {@link #axe} du point {@link #p}. */
    private void bande(float sens, float u, int c, boolean uni) {
        if (uni) {
            d.point(p.x + sens * axe.x, p.y + sens * axe.y, p.z + sens * axe.z, c);
        } else {
            d.point(p.x + sens * axe.x, p.y + sens * axe.y, p.z + sens * axe.z, u, .5F, c);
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

    private static float forceOnde(float t) {
        return lin(t, ONDE, 0, ONDE + .06F, 1, ONDE + .6F, .8F, ONDE + DUREE_ONDE, 0);
    }

    /** L'onde naît du noyau, puis se recentre sur le joueur en grandissant. */
    private void centreOnde(float t, Vector3f sortie) {
        float part = lisse(rayonOnde(t) / RAYON_ONDE);
        sortie.set(0, NOYAU_Y * (1 - part), Mth.lerp(part, NOYAU_Z, DANTIAN));
    }

    /** Coque presque transparente de face, dorée sur les bords. */
    private void onde(float t, boolean corps) {
        float force = forceOnde(t);
        if (force <= 0) {
            return;
        }
        d.debut("energie");
        for (int j = 0; j < COURONNES_ONDE; j++) {
            for (int i = 0; i < SECTEURS_ONDE; i++) {
                pointOnde(t, i, j, force, corps);
                pointOnde(t, i + 1, j, force, corps);
                pointOnde(t, i + 1, j + 1, force, corps);
                pointOnde(t, i, j + 1, force, corps);
            }
        }
        d.fin();
    }

    private void pointOnde(float t, int i, int j, float force, boolean corps) {
        float a = Mth.TWO_PI * i / SECTEURS_ONDE;
        float b = Mth.PI * j / COURONNES_ONDE;
        normale.set(sin(b) * cos(a), sin(b) * sin(a), cos(b));
        centreOnde(t, p);
        p.fma(rayonOnde(t), normale);
        float face = Math.abs(normale.dot(q.set(d.camera).sub(p).normalize()));
        float alpha = force * (.12F + .4F * puis(1 - face, 2)) * sin(b) * recul(p, .8F, 2.6F);
        d.point(p.x, p.y, p.z, 3F * i / SECTEURS_ONDE, 1.5F * j / COURONNES_ONDE - .4F * t,
            corps ? Dessin.ombre(OR_SOMBRE, 1.3F * alpha) : argb(OR, alpha));
    }

    /** Contour net de la sphère vue de l'extérieur, et ligne où elle coupe le sol. */
    private void contourOnde(float t, boolean corps) {
        float force = forceOnde(t);
        if (force <= 0) {
            return;
        }
        d.debut("halo");
        centreOnde(t, centre);
        float r = rayonOnde(t);
        regard.set(d.camera).sub(centre);
        float distance = regard.length();
        float dehors = lisse((distance - r) / .8F);
        if (dehors > 0) {
            float rapport = r / distance;
            regard.normalize();
            axeU.set(d.ecranY).cross(regard).normalize();
            axeV.set(regard).cross(axeU);
            q.set(centre).fma(r * rapport, regard);
            cercle(q.x, q.y, q.z, r * Mth.sqrt(1 - rapport * rapport), force * dehors, corps);
        }
        float sol = r * r - (centre.z - SOL) * (centre.z - SOL);
        if (sol > 0) {
            axeU.set(1, 0, 0);
            axeV.set(0, 1, 0);
            cercle(centre.x, centre.y, SOL, Mth.sqrt(sol), .7F * force * lisse(sol), corps);
        }
        d.fin();
    }

    private void cercle(float x, float y, float z, float r, float force, boolean corps) {
        for (int i = 0; i < COTES_CONTOUR; i++) {
            bordCercle(x, y, z, r, i, force, corps, false);
            bordCercle(x, y, z, r, i + 1, force, corps, true);
        }
    }

    private void bordCercle(float x, float y, float z, float r, int i, float force, boolean corps, boolean retour) {
        float a = Mth.TWO_PI * i / COTES_CONTOUR;
        p.set(x, y, z).fma(r * cos(a), axeU).fma(r * sin(a), axeV);
        axe.set(axeU).mul(-sin(a)).fma(cos(a), axeV).cross(normale.set(d.camera).sub(p));
        axe.normalize(.02F + .02F * r);
        float vif = force * recul(p, 1, 2.4F);
        int c = corps ? Dessin.ombre(OR_SOMBRE, .8F * vif) : argb(OR, .7F * vif);
        float sens = retour ? 1 : -1;
        bande(sens, retour ? 1 : 0, c, false);
        bande(-sens, retour ? 0 : 1, c, false);
    }

    private void paillettes(float t) {
        for (Paillette e : paillettes) {
            float u = (t - e.naissance) / e.duree;
            if (u <= 0 || u >= 1) {
                continue;
            }
            float vie = lisse(u / .12F) * (1 - lisse((u - .4F) / .6F));
            float eclat = .55F + .45F * sin(10 * t + e.phase);
            p.set(e.rayon * cos(e.angle), e.rayon * sin(e.angle), e.hauteur - e.chute * u);
            d.pixel(p.x, p.y, p.z, tailleVue(e.taille * vie), 1, argb(metal(.55F + .4F * eclat), vie * recul(p, .7F, 1.4F)));
        }
    }

    // ------------------------------------------------------------------ minerais

    /** Les minerais touchés par l'onde brillent à travers la pierre, puis s'éteignent. */
    private void minerais(float t) {
        if (minerais.isEmpty()) {
            return;
        }
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 droite = d.monde(Vec3.ZERO, 1, 0, 0);
        Vec3 arriere = d.monde(Vec3.ZERO, 0, 1, 0);
        RenderSystem.disableDepthTest();
        d.debutCouleur();
        for (Minerai m : minerais) {
            float u = t - ONDE - passageOnde(m.distance);
            float force = lin(u, 0, 0, .12F, 1, .5F, .8F, 1.15F, 0);
            if (force > 0) {
                Vec3 ecart = m.centre.subtract(camera);
                p.set((float) ecart.dot(droite), (float) ecart.dot(arriere), (float) ecart.y).add(d.camera);
                for (Direction face : Direction.values()) {
                    faceMinerai(face, droite, arriere, force * recul(p, .8F, 1.8F));
                }
            }
        }
        d.fin();
        RenderSystem.enableDepthTest();
    }

    /** Face d'un bloc centré en {@link #p} : un cadre clair et un fond d'or léger, si elle est tournée vers la caméra. */
    private void faceMinerai(Direction face, Vec3 droite, Vec3 arriere, float force) {
        versScene(face, droite, arriere, normale);
        q.set(p).fma(.505F, normale);
        if (axe.set(d.camera).sub(q).dot(normale) <= 0) {
            return;
        }
        versScene(face.getAxis().isVertical() ? Direction.EAST : Direction.UP, droite, arriere, axeU);
        axeV.set(normale).cross(axeU);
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

    private static void versScene(Direction dir, Vec3 droite, Vec3 arriere, Vector3f sortie) {
        sortie.set((float) (droite.x * dir.getStepX() + droite.z * dir.getStepZ()),
            (float) (arriere.x * dir.getStepX() + arriere.z * dir.getStepZ()), dir.getStepY());
    }

    // ------------------------------------------------------------------ fin

    /** Chaleur au dantian quand le noyau est entré, avancée hors du corps vers la caméra. */
    private void lueurFinale(float t, boolean corps) {
        p.set(d.camera).sub(0, 0, DANTIAN);
        float distance = p.length();
        float force = borne(distance - 1) * doux(t, ENTREE - .3F, 0, ENTREE, 1, ENTREE + .2F, .8F, DUREE - .05F, 0);
        if (force <= 0) {
            return;
        }
        p.mul(.45F / distance);
        float rayon = doux(t, ENTREE - .3F, .3F, ENTREE + .1F, 1.15F, DUREE, .7F);
        d.debut("lueur");
        d.lueur(p.x, p.y, DANTIAN + p.z, rayon, corps ? Dessin.ombre(OR_SOMBRE, .7F * force) : argb(OR, .6F * force));
        d.lueur(p.x, p.y, DANTIAN + p.z, rayon * .35F, corps ? 0 : argb(OR_CLAIR, .5F * force));
        d.fin();
    }
}
