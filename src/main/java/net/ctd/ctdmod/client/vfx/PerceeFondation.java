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
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Transition vers le royaume 4 : Foundation Establishment. Le Qi se comprime autour du corps et des runes remontent
 * les jambes ; un immense diagramme s'ouvre au sol et une pagode de lumière s'élève derrière le joueur ; une épée
 * spirituelle descend dans son dos et il quitte le sol au milieu de lames de Qi ; tout se résorbe en une explosion
 * cyan, dont il redescend sur une plateforme de Qi.
 */
final class PerceeFondation extends Percee {

    private static final int BLEU_NUIT = 0x0B2C5E;
    private static final int BLEU = 0x2A7CF0;
    private static final int CYAN = 0x35D3FF;
    private static final int CYAN_PALE = 0xB8F4FF;
    private static final int OR = 0xFFC45A;
    /** Les textures de runes sont dorées, donc pauvres en bleu : ce bleu, ajouté {@link #PASSES_RUNES} fois, donne du cyan. */
    private static final int ENCRE_CYAN = 0x2A58FF;
    private static final int PASSES_RUNES = 3;
    /** Teinte laissée au fond sous les runes : tout le bleu, un peu de vert, plus de rouge. */
    private static final int OMBRE_RUNES = 0x0050FF;

    private static final float DUREE = 12;
    private static final float DIAGRAMME = 2.3F;
    private static final float PAGODE = 2.8F;
    private static final float FIN_PAGODE = 4.75F;
    private static final float EPEE = 5;
    private static final float LAMES = 5.5F;
    private static final float ONDE = 6.75F;
    private static final float RAPPEL = 7.3F;
    private static final float EXPLOSION = 7.75F;
    private static final float ATTERRISSAGE = 9;

    private static final float LEVITATION = .65F;
    private static final float EPAISSEUR_PLATEFORME = .14F;
    private static final float RAYON_PLATEFORME = 1.35F;

    private static final int COTES_CERCLE = 40;
    private static final int COTES_GAINE = 16;
    private static final int RANGS_GAINE = 6;

    private static final int NB_RUNES_JAMBE = 5;
    /** Place des douze caractères dans « runes_branches » : distance au centre et demi-côté, en part de texture. */
    private static final float RAYON_RUNE = .425F;
    private static final float DEMI_RUNE = .048F;
    private static final int NB_CARACTERES = 12;

    private static final int NB_MOTES = 80;
    private static final int NB_ETINCELLES = 90;
    private static final int NB_FILAMENTS = 10;
    private static final int POINTS_FILAMENT = 12;
    private static final int NB_LAMES = 7;
    private static final int NB_RAYONS = 18;

    private static final int NB_ETAGES = 6;
    private static final float RECUL_PAGODE = 4.2F;
    private static final float LACET_PAGODE = .38F;
    private static final float SOCLE_PAGODE = .3F;
    /** Découpe d'un bord de toit, du milieu vers les coins relevés. */
    private static final float[] BORD_TOIT = {-1, -.72F, 0, .72F, 1};
    private static final float[] PENTE_TOIT = {0, .5F, 1};

    private static final Map<Integer, Son> SONS = Map.of(
        2, new Son(SoundEvents.AMETHYST_BLOCK_RESONATE, .8F, .6F),
        22, new Son(SoundEvents.BEACON_AMBIENT, .9F, 1.5F),
        47, new Son(SoundEvents.END_PORTAL_FRAME_FILL, .9F, .5F),
        58, new Son(SoundEvents.BELL_RESONATE, .7F, .8F),
        101, new Son(SoundEvents.TRIDENT_RETURN, 1, .6F),
        135, new Son(SoundEvents.WARDEN_SONIC_BOOM, .45F, 1.5F),
        155, new Son(SoundEvents.BEACON_ACTIVATE, 1, 1.4F),
        180, new Son(SoundEvents.AMETHYST_BLOCK_CHIME, 1, .7F));

    /** Grain de Qi : {@code angle}, {@code rayon} et {@code hauteur} de départ, puis sa vitesse verticale. */
    private record Grain(float debut, float vie, float angle, float rayon, float hauteur, float vitesse, float taille, int rgb) {
    }

    private record Rayon(Vector3f direction, float longueur, float retard) {
    }

    private final List<Grain> motes = new ArrayList<>();
    private final List<Grain> etincelles = new ArrayList<>();
    private final List<Rayon> rayons = new ArrayList<>();
    private final float[] anglesFilaments = new float[NB_FILAMENTS];
    private final int[] caracteres = new int[2 * NB_RUNES_JAMBE];

    /** Vrai pendant le passage sombre qui donne du corps aux lignes de lumière sur un fond clair. */
    private boolean contreJour;

    private final Vector3f[] filament = points(POINTS_FILAMENT);
    private final Vector3f[] coins = points(4);
    private final Vector3f dantian = new Vector3f();
    private final Vector3f centre = new Vector3f();
    private final Vector3f u = new Vector3f();
    private final Vector3f v = new Vector3f();
    private final Vector3f p = new Vector3f();
    private final Vector3f q = new Vector3f();
    private final Vector3f vue = new Vector3f();
    private final Vector3f cote = new Vector3f();

    /** Épée en cours de tracé : garde, axes (largeur, épaisseur, vers la pointe), taille, opacité, part apparue. */
    private final Vector3f garde = new Vector3f();
    private final Vector3f large = new Vector3f();
    private final Vector3f epais = new Vector3f();
    private final Vector3f pointe = new Vector3f();
    private float taille;
    private float opacite;
    private float apparue;

    PerceeFondation(Player joueur, long graine) {
        super(joueur, graine);
        for (int i = 0; i < NB_MOTES; i++) {
            motes.add(new Grain(entre(0, 3.6F), entre(.9F, 1.5F), entre(0, Mth.TWO_PI), entre(1.8F, 3.4F), entre(.1F, 2.6F), 0,
                entre(.022F, .042F), i % 6 == 0 ? OR : i % 2 == 0 ? CYAN_PALE : CYAN));
        }
        for (int i = 0; i < NB_ETINCELLES; i++) {
            etincelles.add(new Grain(EXPLOSION + entre(.05F, 2.1F), entre(1.1F, 2), entre(0, Mth.TWO_PI), entre(.45F, 2.3F),
                entre(0, .3F), entre(.8F, 1.7F), entre(.018F, .036F), i % 5 == 0 ? OR : i % 2 == 0 ? CYAN_PALE : CYAN));
        }
        for (int i = 0; i < NB_RAYONS; i++) {
            float a = Mth.TWO_PI * (i + entre(-.3F, .3F)) / NB_RAYONS;
            float z = entre(-.25F, .9F);
            rayons.add(new Rayon(new Vector3f(cos(a), sin(a), z).normalize(), entre(2.2F, 4), entre(0, .12F)));
        }
        for (int i = 0; i < NB_FILAMENTS; i++) {
            anglesFilaments[i] = Mth.TWO_PI * (i + entre(-.3F, .3F)) / NB_FILAMENTS;
        }
        for (int i = 0; i < caracteres.length; i++) {
            caracteres[i] = hasard.nextInt(NB_CARACTERES);
        }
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

    @Override
    Cadre cadre(float t) {
        float fin = finScene();
        return new Cadre(
            doux(t, 0, 0, 1.6F, -22, 4.6F, 14, 6.4F, 24, fin, 0),
            doux(t, 0, 8, 1.6F, 12, 3.4F, 15, 4.6F, 13, 6, 5, 7.6F, 9, fin, 8),
            doux(t, 0, 4, 1.4F, 3.1F, 2.2F, 3.3F, 3.5F, 6.9F, 4.7F, 6.9F, 6, 4.9F, 7.6F, 5.2F, fin, 4),
            doux(t, 0, 1.1F, 1.4F, .8F, 2.2F, .9F, 3.5F, 2.6F, 4.7F, 2.7F, 6, 2.3F, 7.6F, 1.7F, fin, 1.1F));
    }

    @Override
    float elevation(float t) {
        float souffle = .04F * sin(2.4F * t) * lin(t, 6.2F, 0, 6.6F, 1, 7.6F, 1, 8.1F, 0);
        return souffle + doux(t, 5.2F, 0, 6.3F, LEVITATION, 8.1F, LEVITATION, ATTERRISSAGE, EPAISSEUR_PLATEFORME,
            ATTERRISSAGE + .1F, EPAISSEUR_PLATEFORME, 10.4F, 0);
    }

    @Override
    void poser(PlayerModel<?> m, float t) {
        float concentre = doux(t, .1F, 0, .9F, 1, 2.3F, 1, 3.1F, 0);
        incliner(m.rightArm, concentre, -.75F, -.55F, 0);
        incliner(m.leftArm, concentre, -.75F, .55F, 0);
        incliner(m.head, concentre, .3F, 0, 0);
        float ouvert = doux(t, 2.4F, 0, 3.4F, .55F, 5.2F, .55F, 6.3F, 1, 8.1F, 1, 8.9F, 0);
        incliner(m.rightArm, ouvert, -.15F, 0, .75F);
        incliner(m.leftArm, ouvert, -.15F, 0, -.75F);
        incliner(m.head, ouvert, -.22F, 0, 0);
        float leve = doux(t, 5.2F, 0, 6.3F, 1, 8.2F, 1, ATTERRISSAGE, 0);
        incliner(m.rightLeg, leve, .1F, 0, .05F);
        incliner(m.leftLeg, leve, .32F, 0, -.05F);
        // Sceau de l'épée : une main levée devant la poitrine, l'autre dans le dos.
        float sceau = doux(t, 8.3F, 0, 9.1F, 1, 10.6F, 1, 11.6F, 0);
        incliner(m.rightArm, sceau, -1.5F, -.5F, 0);
        incliner(m.leftArm, sceau, .55F, 0, .22F);
    }

    private static void incliner(ModelPart membre, float force, float x, float y, float z) {
        membre.xRot = Mth.lerp(force, membre.xRot, x);
        membre.yRot = Mth.lerp(force, membre.yRot, y);
        membre.zRot = Mth.lerp(force, membre.zRot, z);
    }

    @Override
    int brume(float t) {
        return argb(BLEU_NUIT, doux(t, 0, 0, 1.6F, .45F, 3, .7F, 7.4F, .7F, 9.5F, .25F, 11.5F, 0));
    }

    @Override
    int voile(float t) {
        return argb(CYAN_PALE, lin(t, EXPLOSION - .05F, 0, EXPLOSION + .1F, .3F, EXPLOSION + .6F, 0));
    }

    @Override
    float secousse(float t) {
        float chantier = lin(t, DIAGRAMME, 0, DIAGRAMME + .2F, .14F, FIN_PAGODE - .6F, .08F, FIN_PAGODE, 0);
        float onde = lin(t, ONDE - .02F, 0, ONDE + .06F, .3F, ONDE + .5F, 0);
        return Math.max(Math.max(chantier, onde), lin(t, EXPLOSION - .02F, 0, EXPLOSION + .06F, .45F, EXPLOSION + .7F, 0));
    }

    /** Poussière du sol soulevée par le passage de l'onde. */
    @Override
    void tick(int tick) {
        float t = tick / 20F;
        if (joueur == null || d == null || t < ONDE || t > ONDE + .5F) {
            return;
        }
        BlockState sol = joueur.level().getBlockState(joueur.getOnPos());
        if (sol.getRenderShape() == RenderShape.INVISIBLE) {
            sol = Blocks.STONE.defaultBlockState();
        }
        BlockParticleOption miettes = new BlockParticleOption(ParticleTypes.BLOCK, sol);
        for (int i = 0; i < 12; i++) {
            float a = entre(0, Mth.TWO_PI);
            float r = rayonOnde(t);
            Vec3 lieu = d.monde(joueur.position(), r * cos(a), r * sin(a), .1F);
            joueur.level().addParticle(miettes, lieu.x, lieu.y, lieu.z, 0, entre(.1F, .25F), 0);
        }
    }

    // ------------------------------------------------------------------ rendu

    @Override
    void dessiner(float t) {
        corps.point(d, Membre.TORSE, 0, 10, -3, dantian);
        diagramme(t);
        plateforme(t);

        Dessin.translucide();
        d.debutCouleur();
        volumes(t);
        d.fin();
        Dessin.absorbant();
        contreJour = true;
        d.debut("halo");
        lignes(t);
        d.fin();
        contreJour = false;
        Dessin.additif();
        d.debut("halo");
        lignes(t);
        d.fin();

        anneauxInclines(t);
        energie(t);
        runesDesJambes(t);
        silhouetteDeQi(t);
        d.debutCouleur();
        grains(t);
        d.fin();
        lueurs(t);
    }

    private void volumes(float t) {
        for (int e = 0; e < NB_ETAGES; e++) {
            facesEtage(e, t);
        }
        if (preparerEpee(t)) {
            facesEpee();
        }
        for (int i = 0; i < NB_LAMES; i++) {
            if (preparerLame(i, t)) {
                facesEpee();
            }
        }
        flancPlateforme(t);
    }

    /** Lignes de lumière, tracées deux fois : en ombre bleue, puis en lumière. */
    private void lignes(float t) {
        cerclesDesPieds(t);
        cadreDuDiagramme(t);
        for (int e = 0; e < NB_ETAGES; e++) {
            aretesEtage(e, t);
        }
        fleche(t);
        filaments(t);
        if (preparerEpee(t)) {
            aretesEpee(.05F);
        }
        for (int i = 0; i < NB_LAMES; i++) {
            if (preparerLame(i, t)) {
                aretesEpee(.028F);
            }
        }
        frontDeLOnde(t);
        rayons(t);
        bordPlateforme(t);
    }

    /** Efface ce qui passe tout près de la caméra : de 0 (collé) à 1. */
    private float recul(float x, float y, float z) {
        return lisse((d.camera.distance(x, y, z) - 1) / .8F);
    }

    private int teinte(int rgb, float alpha) {
        return contreJour ? Dessin.ombre(BLEU_NUIT, .75F * alpha) : argb(rgb, alpha);
    }

    /** Trait droit tourné vers la caméra. */
    private void trait(Vector3f a, Vector3f b, float largeur, int ca, int cb) {
        vue.set(d.camera).sub(a);
        cote.set(b).sub(a).cross(vue);
        if (cote.lengthSquared() < 1e-10F) {
            return;
        }
        cote.normalize(largeur);
        d.point(a.x - cote.x, a.y - cote.y, a.z - cote.z, 0, .5F, ca);
        d.point(b.x - cote.x, b.y - cote.y, b.z - cote.z, 0, .5F, cb);
        d.point(b.x + cote.x, b.y + cote.y, b.z + cote.z, 1, .5F, cb);
        d.point(a.x + cote.x, a.y + cote.y, a.z + cote.z, 1, .5F, ca);
    }

    /** Cercle horizontal ; {@code couche} et {@code debout} : demi-largeurs de sa bande plate et de sa bande verticale. */
    private void cercle(float r, float z, float couche, float debout, int rgb, float alpha) {
        if (alpha <= .004F) {
            return;
        }
        int n = Math.min(56, 24 + (int) (8 * r));
        for (int i = 0; i < n; i++) {
            float a0 = Mth.TWO_PI * i / n;
            float a1 = Mth.TWO_PI * (i + 1) / n;
            float x0 = cos(a0);
            float y0 = sin(a0);
            float x1 = cos(a1);
            float y1 = sin(a1);
            int c0 = teinte(rgb, alpha * recul(r * x0, r * y0, z));
            int c1 = teinte(rgb, alpha * recul(r * x1, r * y1, z));
            d.point((r - couche) * x0, (r - couche) * y0, z, 0, .5F, c0);
            d.point((r - couche) * x1, (r - couche) * y1, z, 0, .5F, c1);
            d.point((r + couche) * x1, (r + couche) * y1, z, 1, .5F, c1);
            d.point((r + couche) * x0, (r + couche) * y0, z, 1, .5F, c0);
            if (debout > 0) {
                d.point(r * x0, r * y0, z - debout, 0, .5F, c0);
                d.point(r * x1, r * y1, z - debout, 0, .5F, c1);
                d.point(r * x1, r * y1, z + debout, 1, .5F, c1);
                d.point(r * x0, r * y0, z + debout, 1, .5F, c0);
            }
        }
    }

    /** Anneau de runes cyan, dans le plan des demi-axes {@link #u} et {@link #v}, autour de {@link #centre}. */
    private void anneau(String texture, float rotation, float alpha) {
        if (alpha <= .004F) {
            return;
        }
        p.set(u).mul(cos(rotation)).add(q.set(v).mul(sin(rotation)));
        q.set(v).mul(cos(rotation)).sub(vue.set(u).mul(sin(rotation)));
        Dessin.absorbant();
        d.debut(texture);
        d.plaque(centre, p, q, 0, 0, 1, 1, Dessin.ombre(OMBRE_RUNES, .85F * alpha));
        d.fin();
        Dessin.additif();
        d.debut(texture);
        for (int i = 0; i < PASSES_RUNES; i++) {
            d.plaque(centre, p, q, 0, 0, 1, 1, argb(ENCRE_CYAN, alpha));
        }
        d.fin();
    }

    // ---- 1. compression du Qi

    private static float forceAura(float t) {
        return doux(t, 0, 0, .5F, .25F, 2.2F, 1, 3.2F, .5F, 5, .45F, 6.4F, .7F, EXPLOSION, 1, 9.5F, .5F, DUREE - .1F, 0);
    }

    /** Cercles d'énergie qui se resserrent l'un après l'autre autour des pieds. */
    private void cerclesDesPieds(float t) {
        for (int i = 0; i < 4; i++) {
            float k = borne((t - .35F - .32F * i) / .9F);
            float force = lisse(k * 2) * (1 - lisse((t - DIAGRAMME) / .5F));
            float r = Mth.lerp(1 - puis(1 - k, 3), 2.6F, .5F + .3F * i);
            cercle(r + .03F * sin(4 * t + i), .03F + .005F * i, .09F, .05F, i == 2 ? OR : CYAN, .85F * force);
        }
    }

    /** Runes plaquées sur l'avant et l'extérieur des jambes, qui montent des pieds aux hanches. */
    private void runesDesJambes(float t) {
        float force = lin(t, .7F, 0, 1.1F, 1, 2.5F, 1, 3, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        for (int passe = 0; passe <= PASSES_RUNES; passe++) {
            if (passe == 0) {
                Dessin.absorbant();
            }
            if (passe < 2) {
                d.debut("runes_branches");
            }
            for (int i = 0; i < caracteres.length; i++) {
                float k = fract(.55F * t + (float) (i / 2) / NB_RUNES_JAMBE + (i % 2) * .1F);
                float bord = lisse(k * 6) * lisse((1 - k) * 6);
                runeDeJambe(i, 12.5F - 13 * k, passe == 0 ? Dessin.ombre(OMBRE_RUNES, .9F * force * bord) : argb(ENCRE_CYAN, force * bord));
            }
            if (passe == 0 || passe == PASSES_RUNES) {
                d.fin();
                Dessin.additif();
            }
        }
    }

    private void runeDeJambe(int i, float hauteur, int couleur) {
        Membre jambe = i % 2 == 0 ? Membre.JAMBE_DROITE : Membre.JAMBE_GAUCHE;
        float dehors = i % 2 == 0 ? -1 : 1;
        float angle = Mth.TWO_PI * caracteres[i] / NB_CARACTERES;
        corps.point(d, jambe, 0, hauteur, -2.5F, centre);
        rune(corps.point(d, jambe, 1.9F, hauteur, -2.5F, u).sub(centre), corps.point(d, jambe, 0, hauteur - 1.9F, -2.5F, v).sub(centre), angle, couleur);
        corps.point(d, jambe, dehors * 2.5F, hauteur, 0, centre);
        rune(corps.point(d, jambe, dehors * 2.5F, hauteur, dehors * 1.9F, u).sub(centre),
            corps.point(d, jambe, dehors * 2.5F, hauteur - 1.9F, 0, v).sub(centre), angle, couleur);
    }

    /** Un caractère de « runes_branches », redressé : {@code angle} est sa place sur le cercle, depuis le haut. */
    private void rune(Vector3f droite, Vector3f haut, float angle, int couleur) {
        for (int i = 0; i < 4; i++) {
            float x = i == 0 || i == 3 ? -1 : 1;
            float y = i < 2 ? -1 : 1;
            float r = RAYON_RUNE + DEMI_RUNE * y;
            float tu = .5F + r * sin(angle) + DEMI_RUNE * x * cos(angle);
            float tv = .5F - r * cos(angle) + DEMI_RUNE * x * sin(angle);
            d.point(centre.x + droite.x * x + haut.x * y, centre.y + droite.y * x + haut.y * y, centre.z + droite.z * x + haut.z * y, tu, tv, couleur);
        }
    }

    /** Aura, colonne, onde et sphère de l'explosion : surfaces de Qi mouvant, d'abord en teinte puis en lumière. */
    private void energie(float t) {
        Dessin.absorbant();
        contreJour = true;
        d.debut("energie");
        nappes(t);
        d.fin();
        contreJour = false;
        Dessin.additif();
        d.debut("energie");
        nappes(t);
        d.fin();
    }

    private void nappes(float t) {
        float sol = elevation(t);
        if (!premierePersonne) {
            float aura = forceAura(t);
            float ampleur = .8F + .25F * aura;
            gaine(sol, sol + 1.7F + .75F * aura, k -> ampleur * (.3F + .34F * sin(Math.PI * puis(k, .7F))) * (1 - .6F * k * k * k), 1.3F * t, .55F,
                k -> aura * (1 - k * k));
        }
        float colonne = doux(t, 1, 0, 2.3F, 1, 3.6F, 0);
        float hauteur = 6.5F * lisse((t - 1) / 1.5F);
        gaine(0, .2F + hauteur, k -> 1.05F + .3F * puis(1 - k, 6) + .06F * sin(9 * k - 5 * t), .8F * t, .35F,
            k -> .5F * colonne * (1 - k));
        nappeDeLOnde(t);
        float e = (t - EXPLOSION + .05F) / 1;
        if (e > 0 && e < 1) {
            float r = .9F + 2 * (1 - puis(1 - e, 3));
            float milieu = sol + 1;
            gaine(milieu - r, milieu + r, k -> r * 2 * Mth.sqrt(Math.max(0, k * (1 - k))), .5F * t, .4F,
                k -> lisse(e * 8) * (1 - lisse(e)));
        }
    }

    /**
     * Surface de révolution autour du joueur, plus dense sur ses contours, où la texture monte. Ses rangs se resserrent
     * aux deux bouts, pour que les sphères restent rondes.
     *
     * @param rayon   rayon selon la hauteur (0 en bas, 1 en haut)
     * @param defile  décalage de la texture, en tours
     * @param echelle répétitions de la texture par bloc de hauteur
     * @param force   opacité selon la hauteur
     */
    private void gaine(float bas, float haut, Dessin.Largeur rayon, float defile, float echelle, Dessin.Largeur force) {
        if (force.a(.3F) <= .004F) {
            return;
        }
        for (int j = 0; j < RANGS_GAINE; j++) {
            float k0 = .5F - .5F * cos(Math.PI * j / RANGS_GAINE);
            float k1 = .5F - .5F * cos(Math.PI * (j + 1) / RANGS_GAINE);
            float z0 = Mth.lerp(k0, bas, haut);
            float z1 = Mth.lerp(k1, bas, haut);
            float r0 = rayon.a(k0);
            float r1 = rayon.a(k1);
            float f0 = force.a(k0);
            float f1 = force.a(k1);
            for (int i = 0; i < COTES_GAINE; i++) {
                pointGaine(i, r0, z0, defile, echelle, f0);
                pointGaine(i + 1, r0, z0, defile, echelle, f0);
                pointGaine(i + 1, r1, z1, defile, echelle, f1);
                pointGaine(i, r1, z1, defile, echelle, f1);
            }
        }
    }

    private void pointGaine(int i, float r, float z, float defile, float echelle, float force) {
        float a = Mth.TWO_PI * i / COTES_GAINE;
        float x = r * cos(a);
        float y = r * sin(a);
        vue.set(d.camera).sub(x, y, z).normalize();
        float face = Math.abs(vue.x * cos(a) + vue.y * sin(a));
        d.point(x, y, z, 2F * i / COTES_GAINE, defile - echelle * z, teinte(CYAN, force * (1 - .75F * face) * recul(x, y, z)));
    }

    /**
     * Le corps s'emplit de Qi : contour cyan, plus vif à la fin de la compression et pendant l'explosion. Sa peau est
     * un peu éclairée, pour qu'il reste lisible la nuit au milieu de la lumière.
     */
    private void silhouetteDeQi(float t) {
        float force = lin(t, .3F, 0, 2.2F, .4F, 3, .12F, 6.3F, .2F, EXPLOSION - .05F, .3F, EXPLOSION + .12F, .85F, EXPLOSION + 1, .15F, 10, .1F, 11.5F, 0);
        float eclairage = lin(t, .5F, 0, 2.2F, .3F, 9, .3F, 11, 0);
        if (!premierePersonne) {
            float echelle = 1.03F;
            centre.set(0, 0, (1 - echelle) * (elevation(t) + .9F));
            corps.silhouette(d, centre, echelle, true, argb(0xFFFFFF, eclairage));
            corps.silhouette(d, centre, echelle, false, argb(CYAN, force));
        }
    }

    // ---- 2. construction de la fondation

    private static float forceDiagramme(float t) {
        return lin(t, DIAGRAMME, 0, DIAGRAMME + .8F, 1, FIN_PAGODE, .9F, 6, .55F, RAPPEL, .55F, EXPLOSION + .1F, 0);
    }

    /** Immense diagramme au sol : quatre anneaux emboîtés, qui s'ouvrent du centre et tournent en sens opposés. */
    private void diagramme(float t) {
        float force = forceDiagramme(t);
        anneauAuSol("runes_branches", 1.8F, .3F, 0, t, force);
        anneauAuSol("runes_etoile", 2.8F, -.22F, 1, t, force);
        anneauAuSol("runes_trigrammes", 4.35F, .16F, 2, t, force);
        anneauAuSol("runes_mille", 5.7F, -.12F, 3, t, force);
    }

    private static float ouverture(int rang, float t) {
        return 1 - puis(1 - borne((t - DIAGRAMME - .14F * rang) / .8F), 3);
    }

    private void anneauAuSol(String texture, float rayon, float vitesse, int rang, float t, float force) {
        float k = ouverture(rang, t);
        float r = rayon * (.25F + .75F * k);
        centre.set(0, 0, .02F + .008F * rang);
        u.set(r, 0, 0);
        v.set(0, r, 0);
        anneau(texture, vitesse * (t + 4 * k), force * k);
    }

    private void cadreDuDiagramme(float t) {
        float force = forceDiagramme(t);
        float k = ouverture(3, t);
        cercle(5.75F * (.25F + .75F * k), .05F, .13F, 0, CYAN, .8F * force * k);
        cercle(2.8F * (.25F + .75F * ouverture(1, t)), .05F, .07F, 0, OR, .6F * force * k);
    }

    /** Trois anneaux spirituels inclinés autour du corps, chacun dans son sens. */
    private void anneauxInclines(float t) {
        anneauIncline("dao_trigrammes", 1.75F, .3F, .7F, 0, t);
        anneauIncline("runes_mille", 2.3F, -.42F, -.55F, 1, t);
        anneauIncline("runes_branches", 2.75F, .9F, .4F, 2, t);
    }

    private void anneauIncline(String texture, float rayon, float inclinaison, float vitesse, int rang, float t) {
        float debut = DIAGRAMME + .35F + .2F * rang;
        float k = lisse((t - debut) / .7F);
        float force = k * (1 - lisse((t - 4.9F - .12F * rang) / .6F));
        float azimut = .35F * vitesse * t + 2 * rang;
        float r = rayon * (1.5F - .5F * k);
        centre.set(0, 0, 1.15F);
        u.set(r, 0, 0).rotateY(inclinaison).rotateZ(azimut);
        v.set(0, r, 0).rotateY(inclinaison).rotateZ(azimut);
        anneau(texture, vitesse * t, .8F * force);
    }

    /** Filaments aspirés du bord du diagramme jusqu'au Dantian, parcourus d'éclats. */
    private void filaments(float t) {
        float force = lin(t, DIAGRAMME + .5F, 0, DIAGRAMME + 1.1F, 1, 5.3F, 1, 6, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        for (int i = 0; i < NB_FILAMENTS; i++) {
            float a = anglesFilaments[i] + .12F * t;
            float z = 1.6F + .9F * sin(2.4F * i);
            for (int j = 0; j < POINTS_FILAMENT; j++) {
                float k = j / (POINTS_FILAMENT - 1F);
                float w0 = (1 - k) * (1 - k);
                float w1 = 2 * k * (1 - k);
                filament[j].set(4.3F * cos(a), 4.3F * sin(a), .05F).mul(w0)
                    .add(p.set(2.2F * cos(a + .9F), 2.2F * sin(a + .9F), z).mul(w1)).add(p.set(dantian).mul(k * k));
            }
            float tete = fract(.75F * t + .37F * i) * 1.3F;
            int rgb = i % 4 == 0 ? OR : CYAN;
            float eclat = force;
            d.ruban(filament, k -> .1F * (1 - .6F * k), k -> teinte(rgb, eclat * borne(k * 5) * (.5F + .5F * puis(borne(1 - Math.abs(tete - k) * 3.5F), 2))));
        }
    }

    // ---- pagode

    private static float largeurMur(int e) {
        return 1.2F - .16F * e;
    }

    private static float hauteurMur(int e) {
        return .72F - .045F * e;
    }

    private static float hauteurToit(int e) {
        return .44F - .02F * e;
    }

    private static float basEtage(int e) {
        float z = SOCLE_PAGODE;
        for (int i = 0; i < e; i++) {
            z += hauteurMur(i) + hauteurToit(i);
        }
        return z;
    }

    /** Présence d'un étage : posé de bas en haut, effacé de haut en bas. */
    private float presenceEtage(int e, float t) {
        return lisse((t - PAGODE - .19F * e) / .4F) * (1 - lisse((t - FIN_PAGODE - .07F * (NB_ETAGES - 1 - e)) / .55F));
    }

    /** L'étage descend se poser sur le précédent, puis s'envole en s'effaçant. */
    private float decalageEtage(int e, float t) {
        return .7F * (1 - lisse((t - PAGODE - .19F * e) / .4F)) + .6F * lisse((t - FIN_PAGODE - .07F * (NB_ETAGES - 1 - e)) / .55F);
    }

    /** Point d'une façade de la pagode : {@code x} le long de la façade, {@code y} son éloignement de l'axe. */
    private Vector3f facade(int face, float x, float y, float z, Vector3f sortie) {
        return sortie.set(x, y, z).rotateZ(LACET_PAGODE + Mth.HALF_PI * face).add(0, RECUL_PAGODE, 0);
    }

    /** Point du toit : {@code s} le long du bord (-1 à 1), {@code r} du faîte (0) au bord (1) ; coins relevés. */
    private Vector3f toit(int e, int face, float s, float r, float z, Vector3f sortie) {
        float demi = Mth.lerp(r, .85F * largeurMur(e + 1), 1.6F * largeurMur(e));
        float pente = hauteurToit(e) * puis(1 - r, 1.7F);
        float releve = .34F * r * r * Math.abs(s * s * s);
        return facade(face, s * demi, demi, z + hauteurMur(e) + pente + releve - .06F * r, sortie);
    }

    private void facesEtage(int e, float t) {
        float force = presenceEtage(e, t);
        if (force <= .01F) {
            return;
        }
        float z = basEtage(e) + decalageEtage(e, t);
        float w = largeurMur(e);
        for (int face = 0; face < 4; face++) {
            int bas = argb(BLEU, .5F * force);
            int haut = argb(BLEU_NUIT, .6F * force);
            mur(face, -w, w, w, z, z + hauteurMur(e), bas, haut);
            mur(face, -.24F * w, .24F * w, w + .02F, z + .06F, z + .72F * hauteurMur(e), argb(OR, .75F * force), argb(OR, .4F * force));
            for (int j = 1; j < PENTE_TOIT.length; j++) {
                int dessus = argb(j == 1 ? CYAN : BLEU, (j == 1 ? .4F : .5F) * force);
                int dessous = argb(j == 1 ? BLEU : CYAN, .5F * force);
                for (int i = 1; i < BORD_TOIT.length; i++) {
                    d.point(toit(e, face, BORD_TOIT[i - 1], PENTE_TOIT[j - 1], z, p), dessus);
                    d.point(toit(e, face, BORD_TOIT[i], PENTE_TOIT[j - 1], z, p), dessus);
                    d.point(toit(e, face, BORD_TOIT[i], PENTE_TOIT[j], z, p), dessous);
                    d.point(toit(e, face, BORD_TOIT[i - 1], PENTE_TOIT[j], z, p), dessous);
                }
            }
        }
    }

    private void mur(int face, float x0, float x1, float y, float z0, float z1, int bas, int haut) {
        d.point(facade(face, x0, y, z0, p), bas);
        d.point(facade(face, x1, y, z0, p), bas);
        d.point(facade(face, x1, y, z1, p), haut);
        d.point(facade(face, x0, y, z1, p), haut);
    }

    private void aretesEtage(int e, float t) {
        float force = presenceEtage(e, t);
        if (force <= .01F) {
            return;
        }
        float z = basEtage(e) + decalageEtage(e, t);
        float w = largeurMur(e);
        float h = hauteurMur(e);
        int vif = teinte(CYAN_PALE, .85F * force);
        int moyen = teinte(CYAN, .7F * force);
        for (int face = 0; face < 4; face++) {
            for (int i = 1; i < BORD_TOIT.length; i++) {
                trait(toit(e, face, BORD_TOIT[i - 1], 1, z, p), toit(e, face, BORD_TOIT[i], 1, z, q), .055F, vif, vif);
            }
            for (int j = 1; j < PENTE_TOIT.length; j++) {
                trait(toit(e, face, 1, PENTE_TOIT[j - 1], z, p), toit(e, face, 1, PENTE_TOIT[j], z, q), .05F, vif, vif);
            }
            trait(facade(face, w, w, z, p), facade(face, w, w, z + h, q), .045F, moyen, moyen);
            trait(facade(face, -1.1F * w, 1.1F * w, z, p), facade(face, 1.1F * w, 1.1F * w, z, q), .045F, moyen, moyen);
        }
    }

    /** Flèche dorée au sommet de la pagode. */
    private void fleche(float t) {
        int dernier = NB_ETAGES - 1;
        float force = presenceEtage(dernier, t);
        if (force <= .01F) {
            return;
        }
        float z = basEtage(NB_ETAGES) + decalageEtage(dernier, t) - .05F;
        int or = teinte(OR, force);
        trait(p.set(0, RECUL_PAGODE, z), q.set(0, RECUL_PAGODE, z + 1), .09F, or, teinte(OR, .3F * force));
        for (int i = 0; i < 3; i++) {
            float l = .26F - .06F * i;
            u.set(d.ecranX).mul(l);
            p.set(-u.x, RECUL_PAGODE - u.y, z + .25F + .2F * i);
            q.set(u.x, RECUL_PAGODE + u.y, z + .25F + .2F * i);
            trait(p, q, .05F, or, or);
        }
    }

    // ---- 3. éveil de l'épée

    /** Grande épée spirituelle, pointe en bas, derrière le joueur. */
    private boolean preparerEpee(float t) {
        float k = lisse((t - EPEE) / 1);
        opacite = k * (1 - lisse((t - RAPPEL) / (EXPLOSION - RAPPEL)));
        apparue = k;
        taille = 4.5F;
        garde.set(0, 1.3F, 4.35F + 1.6F * puis(1 - k, 2) + .06F * sin(2 * t));
        pointe.set(0, 0, -1);
        large.set(1, 0, 0).rotateZ(.1F * sin(1.3F * t));
        pointe.cross(large, epais);
        return opacite > .01F;
    }

    /** Lame de Qi en orbite ; au rappel, toutes rentrent dans le corps du joueur. */
    private boolean preparerLame(int i, float t) {
        float k = lisse((t - LAMES - .09F * i) / .5F);
        float rappel = puis(borne((t - RAPPEL) / (EXPLOSION - RAPPEL)), 2);
        float a = Mth.TWO_PI * i / NB_LAMES + 1.1F * (t - LAMES) + 1.5F * rappel;
        float r = Mth.lerp(rappel, 1.9F, .1F) * (.4F + .6F * k);
        opacite = k * (1 - lisse((rappel - .6F) / .4F)) * recul(r * cos(a), r * sin(a), 1.5F);
        apparue = 1;
        taille = 1.25F * (1 - .5F * rappel);
        garde.set(r * cos(a), r * sin(a), elevation(t) + 1.45F + .16F * sin(2.2F * t + 1.9F * i));
        large.set(-sin(a), cos(a), 0);
        pointe.set(0, 0, -1).add(large.x * -.28F, large.y * -.28F, 0).normalize();
        large.sub(p.set(pointe).mul(large.dot(pointe))).normalize();
        pointe.cross(large, epais);
        return opacite > .01F && !premierePersonne;
    }

    /** Point de l'épée : largeur, épaisseur, et distance à la garde vers la pointe, en part de sa taille. */
    private Vector3f surEpee(float l, float e, float s, Vector3f sortie) {
        return sortie.set(garde).add(large.x * l * taille + epais.x * e * taille + pointe.x * s * taille,
            large.y * l * taille + epais.y * e * taille + pointe.y * s * taille,
            large.z * l * taille + epais.z * e * taille + pointe.z * s * taille);
    }

    /** L'épée apparaît du pommeau vers la pointe. */
    private float force(float s) {
        return opacite * borne((apparue * 1.4F - s - .24F) / .4F);
    }

    private void facesEpee() {
        for (int dos = -1; dos <= 1; dos += 2) {
            for (int bord = -1; bord <= 1; bord += 2) {
                int rgb = bord * dos > 0 ? CYAN : BLEU;
                float alpha = bord * dos > 0 ? .5F : .62F;
                pan(bord * .058F, 0, dos * .016F, 0, .62F, rgb, alpha);
                pan(bord * .058F, bord * .058F, dos * .016F, .62F, .76F, rgb, alpha);
            }
            pan(-.017F, .017F, dos * .014F, -.19F, -.02F, BLEU, .8F);
        }
    }

    /** Pan de lame du tranchant {@code l0} à l'arête centrale {@code l1} ; le bout se referme si les deux sont égaux. */
    private void pan(float l0, float l1, float e, float s0, float s1, int rgb, float alpha) {
        boolean bout = l0 == l1;
        int c0 = argb(rgb, alpha * force(s0));
        int c1 = argb(rgb, alpha * force(s1));
        float arete = bout ? 0 : l1;
        float bord = l0 == -l1 ? e : 0;
        d.point(surEpee(l0, bord, s0, p), c0);
        d.point(surEpee(arete, e, s0, p), c0);
        d.point(surEpee(arete, bout ? 0 : e, s1, p), c1);
        d.point(surEpee(bout ? 0 : l0, bord, s1, p), c1);
    }

    private void aretesEpee(float largeur) {
        for (int bord = -1; bord <= 1; bord += 2) {
            ligneEpee(bord * .058F, 0, bord * .058F, .62F, largeur, CYAN_PALE, .9F);
            ligneEpee(bord * .058F, .62F, 0, .76F, largeur, CYAN_PALE, .9F);
            ligneEpee(0, 0, bord * .13F, -.03F, 1.7F * largeur, OR, 1);
            ligneEpee(bord * .13F, -.03F, bord * .15F, .015F, 1.3F * largeur, OR, 1);
            ligneEpee(bord * .017F, -.02F, bord * .017F, -.19F, .7F * largeur, CYAN, .8F);
        }
        ligneEpee(0, .02F, 0, .74F, .7F * largeur, CYAN, .8F);
        ligneEpee(-.03F, -.205F, .03F, -.205F, 1.8F * largeur, OR, 1);
    }

    private void ligneEpee(float l0, float s0, float l1, float s1, float largeur, int rgb, float alpha) {
        trait(surEpee(l0, 0, s0, p), surEpee(l1, 0, s1, q), largeur, teinte(rgb, alpha * force(s0)), teinte(rgb, alpha * force(s1)));
    }

    private static float rayonOnde(float t) {
        return .4F + 9.5F * (1 - puis(1 - borne((t - ONDE) / 1.1F), 2));
    }

    private static float forceOnde(float t) {
        return lin(t, ONDE, 0, ONDE + .06F, 1, ONDE + .4F, .8F, ONDE + 1.1F, 0);
    }

    private static float hauteurOnde(float t) {
        return LEVITATION + .75F - .35F * borne((t - ONDE) / 1.1F);
    }

    private void frontDeLOnde(float t) {
        float force = forceOnde(t);
        float r = rayonOnde(t);
        cercle(r, hauteurOnde(t), .3F, .2F, CYAN, .9F * force);
        cercle(r, hauteurOnde(t), .1F, 0, CYAN_PALE, .8F * force);
        cercle(.75F * r, hauteurOnde(t), .14F, 0, BLEU, .7F * force);
    }

    /** Traîne de l'onde : couronne plate qui s'épaissit vers le front. */
    private void nappeDeLOnde(float t) {
        float force = .65F * forceOnde(t);
        if (force <= .004F) {
            return;
        }
        float dehors = rayonOnde(t);
        float dedans = .35F * dehors;
        float z = hauteurOnde(t);
        for (int i = 0; i < COTES_CERCLE; i++) {
            pointOnde(i, dedans, z, 0);
            pointOnde(i + 1, dedans, z, 0);
            pointOnde(i + 1, dehors, z, force);
            pointOnde(i, dehors, z, force);
        }
    }

    private void pointOnde(int i, float r, float z, float force) {
        float a = Mth.TWO_PI * i / COTES_CERCLE;
        float x = r * cos(a);
        float y = r * sin(a);
        d.point(x, y, z, 4F * i / COTES_CERCLE, .12F * r, teinte(CYAN, force * recul(x, y, z)));
    }

    // ---- 4. fondation établie

    private void rayons(float t) {
        for (Rayon rayon : rayons) {
            float k = (t - EXPLOSION - rayon.retard) / .75F;
            if (k <= 0 || k >= 1) {
                continue;
            }
            float elan = 1 - puis(1 - k, 3);
            p.set(rayon.direction).mul(.3F + rayon.longueur * elan * .55F).add(0, 0, LEVITATION + 1);
            q.set(rayon.direction).mul(.5F + rayon.longueur * elan).add(0, 0, LEVITATION + 1);
            float force = (1 - k) * recul(q.x, q.y, q.z);
            trait(p, q, .07F * (1 - .5F * k), teinte(CYAN, 0), teinte(CYAN_PALE, force));
        }
    }

    private static float forcePlateforme(float t) {
        return lisse((t - EXPLOSION - .1F) / .4F) * (1 - lisse((t - ATTERRISSAGE - .4F) / 1.7F));
    }

    private static float rayonPlateforme(float t) {
        return RAYON_PLATEFORME * (.3F + .7F * lisse((t - EXPLOSION - .1F) / .5F));
    }

    /** Dessus de la plateforme, toujours sous les pieds : nappe de Qi, étoile à huit branches et runes. */
    private void plateforme(float t) {
        float force = forcePlateforme(t);
        if (force <= .004F) {
            return;
        }
        float r = rayonPlateforme(t);
        float z = elevation(t) + .012F;
        Dessin.translucide();
        d.debutCouleur();
        for (int i = 0; i < COTES_CERCLE; i += 2) {
            d.point(0, 0, z, argb(CYAN, .3F * force));
            for (int j = 0; j <= 2; j++) {
                float a = Mth.TWO_PI * (i + j) / COTES_CERCLE;
                d.point(r * cos(a), r * sin(a), z, argb(BLEU, .65F * force));
            }
        }
        d.fin();
        centre.set(0, 0, z + .008F);
        u.set(r, 0, 0);
        v.set(0, r, 0);
        anneau("runes_branches", .35F * t, force);
        u.mul(.74F);
        v.mul(.74F);
        centre.z += .006F;
        anneau("runes_etoile", -.5F * t, .8F * force);
    }

    private void flancPlateforme(float t) {
        float force = forcePlateforme(t);
        if (force <= .004F) {
            return;
        }
        float r = rayonPlateforme(t);
        float haut = elevation(t) + .01F;
        float bas = Math.max(.01F, haut - EPAISSEUR_PLATEFORME);
        int c0 = argb(BLEU_NUIT, .7F * force);
        int c1 = argb(CYAN, .7F * force);
        for (int i = 0; i < COTES_CERCLE; i++) {
            float a0 = Mth.TWO_PI * i / COTES_CERCLE;
            float a1 = Mth.TWO_PI * (i + 1) / COTES_CERCLE;
            d.point(.94F * r * cos(a0), .94F * r * sin(a0), bas, c0);
            d.point(.94F * r * cos(a1), .94F * r * sin(a1), bas, c0);
            d.point(r * cos(a1), r * sin(a1), haut, c1);
            d.point(r * cos(a0), r * sin(a0), haut, c1);
        }
    }

    private void bordPlateforme(float t) {
        cercle(rayonPlateforme(t), elevation(t) + .03F, .06F, .04F, CYAN_PALE, .9F * forcePlateforme(t));
    }

    // ---- grains et lueurs

    private void grains(float t) {
        for (Grain g : motes) {
            float k = (t - g.debut) / g.vie;
            if (k > 0 && k < 1) {
                float reste = 1 - k * k;
                float a = g.angle + 1.6F * k;
                grain(g, dantian.x + g.rayon * reste * cos(a), dantian.y + g.rayon * reste * sin(a), Mth.lerp(k * k, g.hauteur, dantian.z), 1,
                    lisse(k * 4) * lisse((1 - k) * 6));
            }
        }
        for (Grain g : etincelles) {
            float s = t - g.debut;
            float k = s / g.vie;
            if (k > 0 && k < 1) {
                float a = g.angle + .5F * s;
                float r = g.rayon * (1 + .15F * k);
                grain(g, r * cos(a), r * sin(a), g.hauteur + g.vitesse * s, 5, lisse(k * 6) * lisse((1 - k) * 2) * (1 - lisse((t - 10.5F) / 1.4F)));
            }
        }
    }

    private void grain(Grain g, float x, float y, float z, float etire, float force) {
        float alpha = force * lisse((d.camera.distance(x, y, z) - 1.8F) / 1.2F);
        d.pixel(x, y, z, 1.8F * g.taille, etire, argb(g.rgb == OR ? OR : BLEU, .22F * alpha));
        d.pixel(x, y, z, g.taille, etire, argb(g.rgb, alpha));
    }

    private void lueurs(float t) {
        d.debut("lueur");
        float sol = lin(t, .2F, 0, 2, .35F, 3, .3F, FIN_PAGODE, .25F, RAPPEL, .2F, EXPLOSION + .1F, .6F, 9.5F, .25F, 11.6F, 0);
        d.plaque(centre.set(0, 0, .015F), u.set(3.2F, 0, 0), v.set(0, 3.2F, 0), 0, 0, 1, 1, argb(BLEU, sol));
        if (!premierePersonne) {
            float ventre = lin(t, 1.4F, 0, 2.4F, .5F, 5.2F, .75F, 6, .2F, RAPPEL, .25F, EXPLOSION, .9F, EXPLOSION + .5F, 0);
            vue.set(d.camera).sub(dantian).normalize(.15F);
            d.lueur(dantian.x + vue.x, dantian.y + vue.y, dantian.z + vue.z, .32F, argb(CYAN, ventre));
            float eclat = lin(t, EXPLOSION - .08F, 0, EXPLOSION + .1F, 1, EXPLOSION + .8F, 0);
            vue.set(d.camera).sub(0, 0, LEVITATION + 1).normalize(.7F);
            float r = 1 + 2.4F * (1 - puis(1 - borne((t - EXPLOSION) / .6F), 2));
            d.lueur(vue.x, vue.y, LEVITATION + 1 + vue.z, r, argb(BLEU, .8F * eclat));
            d.lueur(vue.x, vue.y, LEVITATION + 1 + vue.z, .6F * r, argb(CYAN, .8F * eclat));
        }
        d.fin();
    }
}
