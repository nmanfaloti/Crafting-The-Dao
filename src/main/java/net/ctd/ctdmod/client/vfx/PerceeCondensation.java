package net.ctd.ctdmod.client.vfx;

import static net.ctd.ctdmod.client.vfx.Courbe.borne;
import static net.ctd.ctdmod.client.vfx.Courbe.cos;
import static net.ctd.ctdmod.client.vfx.Courbe.doux;
import static net.ctd.ctdmod.client.vfx.Courbe.lin;
import static net.ctd.ctdmod.client.vfx.Courbe.lisse;
import static net.ctd.ctdmod.client.vfx.Courbe.puis;
import static net.ctd.ctdmod.client.vfx.Courbe.sin;
import static net.ctd.ctdmod.client.vfx.Dessin.argb;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector3f;

/**
 * Transition vers le royaume 3 : Qi Condensation. Une brume de Qi se lève, tourbillonne vers le dantian, se condense
 * en gouttes qui orbitent de plus en plus vite, puis fusionnent en un anneau d'eau.
 * <p>
 * Les textures de lueur sont opaques sur fond noir : elles ne conviennent qu'au mélange additif et à
 * {@link #absorbant()}, qui donne du corps aux éléments sur un fond clair.
 */
final class PerceeCondensation extends Percee {

    private static final int BLEU = 0x175F7D;
    private static final int TURQUOISE = 0x4FD6C0;
    private static final int JADE = 0x9FF5DC;
    private static final int BLANC = 0xEAFFF6;
    private static final int[] TEINTES_BRUME = {BLEU, TURQUOISE, TURQUOISE};
    private static final int[] TEINTES_EMBRUNS = {TURQUOISE, JADE, JADE, BLANC};

    private static final float DUREE = 5.8F;
    private static final float DEBUT_COURANTS = .9F;
    private static final float DEBUT_GOUTTES = 2.1F;
    private static final float CHUTE = 4;
    private static final float FUSION = 4.3F;

    private static final float DANTIAN = .95F;
    private static final float RAYON_BRUME = 4;
    /** Hauteur du disque de Qi avant qu'il ne se creuse en entonnoir. */
    private static final float HAUTEUR_DISQUE = .35F;
    private static final float RAYON_ANNEAU = 4.8F;

    private static final int NB_VOLUTES = 90;
    private static final int NB_COURANTS = 5;
    private static final int NB_GOUTTES = 12;
    private static final int NB_EMBRUNS = 130;
    private static final int COTES_ANNEAU = 64;
    private static final int FACETTES_GOUTTE = 6;
    /** Durée du sillage d'une goutte, en secondes. */
    private static final float SILLAGE = .24F;

    private static final Map<Integer, Son> SONS = Map.of(
        2, new Son(SoundEvents.WATER_AMBIENT, .6F, .75F),
        22, new Son(SoundEvents.BREEZE_INHALE, .45F, .7F),
        46, new Son(SoundEvents.POINTED_DRIPSTONE_DRIP_WATER_INTO_CAULDRON, 1, 1.15F),
        84, new Son(SoundEvents.CONDUIT_ACTIVATE, .6F, 1.2F),
        87, new Son(SoundEvents.AMETHYST_BLOCK_CHIME, .9F, .7F));

    /** Nappe de brume, aspirée à partir de {@code aspiration}. */
    private record Volute(float angle, float rayon, float hauteur, float naissance, float aspiration, float duree,
                          float taille, int rgb) {
    }

    private record Goutte(float angle, float ecart, float phase, float naissance, float taille) {
    }

    /** Gouttelette soulevée au passage de l'anneau. */
    private record Embrun(float angle, float rayon, float hauteur, float naissance, float duree, float montee,
                          float taille, int rgb) {
    }

    private final Volute[] volutes = new Volute[NB_VOLUTES];
    private final Goutte[] gouttes = new Goutte[NB_GOUTTES];
    private final Embrun[] embruns = new Embrun[NB_EMBRUNS];
    private final float angleDepart = entre(0, Mth.TWO_PI);

    private final Vector3f[] courant = points(25);
    private final Vector3f[] sillage = points(8);
    private final Vector3f centre = new Vector3f();
    private final Vector3f axeU = new Vector3f();
    private final Vector3f axeV = new Vector3f();

    PerceeCondensation(Player joueur, long graine) {
        super(joueur, graine);
        for (int i = 0; i < NB_VOLUTES; i++) {
            float rayon = RAYON_BRUME * Mth.sqrt(entre(.06F, 1));
            volutes[i] = new Volute(entre(0, Mth.TWO_PI), rayon, entre(.4F, .75F), entre(0, .6F),
                1 + .8F * rayon / RAYON_BRUME + entre(0, .3F), entre(1.2F, 1.6F), entre(.75F, 1.3F),
                TEINTES_BRUME[hasard.nextInt(TEINTES_BRUME.length)]);
        }
        for (int i = 0; i < NB_GOUTTES; i++) {
            gouttes[i] = new Goutte(Mth.TWO_PI * (i + entre(-.25F, .25F)) / NB_GOUTTES, entre(-.22F, .22F),
                entre(0, Mth.TWO_PI), DEBUT_GOUTTES + entre(0, .8F), entre(.075F, .12F));
        }
        for (int i = 0; i < NB_EMBRUNS; i++) {
            float rayon = entre(1.4F, 4.3F);
            embruns[i] = new Embrun(entre(0, Mth.TWO_PI), rayon, entre(.3F, .95F),
                FUSION + .05F + .13F * rayon + entre(0, .12F), entre(.5F, .75F), entre(1, 2.4F), entre(.025F, .05F),
                TEINTES_EMBRUNS[hasard.nextInt(TEINTES_EMBRUNS.length)]);
        }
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
        return DUREE;
    }

    @Override
    Map<Integer, Son> sons() {
        return SONS;
    }

    @Override
    int voile(float t) {
        return argb(TURQUOISE, .12F * doux(t, FUSION - .15F, 0, FUSION + .1F, 1, FUSION + .9F, 0));
    }

    @Override
    float secousse(float t) {
        return .15F * doux(t, FUSION - .1F, 0, FUSION + .05F, 1, FUSION + .45F, 0);
    }

    /** Lucioles de Qi du monde : elles montent de la brume, puis jaillissent à la fusion. */
    @Override
    void tick(int tick) {
        float t = tick / 20F;
        if (tick % 3 == 0 && t > .4F && t < 2.6F) {
            luciole(entre(1.5F, RAYON_BRUME), entre(.1F, .5F), .02F);
        }
        if (tick == Math.round(FUSION * 20)) {
            for (int i = 0; i < 12; i++) {
                luciole(entre(.8F, 1.8F), DANTIAN, .08F);
            }
        }
    }

    private void luciole(float rayon, float hauteur, float montee) {
        float a = entre(0, Mth.TWO_PI);
        joueur.level().addParticle(ParticleTypes.GLOW, joueur.getX() + rayon * cos(a), joueur.getY() + hauteur,
            joueur.getZ() + rayon * sin(a), 0, montee, 0);
    }

    // ------------------------------------------------------------------ rendu

    @Override
    void dessiner(float t) {
        absorbant();
        brume(t, true);
        d.debut("halo");
        courants(t, true);
        sillages(t, true);
        anneau(t, true);
        d.fin();

        Dessin.additif();
        reflets(t);
        brume(t, false);
        d.debut("halo");
        courants(t, false);
        sillages(t, false);
        anneau(t, false);
        d.fin();
        ecume(t);

        Dessin.translucide();
        d.debutCouleur();
        gouttes(t);
        embruns(t);
        d.fin();

        Dessin.additif();
        eclats(t);
    }

    /** Mélange qui retire du fond la couleur tracée : il reste du bleu profond, avec {@link #ombre}. */
    private static void absorbant() {
        RenderSystem.blendFuncSeparate(SourceFactor.ZERO, DestFactor.ONE_MINUS_SRC_COLOR, SourceFactor.ZERO, DestFactor.ONE);
    }

    /** Couleur à tracer en mélange absorbant pour teinter le fond en bleu profond. */
    private static int ombre(float force) {
        if (force < .004F) {
            return 0;
        }
        int r = (int) (force * (0xFF - (BLEU >> 16 & 0xFF)));
        int v = (int) (force * (0xFF - (BLEU >> 8 & 0xFF)));
        int b = (int) (force * (0xFF - (BLEU & 0xFF)));
        return 0xFF000000 | r << 16 | v << 8 | b;
    }

    /** Lueur sur le sol et au dantian. */
    private void reflets(float t) {
        d.debut("lueur");
        float sol = lin(t, 0, 0, 1.2F, .22F, 3.6F, .16F, FUSION, .3F, DUREE - .2F, 0);
        d.plaque(centre.set(0, 0, .04F), axeU.set(4.5F, 0, 0), axeV.set(0, 4.5F, 0), 0, 0, 1, 1, argb(TURQUOISE, sol));

        // avancée hors du corps vers la caméra ; masquée pour une caméra trop proche, dont la vue à la première personne
        axeU.set(d.camera).sub(0, 0, DANTIAN);
        float distance = axeU.length();
        float force = borne(distance - 1) * lin(t, 1.6F, 0, 3.4F, .3F, 4, .4F, FUSION + .05F, .85F, 5.4F, 0);
        if (force > 0) {
            axeU.mul(.45F / distance);
            float rayon = doux(t, 1.6F, .3F, 4, .6F, FUSION + .1F, 1.5F, 5.4F, .9F);
            d.lueur(axeU.x, axeU.y, DANTIAN + axeU.z, rayon, argb(TURQUOISE, force * .7F));
            d.lueur(axeU.x, axeU.y, DANTIAN + axeU.z, rayon * .4F, argb(BLANC, force * .7F));
        }
        d.fin();
    }

    private void brume(float t, boolean corps) {
        d.debut("lueur");
        for (Volute v : volutes) {
            float u = borne((t - v.aspiration) / v.duree);
            float force = lisse((t - v.naissance) / .7F) * (1 - lisse((u - .55F) / .45F));
            if (force <= 0) {
                continue;
            }
            float reste = 1 - u * u;
            float r = v.rayon * reste;
            float a = v.angle + .25F * t + 2.8F * u * u;
            float z = Mth.lerp(u * u * u, v.hauteur * lin(t, v.naissance, .6F, v.naissance + 1.2F, 1), DANTIAN);
            float taille = v.taille * (.35F + .65F * reste);
            centre.set(r * cos(a), r * sin(a), z);
            axeU.set(d.ecranX).mul(taille);
            axeV.set(d.ecranY).mul(taille * .45F);
            d.plaque(centre, axeU, axeV, 0, 0, 1, 1, corps ? ombre(.32F * force) : argb(v.rgb, .19F * force));
        }
        d.fin();
    }

    /** Bras spiralés : un disque plat, qui se creuse en entonnoir vers le dantian. */
    private void courants(float t, boolean corps) {
        float force = lin(t, DEBUT_COURANTS, 0, 1.8F, 1, 2.8F, .9F, 3.8F, 0);
        if (force <= 0) {
            return;
        }
        for (int i = 0; i < NB_COURANTS; i++) {
            tracerCourant(i, t);
            float phase = i * .37F;
            if (corps) {
                d.ruban(courant, u -> .5F * (1.1F - u), u -> ombre(.7F * force * fondu(u)));
            } else {
                d.ruban(courant, u -> .46F * (1.1F - u), u -> argb(TURQUOISE, .42F * force * fondu(u) * flux(u, t, phase)));
                d.ruban(courant, u -> .1F * (1.2F - u), u -> argb(JADE, .5F * force * fondu(u) * flux(u, t, phase)));
            }
        }
    }

    private void tracerCourant(int i, float t) {
        float s = t - DEBUT_COURANTS;
        float depart = angleDepart + Mth.TWO_PI * i / NB_COURANTS + .7F * s + .4F * s * s;
        float etendue = doux(t, DEBUT_COURANTS, 4, 2.2F, 3.7F, 3.8F, 1.9F);
        float creux = doux(t, 1.5F, 0, 2.7F, 1);
        for (int k = 0; k < courant.length; k++) {
            float u = k / (courant.length - 1F);
            float r = .25F + etendue * puis(1 - u, 1.15F);
            float a = depart + 3.4F * u;
            float z = HAUTEUR_DISQUE + (DANTIAN - HAUTEUR_DISQUE) * creux * (float) Math.exp(-(r - .25F) / 1.3F);
            courant[k].set(r * cos(a), r * sin(a), z + .04F * sin(5 * u + i * 2 + t * 2) * (1 - u));
        }
    }

    private static float fondu(float u) {
        return lisse(u / .3F) * lisse((1 - u) / .15F);
    }

    /** Ondes de Qi qui courent vers le centre. */
    private static float flux(float u, float t, float phase) {
        return .6F + .4F * cos(Mth.TWO_PI * (1.6F * u - 1.2F * t + phase));
    }

    /** Position d'une goutte ; l'orbite accélère et se resserre, puis tombe dans le dantian. */
    private void orbite(Goutte g, float t, Vector3f p) {
        float s = Math.max(0, t - DEBUT_GOUTTES);
        float a = angleDepart + g.angle + 1.5F * s + .55F * s * s * s;
        float chute = borne((t - CHUTE) / (FUSION - CHUTE));
        float r = (doux(t, DEBUT_GOUTTES, 2.5F, CHUTE, 1.3F) + g.ecart * lin(t, DEBUT_GOUTTES, 1.6F, CHUTE, .4F)) * (1 - chute * chute);
        p.set(r * cos(a), r * sin(a), DANTIAN + (.1F * sin(a * 2 + g.phase) + .04F * sin(t * 3 + g.phase)) * (1 - chute));
    }

    /** Croissance d'une goutte, de 0 à 1, jusqu'à la fusion. */
    private static float presence(Goutte g, float t) {
        return lisse((t - g.naissance) / .6F) * (1 - lisse((t - FUSION + .12F) / .16F));
    }

    private void sillages(float t, boolean corps) {
        for (Goutte g : gouttes) {
            float force = presence(g, t);
            if (force <= 0) {
                continue;
            }
            for (int k = 0; k < sillage.length; k++) {
                orbite(g, t - SILLAGE * k / (sillage.length - 1), sillage[k]);
            }
            d.ruban(sillage, u -> g.taille * 1.3F * (1 - .8F * u),
                u -> corps ? ombre(.6F * force * (1 - u)) : argb(TURQUOISE, .6F * force * (1 - u)));
        }
    }

    /** Corps liquide des gouttes : bleu au cœur, clair sur le bord. */
    private void gouttes(float t) {
        for (Goutte g : gouttes) {
            float force = presence(g, t);
            if (force <= 0) {
                continue;
            }
            orbite(g, t, centre);
            float largeur = g.taille * force * (1 + .1F * sin(t * 11 + g.phase));
            float hauteur = g.taille * force * (1 - .1F * sin(t * 11 + g.phase));
            for (int i = 0; i < FACETTES_GOUTTE; i++) {
                d.point(centre, argb(BLEU, .8F * force));
                for (int k = 0; k <= 2; k++) {
                    float a = Mth.TWO_PI * (i + k / 2F) / FACETTES_GOUTTE;
                    axeU.set(d.ecranX).mul(largeur * cos(a)).add(centre);
                    axeV.set(d.ecranY).mul(hauteur * sin(a));
                    d.point(axeU.add(axeV), argb(JADE, .95F * force));
                }
            }
        }
    }

    /** Halo et reflet blanc de chaque goutte. */
    private void eclats(float t) {
        d.debut("lueur");
        for (Goutte g : gouttes) {
            float force = presence(g, t);
            if (force <= 0) {
                continue;
            }
            orbite(g, t, centre);
            float r = g.taille * force;
            d.lueur(centre.x, centre.y, centre.z, r * 2.6F, argb(TURQUOISE, .45F * force));
            axeU.set(d.ecranY).sub(d.ecranX).mul(r * .35F).add(centre);
            d.lueur(axeU.x, axeU.y, axeU.z, r * .55F, argb(BLANC, force));
        }
        d.fin();
    }

    private static float rayonAnneau(float t) {
        return .3F + (RAYON_ANNEAU - .3F) * (1 - puis(1 - borne((t - FUSION) / 1.35F), 2));
    }

    private static float forceAnneau(float t) {
        return lin(t, FUSION - .02F, 0, FUSION + .08F, 1, FUSION + .55F, .85F, FUSION + 1.3F, 0);
    }

    private static float vagueAnneau(float r) {
        return .07F * Math.min(1, r / 1.5F);
    }

    /** Anneau d'eau à hauteur de taille, suivi d'une ride plus fine. */
    private void anneau(float t, boolean corps) {
        float force = forceAnneau(t);
        if (force > 0) {
            float r = rayonAnneau(t);
            float ampleur = Math.min(1, r / 3);
            float vague = vagueAnneau(r);
            if (corps) {
                cercle(r, t, vague, u -> .3F * ampleur, u -> ombre(.9F * force));
            } else {
                cercle(r, t, vague, u -> .28F * ampleur, u -> argb(TURQUOISE, .5F * force));
                cercle(r, t, vague, u -> .08F * ampleur * crete(u, t), u -> argb(JADE, .75F * force * crete(u, t)));
            }
        }
        float ride = forceAnneau(t - .16F) * .7F;
        if (ride > 0) {
            float r = rayonAnneau(t - .16F) * .8F;
            cercle(r, t + 1, .04F, u -> .12F * Math.min(1, r), u -> corps ? ombre(.6F * ride) : argb(TURQUOISE, .6F * ride));
        }
    }

    /** Reflets inégaux qui glissent sur la crête de l'anneau. */
    private static float crete(float u, float t) {
        return .55F + .3F * sin(Mth.TWO_PI * 3 * u + 5 * t) + .15F * sin(Mth.TWO_PI * 7 * u - 8 * t);
    }

    /**
     * Bande circulaire tournée vers la caméra (texture « halo »). Elle s'oriente d'après la tangente du cercle parfait :
     * avec celle des vagues, un {@link Dessin#ruban} se hérisse là où l'anneau est vu par la tranche.
     */
    private void cercle(float r, float t, float vague, Dessin.Largeur largeur, Dessin.Couleur couleur) {
        for (int i = 0; i < COTES_ANNEAU; i++) {
            bordsCercle(r, t, vague, i, largeur, couleur, false);
            bordsCercle(r, t, vague, i + 1, largeur, couleur, true);
        }
    }

    private void bordsCercle(float r, float t, float vague, int i, Dessin.Largeur largeur, Dessin.Couleur couleur, boolean retour) {
        float u = (float) i / COTES_ANNEAU;
        float a = Mth.TWO_PI * u;
        centre.set(r * cos(a), r * sin(a), DANTIAN + houle(a, t, vague));
        axeV.set(d.camera).sub(centre);
        axeU.set(-sin(a), cos(a), 0).cross(axeV).normalize(largeur.a(u));
        int c = couleur.a(u);
        float sens = retour ? 1 : -1;
        d.point(centre.x + sens * axeU.x, centre.y + sens * axeU.y, centre.z + sens * axeU.z, retour ? 1 : 0, .5F, c);
        d.point(centre.x - sens * axeU.x, centre.y - sens * axeU.y, centre.z - sens * axeU.z, retour ? 0 : 1, .5F, c);
    }

    private static float houle(float a, float t, float vague) {
        return vague * (sin(5 * a + 4 * t) + .6F * sin(8 * a - 6 * t));
    }

    /** Voile d'eau qui retombe sous l'anneau. */
    private void ecume(float t) {
        float force = forceAnneau(t) * .65F;
        if (force <= 0) {
            return;
        }
        float r = rayonAnneau(t);
        float chute = .75F * lisse((t - FUSION) / .5F);
        d.debut("energie");
        for (int i = 0; i < COTES_ANNEAU; i++) {
            pointEcume(r, i, 0, 0, argb(TURQUOISE, force), t);
            pointEcume(r, i + 1, 0, 0, argb(TURQUOISE, force), t);
            pointEcume(r * .93F, i + 1, chute, .3F, 0, t);
            pointEcume(r * .93F, i, chute, .3F, 0, t);
        }
        d.fin();
    }

    private void pointEcume(float r, int i, float chute, float v, int c, float t) {
        float a = Mth.TWO_PI * i / COTES_ANNEAU;
        float z = DANTIAN + houle(a, t, vagueAnneau(r)) - chute;
        d.point(r * cos(a), r * sin(a), z, 4F * i / COTES_ANNEAU, v - .5F * t, c);
    }

    private void embruns(float t) {
        for (Embrun e : embruns) {
            float u = (t - e.naissance) / e.duree;
            if (u <= 0 || u >= 1) {
                continue;
            }
            float a = e.angle + .4F * u;
            float vie = lisse(u / .15F) * (1 - lisse((u - .5F) / .5F));
            d.pixel(e.rayon * cos(a), e.rayon * sin(a), e.hauteur + e.montee * u * (1 - .4F * u), e.taille * vie, 2.6F, argb(e.rgb, .9F * vie));
        }
    }
}
