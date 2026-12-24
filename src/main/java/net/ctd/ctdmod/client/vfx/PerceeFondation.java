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
 * Transition vers le royaume 4 : Foundation Establishment. Le Qi se comprime dans le Dantian et circule dans les
 * membres ; un immense diagramme s'ouvre au sol et une pagode de lumière s'élève derrière le joueur ; porté par une
 * plateforme de Qi, il monte puis s'élance dans le ciel, et redescend se poser au centre d'une dernière explosion.
 */
final class PerceeFondation extends Percee {

    private static final int BLEU_NUIT = 0x0B2C5E;
    private static final int BLEU = 0x2A7CF0;
    private static final int CYAN = 0x35D3FF;
    private static final int CYAN_PALE = 0xB8F4FF;
    private static final int OR = 0xFFC45A;
    private static final int OMBRE_OR = 0x4A2C08;
    /** Les textures de runes sont dorées, donc pauvres en bleu : ce bleu, ajouté {@link #PASSES_RUNES} fois, donne du cyan. */
    private static final int ENCRE_CYAN = 0x2A58FF;
    private static final int PASSES_RUNES = 3;
    /** Teinte laissée au fond sous les runes : tout le bleu, un peu de vert, plus de rouge. */
    private static final int OMBRE_RUNES = 0x0050FF;

    private static final float DUREE = Transition.duree(4);
    private static final float DIAGRAMME = 2.3F;
    private static final float PAGODE = 2.8F;
    private static final float FIN_PAGODE = 4.6F;
    private static final float ENVOL = 5.1F;
    private static final float ONDE = 5.85F;
    private static final float ELAN = 7;
    private static final float FINALE = 9.65F;
    private static final float ATTERRISSAGE = 9.9F;

    private static final float SURVOL = .16F;
    private static final float PALIER = 1.5F;
    private static final float SOMMET = 5;
    private static final float EPAISSEUR_PLATEFORME = .14F;
    private static final float RAYON_PLATEFORME = 1.35F;

    private static final int COTES_CERCLE = 40;
    private static final int COTES_GAINE = 16;
    private static final int RANGS_GAINE = 6;

    private static final int NB_MOTES = 60;
    private static final int NB_FILAMENTS = 8;
    private static final int POINTS_FILAMENT = 10;
    private static final int POINTS_COURANT = 13;
    private static final int POINTS_ANNEAU = 19;
    private static final int NB_SILLAGES = 8;
    private static final int NB_REFLETS = 3;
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
        24, new Son(SoundEvents.BEACON_AMBIENT, .9F, 1.5F),
        47, new Son(SoundEvents.END_PORTAL_FRAME_FILL, .9F, .5F),
        58, new Son(SoundEvents.BELL_RESONATE, .7F, .8F),
        103, new Son(SoundEvents.BEACON_ACTIVATE, .9F, 1.4F),
        139, new Son(SoundEvents.TRIDENT_RIPTIDE_3.value(), .9F, .8F),
        193, new Son(SoundEvents.WARDEN_SONIC_BOOM, .5F, 1.5F),
        204, new Son(SoundEvents.AMETHYST_BLOCK_CHIME, 1, .7F));

    private static final Membre[] MEMBRES = {Membre.BRAS_DROIT, Membre.BRAS_GAUCHE, Membre.JAMBE_DROITE, Membre.JAMBE_GAUCHE};

    /** Grain de Qi : {@code angle}, {@code rayon} et {@code hauteur} de départ, puis sa vitesse verticale. */
    private record Grain(float debut, float vie, float angle, float rayon, float hauteur, float vitesse, float taille, int rgb) {
    }

    private record Rayon(Vector3f direction, float longueur, float retard) {
    }

    private final List<Grain> motes = new ArrayList<>();
    private final List<Grain> etincelles = new ArrayList<>();
    private final List<Rayon> rayons = new ArrayList<>();
    private final float[] anglesFilaments = new float[NB_FILAMENTS];

    /** Vrai pendant le passage sombre qui donne du corps aux lignes de lumière sur un fond clair. */
    private boolean contreJour;

    private final Vector3f[] filament = points(POINTS_FILAMENT);
    private final Vector3f[] courant = points(POINTS_COURANT);
    private final Vector3f[] boucle = points(POINTS_ANNEAU);
    private final Vector3f[] sillage = points(10);
    private final Vector3f dantian = new Vector3f();
    private final Vector3f centre = new Vector3f();
    private final Vector3f u = new Vector3f();
    private final Vector3f v = new Vector3f();
    private final Vector3f p = new Vector3f();
    private final Vector3f q = new Vector3f();
    private final Vector3f vue = new Vector3f();
    private final Vector3f cote = new Vector3f();

    PerceeFondation(Player joueur, long graine) {
        super(joueur, graine);
        for (int i = 0; i < NB_MOTES; i++) {
            motes.add(new Grain(entre(0, 1.7F), entre(.8F, 1.3F), entre(0, Mth.TWO_PI), entre(1.6F, 3), entre(.1F, 2.6F), 0,
                entre(.022F, .042F), teinteDeGrain(i)));
        }
        etincelles(50, DIAGRAMME + .2F, 4.6F, .8F, 4.8F);
        etincelles(70, FINALE, 11, .5F, 2.4F);
        for (int i = 0; i < NB_RAYONS; i++) {
            float a = Mth.TWO_PI * (i + entre(-.3F, .3F)) / NB_RAYONS;
            float z = entre(-.25F, .9F);
            rayons.add(new Rayon(new Vector3f(cos(a), sin(a), z).normalize(), entre(2.2F, 4), entre(0, .12F)));
        }
        for (int i = 0; i < NB_FILAMENTS; i++) {
            anglesFilaments[i] = Mth.TWO_PI * (i + entre(-.3F, .3F)) / NB_FILAMENTS;
        }
    }

    private static int teinteDeGrain(int i) {
        return i % 4 == 0 ? OR : i % 2 == 0 ? CYAN_PALE : CYAN;
    }

    /** Grains qui montent du sol, nés entre {@code debut} et {@code fin} entre les rayons {@code r0} et {@code r1}. */
    private void etincelles(int nombre, float debut, float fin, float r0, float r1) {
        for (int i = 0; i < nombre; i++) {
            etincelles.add(new Grain(entre(debut, fin), entre(1, 1.6F), entre(0, Mth.TWO_PI), entre(r0, r1), entre(0, .3F),
                entre(.8F, 1.8F), entre(.018F, .036F), teinteDeGrain(i)));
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

    /** À l'élan, le cadre laisse filer le joueur vers le haut, puis le rattrape en gardant le sol en vue. */
    @Override
    Cadre cadre(float t) {
        float fin = finScene();
        return new Cadre(
            doux(t, 0, 0, 1.6F, -22, 4.5F, 12, 6.8F, 22, 8.2F, 26, fin, 0),
            doux(t, 0, 8, 1.6F, 12, 3.4F, 15, 4.5F, 13, 6.5F, 10, 8, 6, fin, 8),
            doux(t, 0, 4, 1.4F, 3.1F, 2.2F, 3.3F, 3.5F, 6.9F, 4.6F, 6.9F, 5.9F, 4.8F, ELAN, 5.6F, 7.8F, 6.9F, fin, 4),
            doux(t, 0, 1.1F, 1.4F, .9F, 2.2F, 1, 3.5F, 2.6F, 4.6F, 2.7F, 5.6F, 1.7F, 6.7F, 2.3F, ELAN + .1F, 2.7F, 7.9F, 4.7F, fin, 1.1F));
    }

    /** Survol, montée sur la plateforme, brusque élan, puis lente redescente. */
    @Override
    float elevation(float t) {
        float souffle = .035F * sin(2.6F * t) * lin(t, 2, 0, 2.6F, 1, 4.8F, 1, 5.2F, 0, 7.4F, 0, 7.7F, 1, 8, 0);
        return souffle + doux(t, 1.3F, 0, 2.3F, SURVOL, ENVOL + .2F, SURVOL, 6.8F, PALIER, ELAN, PALIER,
            ELAN + .42F, SOMMET - .1F, 7.8F, SOMMET, ATTERRISSAGE, 0);
    }

    @Override
    void poser(PlayerModel<?> m, float t) {
        // Le Qi se comprime entre les mains.
        incliner(m, doux(t, .1F, 0, .9F, 1, 2.2F, 1, 3, 0), .3F, -.75F, -.55F, 0, -.75F, .55F, 0);
        // Bras ouverts, tête levée vers le ciel.
        incliner(m, doux(t, 2.4F, 0, 3.4F, .7F, 5, .7F, 6.2F, 0), -.22F, -.15F, 0, .75F, -.15F, 0, -.75F);
        // Vol : buste droit, bras en arrière le long du corps, jambes serrées.
        float vol = doux(t, 5.4F, 0, 6.6F, .6F, ELAN + .1F, 1, 7.8F, 1, 8.6F, 0);
        incliner(m, vol, -.1F, .55F, 0, .16F, .55F, 0, -.16F);
        jambes(m, vol, .1F, .1F);
        // Redescente, un genou en avant.
        float descente = doux(t, 7.9F, 0, 8.6F, 1, 9.4F, 1, ATTERRISSAGE + .1F, 0);
        incliner(m, descente, .15F, -.2F, 0, .6F, -.2F, 0, -.6F);
        jambes(m, descente, -.2F, .22F);
        // Sceau final : une main levée devant la poitrine, l'autre dans le dos.
        incliner(m, doux(t, 9.5F, 0, 10.2F, 1, 11.6F, 1, 12.4F, 0), 0, -1.5F, -.5F, 0, .55F, 0, .22F);
    }

    /** Rapproche la tête et les bras de la pose donnée : tête, bras droit (x, y, z), bras gauche (x, y, z). */
    private static void incliner(PlayerModel<?> m, float force, float tete, float dx, float dy, float dz, float gx, float gy, float gz) {
        incliner(m.head, force, tete, 0, 0);
        incliner(m.rightArm, force, dx, dy, dz);
        incliner(m.leftArm, force, gx, gy, gz);
    }

    private static void jambes(PlayerModel<?> m, float force, float droite, float gauche) {
        incliner(m.rightLeg, force, droite, 0, 0);
        incliner(m.leftLeg, force, gauche, 0, 0);
    }

    private static void incliner(ModelPart membre, float force, float x, float y, float z) {
        membre.xRot = Mth.lerp(force, membre.xRot, x);
        membre.yRot = Mth.lerp(force, membre.yRot, y);
        membre.zRot = Mth.lerp(force, membre.zRot, z);
    }

    @Override
    int brume(float t) {
        return argb(BLEU_NUIT, doux(t, 0, 0, 1.6F, .45F, 3, .7F, 5.5F, .7F, 7.5F, .5F, 10, .4F, 12.4F, 0));
    }

    @Override
    int voile(float t) {
        return argb(CYAN_PALE, lin(t, FINALE - .05F, 0, FINALE + .1F, .3F, FINALE + .6F, 0));
    }

    @Override
    float secousse(float t) {
        float chantier = lin(t, DIAGRAMME, 0, DIAGRAMME + .2F, .14F, FIN_PAGODE - .6F, .08F, FIN_PAGODE, 0);
        return Math.max(Math.max(chantier, choc(t, ONDE, .15F)), Math.max(choc(t, ELAN, .45F), choc(t, FINALE, .4F)));
    }

    private static float choc(float t, float debut, float force) {
        return lin(t, debut - .02F, 0, debut + .06F, force, debut + .6F, 0);
    }

    /** Poussière du sol soulevée par la dernière explosion. */
    @Override
    void tick(int tick) {
        float t = tick / 20F;
        if (joueur == null || d == null || t < FINALE || t > FINALE + .5F) {
            return;
        }
        BlockState sol = joueur.level().getBlockState(joueur.getOnPos());
        if (sol.getRenderShape() == RenderShape.INVISIBLE) {
            sol = Blocks.STONE.defaultBlockState();
        }
        BlockParticleOption miettes = new BlockParticleOption(ParticleTypes.BLOCK, sol);
        for (int i = 0; i < 12; i++) {
            float a = entre(0, Mth.TWO_PI);
            float r = rayonOnde(t - FINALE);
            Vec3 lieu = d.monde(joueur.position(), r * cos(a), r * sin(a), .1F);
            joueur.level().addParticle(miettes, lieu.x, lieu.y, lieu.z, 0, entre(.1F, .25F), 0);
        }
    }

    // ------------------------------------------------------------------ rendu

    @Override
    void dessiner(float t) {
        corps.point(d, Membre.TORSE, 0, 10, -3, dantian);
        cerclesRuniques(t);
        diagramme(t);
        symboleDeFormation(t);
        plateforme(t);

        Dessin.translucide();
        d.debutCouleur();
        for (int e = 0; e < NB_ETAGES; e++) {
            facesEtage(e, t);
        }
        flancPlateforme(t);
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
        silhouetteDeQi(t);
        d.debutCouleur();
        grains(t);
        d.fin();
        lueurs(t);
    }

    /** Lignes de lumière, tracées deux fois : en ombre, puis en lumière. */
    private void lignes(float t) {
        cerclesDesPieds(t);
        cadreDuDiagramme(t);
        for (int e = 0; e < NB_ETAGES; e++) {
            aretesEtage(e, t);
        }
        fleche(t);
        filaments(t);
        courants(t);
        front(t, ONDE, hauteurOnde());
        front(t, FINALE, .3F);
        anneauxDesJambes(t);
        trainee(t);
        bordPlateforme(t);
        rayons(t);
    }

    /** Efface ce qui passe tout près de la caméra : de 0 (collé) à 1. */
    private float recul(float x, float y, float z) {
        return lisse((d.camera.distance(x, y, z) - 1) / .8F);
    }

    private int teinte(int rgb, float alpha) {
        return contreJour ? Dessin.ombre(rgb == OR ? OMBRE_OR : BLEU_NUIT, .75F * alpha) : argb(rgb, alpha);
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
        int n = Math.min(48, 20 + (int) (6 * r));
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
        return doux(t, 0, 0, .5F, .25F, 2.2F, 1, 3.2F, .5F, 5, .5F, ELAN, .9F, 9.2F, .5F, FINALE + .2F, 1, 11.4F, .8F, DUREE - .1F, 0);
    }

    /** Présence des cercles tracés sous les pieds pendant la compression, {@code rang} après {@code rang}. */
    private static float presenceCercle(int rang, float t) {
        return lisse((t - .3F - .3F * rang) / .5F) * (1 - lisse((t - DIAGRAMME) / .5F));
    }

    /** Ils arrivent du large et se resserrent. */
    private static float rayonCercle(int rang, float t) {
        return Mth.lerp(1 - puis(1 - borne((t - .3F - .3F * rang) / .9F), 3), 2.6F, .75F + .5F * rang);
    }

    private void cerclesRuniques(float t) {
        cercleRunique("runes_branches", 0, .8F, t);
        cercleRunique("dao_trigrammes", 1, -.6F, t);
        cercleRunique("runes_mille", 2, .45F, t);
    }

    private void cercleRunique(String texture, int rang, float vitesse, float t) {
        anneauAPlat(texture, rayonCercle(rang, t), rang, vitesse * t, presenceCercle(rang, t));
    }

    private void cerclesDesPieds(float t) {
        for (int i = 0; i < 3; i++) {
            cercle(rayonCercle(i, t), .05F, .07F, 0, i == 1 ? OR : CYAN, .8F * presenceCercle(i, t));
        }
    }

    /** Énergie qui remonte en spirale autour des bras et des jambes, par impulsions ; elle revient pour l'élan. */
    private void courants(float t) {
        float force = lin(t, .8F, 0, 1.4F, 1, 2.6F, 1, 3.3F, 0, 6, 0, 6.8F, 1, 7.8F, 1, 8.4F, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        for (Membre membre : MEMBRES) {
            boolean bras = membre == Membre.BRAS_DROIT || membre == Membre.BRAS_GAUCHE;
            float axe = membre == Membre.BRAS_DROIT ? -1 : membre == Membre.BRAS_GAUCHE ? 1 : 0;
            for (int brin = 0; brin < 2; brin++) {
                for (int j = 0; j < POINTS_COURANT; j++) {
                    float k = j / (POINTS_COURANT - 1F);
                    float a = 7.5F * k + Mth.PI * brin + 1.2F * t;
                    corps.point(d, membre, axe + 3.3F * cos(a), (bras ? 10 : 12) - 12 * k, 3.3F * sin(a), courant[j]);
                }
                float tete = 1.3F * fract(1.1F * t + .5F * brin) - .15F;
                int rgb = brin == 0 ? CYAN_PALE : OR;
                d.ruban(courant, k -> .06F, k -> teinte(rgb, force * lisse(5 * k) * lisse(5 * (1 - k))
                    * (.45F + .55F * lisse(1 - Math.abs(tete - k) * 3))));
            }
        }
    }

    /** Auras, colonne, ondes et sphère de l'explosion : surfaces de Qi mouvant, d'abord en teinte puis en lumière. */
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
            gaine(CYAN, sol, sol + 1.7F + .75F * aura, k -> ampleur * (.3F + .34F * sin(Math.PI * puis(k, .7F))) * (1 - .6F * k * k * k),
                1.3F * t, .55F, k -> aura * (1 - k * k));
            float doree = doux(t, FINALE, 0, FINALE + .6F, .9F, 11.4F, .8F, DUREE - .1F, 0);
            gaine(OR, sol, sol + 2.75F, k -> (.42F + .45F * sin(Math.PI * puis(k, .7F))) * (1 - .6F * k * k * k), .9F * t + .5F, .4F,
                k -> doree * (1 - k * k));
        }
        float colonne = doux(t, 1.6F, 0, 2.9F, 1, 4.4F, .9F, 5, 0);
        gaine(CYAN, 0, .2F + 9 * lisse((t - 1.6F) / 1.3F), k -> 1.25F + .35F * puis(1 - k, 6) + .06F * sin(9 * k - 5 * t), .8F * t, .35F,
            k -> .75F * colonne * (1 - k));
        nappeDeLOnde(t, ONDE, hauteurOnde());
        nappeDeLOnde(t, FINALE, .3F);
        float e = t - FINALE + .05F;
        if (e > 0 && e < 1) {
            float r = .9F + 1.8F * (1 - puis(1 - e, 3));
            float milieu = sol + 1;
            gaine(CYAN, milieu - r, milieu + r, k -> r * 2 * Mth.sqrt(Math.max(0, k * (1 - k))), .5F * t, .4F,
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
    private void gaine(int rgb, float bas, float haut, Dessin.Largeur rayon, float defile, float echelle, Dessin.Largeur force) {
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
                pointGaine(i, r0, z0, defile, echelle, rgb, f0);
                pointGaine(i + 1, r0, z0, defile, echelle, rgb, f0);
                pointGaine(i + 1, r1, z1, defile, echelle, rgb, f1);
                pointGaine(i, r1, z1, defile, echelle, rgb, f1);
            }
        }
    }

    private void pointGaine(int i, float r, float z, float defile, float echelle, int rgb, float force) {
        float a = Mth.TWO_PI * i / COTES_GAINE;
        float x = r * cos(a);
        float y = r * sin(a);
        vue.set(d.camera).sub(x, y, z).normalize();
        float face = Math.abs(vue.x * cos(a) + vue.y * sin(a));
        d.point(x, y, z, 2F * i / COTES_GAINE, defile - echelle * z, teinte(rgb, force * (1 - .75F * face) * recul(x, y, z)));
    }

    /**
     * Le corps s'emplit de Qi : contour cyan, plus vif à la fin de la compression, à l'élan et pendant l'explosion. Sa peau est
     * un peu éclairée, pour qu'il reste lisible la nuit au milieu de la lumière.
     */
    private void silhouetteDeQi(float t) {
        float force = lin(t, .3F, 0, 2.2F, .4F, 3, .12F, 6, .15F, ELAN, .5F, 8, .2F, FINALE - .05F, .2F, FINALE + .12F, .8F, 10.7F, .15F, 12.3F, 0);
        float eclairage = lin(t, .5F, 0, 2.2F, .3F, 10.7F, .3F, 12.3F, 0);
        if (!premierePersonne) {
            float echelle = 1.03F;
            centre.set(0, 0, (1 - echelle) * (elevation(t) + .9F));
            corps.silhouette(d, centre, echelle, true, argb(0xFFFFFF, eclairage));
            corps.silhouette(d, centre, echelle, false, argb(CYAN, force));
            reflets(t);
        }
    }

    /** Images du joueur laissées en arrière par l'élan. */
    private void reflets(float t) {
        float force = lin(t, ELAN, 0, ELAN + .1F, 1, ELAN + .4F, 1, ELAN + .8F, 0);
        for (int i = 1; i <= NB_REFLETS; i++) {
            float retard = elevation(t) - elevation(t - .07F * i);
            corps.silhouette(d, centre.set(0, 0, -retard), 1, false, argb(i == 1 ? CYAN : BLEU, force * lisse(3 * retard) * (.75F - .17F * i)));
        }
    }

    // ---- 2. construction de la fondation

    private static float forceDiagramme(float t) {
        return lin(t, DIAGRAMME, 0, DIAGRAMME + .8F, 1, FIN_PAGODE, .9F, 6, .55F, 8, .55F, 9.3F, 0);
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
        anneauAPlat(texture, rayon * (.25F + .75F * k), rang, vitesse * (t + 4 * k), force * k);
    }

    /** Anneau de runes posé au sol, un peu plus haut à chaque {@code rang}. */
    private void anneauAPlat(String texture, float r, int rang, float rotation, float force) {
        centre.set(0, 0, .02F + .008F * rang);
        u.set(r, 0, 0);
        v.set(0, r, 0);
        anneau(texture, rotation, force);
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
        float force = k * (1 - lisse((t - 4.5F - .08F * rang) / .5F));
        float azimut = .35F * vitesse * t + 2 * rang;
        float r = rayon * (1.5F - .5F * k);
        centre.set(0, 0, 1.15F);
        u.set(r, 0, 0).rotateY(inclinaison).rotateZ(azimut);
        v.set(0, r, 0).rotateY(inclinaison).rotateZ(azimut);
        anneau(texture, vitesse * t, .8F * force);
    }

    /** Filaments aspirés du sol, puis du bord du diagramme, jusqu'au Dantian, parcourus d'éclats. */
    private void filaments(float t) {
        float force = lin(t, .3F, 0, 1, 1, 4.3F, 1, 4.8F, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        float loin = doux(t, 1.8F, 2.3F, 3.3F, 4.3F);
        for (int i = 0; i < NB_FILAMENTS; i++) {
            float a = anglesFilaments[i] + .12F * t;
            float z = 1.6F + .9F * sin(2.4F * i);
            for (int j = 0; j < POINTS_FILAMENT; j++) {
                float k = j / (POINTS_FILAMENT - 1F);
                float w0 = (1 - k) * (1 - k);
                float w1 = 2 * k * (1 - k);
                filament[j].set(loin * cos(a), loin * sin(a), .05F).mul(w0)
                    .add(p.set(.5F * loin * cos(a + .9F), .5F * loin * sin(a + .9F), z).mul(w1)).add(p.set(dantian).mul(k * k));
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
            if (e == 0) {
                trait(facade(face, -1.1F * w, 1.1F * w, z, p), facade(face, 1.1F * w, 1.1F * w, z, q), .045F, moyen, moyen);
            }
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

    // ---- 3. envol

    /** Rayon d'une onde, {@code s} secondes après son départ. */
    private static float rayonOnde(float s) {
        return .4F + 8 * (1 - puis(1 - borne(s / 1.1F), 2));
    }

    private static float forceOnde(float s) {
        return lin(s, 0, 0, .06F, 1, .4F, .8F, 1.1F, 0);
    }

    /** L'onde de l'envol part juste sous la plateforme. */
    private float hauteurOnde() {
        return elevation(ONDE) - .25F;
    }

    /** Front d'une onde de choc horizontale. */
    private void front(float t, float debut, float z) {
        float force = forceOnde(t - debut);
        float r = rayonOnde(t - debut);
        cercle(r, z, .3F, .2F, CYAN, .9F * force);
        cercle(r, z, .1F, 0, CYAN_PALE, .8F * force);
        cercle(.75F * r, z, .14F, 0, debut == FINALE ? OR : BLEU, .7F * force);
    }

    /** Traîne de l'onde : couronne plate qui s'épaissit vers le front. */
    private void nappeDeLOnde(float t, float debut, float z) {
        float force = .65F * forceOnde(t - debut);
        if (force <= .004F) {
            return;
        }
        float dehors = rayonOnde(t - debut);
        float dedans = .35F * dehors;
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

    /** Deux anneaux d'énergie inclinés, qui tournent en sens opposés autour des jambes. */
    private void anneauxDesJambes(float t) {
        float force = lin(t, 5.4F, 0, 6, 1, 9.2F, 1, ATTERRISSAGE, 0);
        if (force <= 0 || premierePersonne) {
            return;
        }
        for (int i = 0; i < 2; i++) {
            float sens = i == 0 ? 1 : -1;
            float r = .72F - .08F * i;
            for (int j = 0; j < POINTS_ANNEAU; j++) {
                float a = Mth.TWO_PI * j / (POINTS_ANNEAU - 1);
                boucle[j].set(r * cos(a), r * sin(a), 0).rotateX(.3F * sens).rotateZ(2 * sens * t).add(0, 0, elevation(t) + .3F + .42F * i);
            }
            int rgb = i == 0 ? CYAN : OR;
            float tete = fract(1.3F * t);
            d.ruban(boucle, k -> .08F, k -> teinte(rgb, force * (.45F + .55F * puis(fract(k - tete), 2))));
            d.ruban(boucle, k -> .025F, k -> teinte(CYAN_PALE, .8F * force));
        }
    }

    /** Traînée de l'élan : un jet central et des filets en hélice, du palier jusqu'aux pieds. */
    private void trainee(float t) {
        float force = lin(t, ELAN, 0, ELAN + .08F, 1, ELAN + .8F, .9F, 8.8F, 0);
        float haut = elevation(t) + .15F;
        float bas = Math.min(haut, Mth.lerp(lisse((t - ELAN - .7F) / 1.2F), PALIER, haut));
        if (force <= 0 || premierePersonne) {
            return;
        }
        tracerSillage(bas, haut, 0, 0);
        d.ruban(sillage, k -> .2F + .45F * k, k -> teinte(BLEU, .8F * force * k));
        d.ruban(sillage, k -> .07F + .17F * k, k -> teinte(CYAN_PALE, .8F * force * k));
        for (int i = 0; i < NB_SILLAGES; i++) {
            tracerSillage(bas, haut, .42F, Mth.TWO_PI * i / NB_SILLAGES);
            int rgb = i % 4 == 0 ? OR : CYAN;
            d.ruban(sillage, k -> .07F, k -> teinte(rgb, .9F * force * k * lisse((1 - k) * 6)));
        }
    }

    private void tracerSillage(float bas, float haut, float r, float angle) {
        for (int j = 0; j < sillage.length; j++) {
            float z = Mth.lerp(j / (sillage.length - 1F), bas, haut);
            float a = angle + .8F * z;
            sillage[j].set(r * cos(a), r * sin(a), z);
        }
    }

    private static float forcePlateforme(float t) {
        return lisse((t - ENVOL) / .5F) * (1 - lisse((t - ELAN) / .8F));
    }

    /** Elle s'élargit d'un coup sous l'impulsion de l'élan. */
    private static float rayonPlateforme(float t) {
        return RAYON_PLATEFORME * (.3F + .7F * lisse((t - ENVOL) / .7F)) + 1.2F * (1 - puis(1 - borne((t - ELAN) / .8F), 2));
    }

    /** Elle porte le joueur jusqu'au palier, puis y reste quand il s'élance ; vue de ses yeux, elle reste au sol. */
    private float hauteurPlateforme(float t) {
        return premierePersonne ? .03F : elevation(Math.min(t, ELAN));
    }

    /** Dessus de la plateforme, sous les pieds : nappe de Qi, étoile à huit branches et runes. */
    private void plateforme(float t) {
        float force = forcePlateforme(t);
        if (force <= .004F) {
            return;
        }
        float r = rayonPlateforme(t);
        float z = hauteurPlateforme(t) + .012F;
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
        float haut = hauteurPlateforme(t) + .01F;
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
        cercle(rayonPlateforme(t), hauteurPlateforme(t) + .03F, .06F, .04F, CYAN_PALE, .9F * forcePlateforme(t));
    }

    // ---- 4. fondation établie

    private void rayons(float t) {
        for (Rayon rayon : rayons) {
            float k = (t - FINALE - rayon.retard) / .75F;
            if (k <= 0 || k >= 1) {
                continue;
            }
            float elan = 1 - puis(1 - k, 3);
            p.set(rayon.direction).mul(.3F + rayon.longueur * elan * .55F).add(0, 0, 1.2F);
            q.set(rayon.direction).mul(.5F + rayon.longueur * elan).add(0, 0, 1.2F);
            float force = (1 - k) * recul(q.x, q.y, q.z);
            trait(p, q, .07F * (1 - .5F * k), teinte(CYAN, 0), teinte(CYAN_PALE, force));
        }
    }

    /** Symbole de formation, qui s'ouvre sous les pieds à l'atterrissage puis s'éteint. */
    private void symboleDeFormation(float t) {
        float k = 1 - puis(1 - borne((t - FINALE + .15F) / .7F), 3);
        float force = lisse((t - FINALE + .15F) / .3F) * (1 - lisse((t - 10.8F) / 1));
        float ouverture = .3F + .7F * k;
        float rotation = .5F * (t + 2 * k);
        anneauAPlat("runes_etoile", 1.15F * ouverture, 0, rotation, force);
        anneauAPlat("dao_trigrammes", 1.55F * ouverture, 1, -rotation, force);
        anneauAPlat("runes_branches", 2.1F * ouverture, 2, rotation, force);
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
                grain(g, r * cos(a), r * sin(a), g.hauteur + g.vitesse * s, 5, lisse(k * 6) * lisse((1 - k) * 2));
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
        float sol = lin(t, .2F, 0, 2, .35F, 3, .3F, ELAN, .2F, FINALE - .1F, .1F, FINALE + .1F, .6F, 11, .25F, 12.3F, 0);
        d.plaque(centre.set(0, 0, .015F), u.set(3.2F, 0, 0), v.set(0, 3.2F, 0), 0, 0, 1, 1, argb(BLEU, sol));
        if (!premierePersonne) {
            float ventre = lin(t, .5F, 0, 2.2F, .6F, 4.5F, .75F, 5.3F, 0);
            vue.set(d.camera).sub(dantian).normalize(.15F);
            d.lueur(dantian.x + vue.x, dantian.y + vue.y, dantian.z + vue.z, .32F, argb(CYAN, ventre));
            float eclat = .8F * lin(t, FINALE - .08F, 0, FINALE + .1F, 1, FINALE + .8F, 0);
            float r = 1 + 2.4F * (1 - puis(1 - borne((t - FINALE) / .6F), 2));
            centre.set(0, 0, elevation(t) + 1);
            vue.set(d.camera).sub(centre).normalize(.7F).add(centre);
            d.lueur(vue.x, vue.y, vue.z, r, argb(BLEU, eclat));
            d.lueur(vue.x, vue.y, vue.z, .6F * r, argb(CYAN, eclat));
        }
        d.fin();
    }
}
