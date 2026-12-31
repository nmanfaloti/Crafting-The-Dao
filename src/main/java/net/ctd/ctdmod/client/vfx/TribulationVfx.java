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
import java.util.Random;
import net.ctd.ctdmod.tribulation.Tribulation;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Une Tribulation céleste en cours. Le temps {@code f} est compté en images de la scène Blender (30 i/s, 1 à 330) :
 * 15 rassemblement du Qi, 80 manifestation du Dao, 150 tribulation, 225 ascension.
 */
final class TribulationVfx {

    private static final int OR = 0xFF9E2B;
    private static final int OR_CLAIR = 0xFFC561;
    private static final int BLANC = 0xFFF7E8;
    private static final int JADE = 0x4FEDB3;
    private static final int VIOLET = 0x9145FF;
    private static final int[] QI = {OR, OR, OR_CLAIR, BLANC};
    private static final int[] ASCENSION = {OR, OR, OR_CLAIR, BLANC, 0xFF8290};
    private static final String[] TEXTURES = {
        "runes_etoile", "runes_trigrammes", "runes_branches", "runes_mille", "taiji", "dao_trigrammes", "dao_texte",
        "dao_rayons", "immortel", "petale", "bruit", "halo", "lueur", "energie"
    };
    private static final int NB_QI = 420;
    private static final int NB_ASCENSION = 1300;
    private static final int COUCHES_NUEE = 30;

    /** Un éclair et sa vie : couples (image relative, intensité). */
    private record Frappe(Foudre foudre, float debut, int rgb, boolean descente, float[] vie) {
    }

    private record Impact(Vector3f lieu, int image, int rgb, float rayon) {
    }

    private record Bloc(BlockState etat, BlockPos pos, float debut, float h, float h2, float phase, float finit, Vector3f tour) {
    }

    final ClientLevel monde;
    final int joueur;
    final Vec3 base;
    final float yaw;
    private final long debutTick;
    private final Dessin d;
    private final List<Frappe> frappes = new ArrayList<>();
    private final List<Impact> impacts = new ArrayList<>();
    private final List<Bloc> blocs = new ArrayList<>();
    private final float[][] qi = new float[NB_QI][];
    private final float[][] ascension = new float[NB_ASCENSION][];
    private final float[][] filaments = new float[20][];
    private final Lotus lotus = Lotus.charger();

    TribulationVfx(ClientLevel monde, int joueur, Vec3 base, float yaw, long graine) {
        this.monde = monde;
        this.joueur = joueur;
        this.base = base;
        this.yaw = yaw;
        this.debutTick = monde.getGameTime();
        this.d = new Dessin(yaw);
        Random r = new Random(graine);
        preparerFoudre(r);
        preparerParticules(r);
        preparerBlocs(r);
        // chargement anticipé : ces images bloqueraient celle où elles apparaissent
        for (String nom : TEXTURES) {
            Minecraft.getInstance().getTextureManager().preload(Dessin.tex(nom), Util.backgroundExecutor());
        }
    }

    private static float entre(Random r, float a, float b) {
        return a + r.nextFloat() * (b - a);
    }

    // ------------------------------------------------------------------ préparation

    private void preparerFoudre(Random r) {
        int i = 0;
        for (int f : Tribulation.imagesFoudre()) {
            float a = r.nextFloat() * Mth.TWO_PI;
            float ray = entre(r, 3.4F, 10);
            float gx = cos(a) * ray;
            Vector3f sol = new Vector3f(Math.copySign(Math.max(Math.abs(gx), 2.8F), gx), sin(a) * ray * .85F, 0);
            float a2 = entre(r, -2.7F, -.45F);
            float r2 = entre(r, 8, 18);
            Vector3f ciel = new Vector3f(r2 * cos(a2), 11 + r2 * sin(a2) * .55F, 17.5F + entre(r, -1, .5F));
            int rgb = i % 2 == 0 ? VIOLET : 0xFFAB45;
            frappes.add(new Frappe(new Foudre(r, ciel, sol, .055F, .75F, 7, .10F, 7), f, rgb, true, new float[] {-2, .5F, -1, .7F, 0, 1, 1, .45F, 2, 0}));
            frappes.add(new Frappe(new Foudre(r, ciel, sol, .055F, .75F, 7, .10F, 7), f, rgb, false, new float[] {2, 1, 3, .5F, 4, .75F, 8, 0}));
            arcsAuSol(r, sol, f, rgb, 4, 1.9F);
            if (i % 2 == 0) {
                float cote = r.nextBoolean() ? 1 : -1;
                frappes.add(new Frappe(new Foudre(r, new Vector3f(cote * entre(r, 6, 10), 7, 16.7F),
                    new Vector3f(cote * entre(r, 18, 26), 11 + entre(r, -9, 3), 17.1F), .05F, 1, 9, .13F, 7),
                    f + 1, rgb, true, new float[] {-2, .4F, -1, .6F, 0, 1, 2, .4F, 3, .7F, 7, 0}));
            }
            i++;
        }
        // châtiment final : torsades renouvelées toutes les deux images
        int[] teintes = {0xFFAF45, 0xA04FFF, 0xFFCE7B};
        float[] coeurs = {.17F, .08F, .06F};
        float[] halos = {1.7F, 1, .8F};
        float[] chaos = {.045F, .10F, .13F};
        for (int k = 0; k < 5; k++) {
            for (int j = 0; j < 3; j++) {
                Foudre foudre = new Foudre(r, new Vector3f(entre(r, -.5F, .5F), .4F, 12.6F), new Vector3f(0, 0, 2.4F), coeurs[j], halos[j], 8, chaos[j], 7);
                frappes.add(new Frappe(foudre, 226 + 2 * k, teintes[j], false,
                    k < 4 ? new float[] {0, 1, 1, .9F, 2, 0} : new float[] {0, 1, 2, .5F, 5, 0}));
            }
        }
        arcsAuSol(r, new Vector3f(0, 0, .1F), 227, OR_CLAIR, 9, 5.5F);
        arcsAuSol(r, new Vector3f(0, 0, .1F), 231, VIOLET, 9, 6.5F);
    }

    private void arcsAuSol(Random r, Vector3f lieu, int f, int rgb, int n, float rayon) {
        for (int i = 0; i < n; i++) {
            float a = r.nextFloat() * Mth.TWO_PI;
            Vector3f bout = new Vector3f(lieu).add(cos(a) * rayon * entre(r, .5F, 1), sin(a) * rayon * entre(r, .5F, 1), entre(r, .05F, .5F));
            frappes.add(new Frappe(new Foudre(r, new Vector3f(lieu).add(0, 0, .08F), bout, .03F, .22F, 2, .16F, 5),
                f + r.nextInt(3), rgb, false, new float[] {0, 1, 1, .5F, 2, .9F, 5, 0}));
        }
        impacts.add(new Impact(lieu, f, rgb, rayon));
    }

    private void preparerParticules(Random r) {
        for (int i = 0; i < NB_QI; i++) {
            float a = r.nextFloat() * Mth.TWO_PI;
            float h = r.nextFloat();
            float c = Mth.sqrt(1 - h * h);
            float ray = entre(r, 2.2F, 9.5F);
            float b = entre(r, 12, 60);
            qi[i] = new float[] {cos(a) * c * ray, sin(a) * c * ray, .25F + h * ray * .75F, b, entre(r, Math.max(b + 14, 48), 130), entre(r, 20, 30),
                entre(r, .04F, .10F), r.nextFloat() * 6, entre(r, 1.5F, 3.2F), QI[r.nextInt(QI.length)]};
        }
        for (int i = 0; i < NB_ASCENSION; i++) {
            float ray = 11 * Mth.sqrt(r.nextFloat());
            ascension[i] = new float[] {entre(r, 236, 308), ray, r.nextFloat() * Mth.TWO_PI, entre(r, 3.5F, 13), entre(r, .03F, .09F), entre(r, -.5F, .9F),
                entre(r, 26, 55), ray > 4 ? entre(r, 0, .6F) : entre(r, 0, 3), ray * entre(r, .55F, 1.05F), ASCENSION[r.nextInt(ASCENSION.length)]};
        }
        for (int i = 0; i < filaments.length; i++) {
            filaments[i] = new float[] {i / 20F * Mth.TWO_PI + entre(r, -.1F, .1F), entre(r, 5.5F, 9.5F), entre(r, .4F, 6.5F),
                (r.nextBoolean() ? 1 : -1) * entre(r, 1.2F, 2.4F), r.nextFloat() * 7, i % 3 == 2 ? JADE : i % 3 == 1 ? OR_CLAIR : OR};
        }
    }

    /** Copies des blocs de surface autour du joueur : purement visuelles, le monde n'est pas modifié. */
    private void preparerBlocs(Random r) {
        for (int essai = 0; essai < 160 && blocs.size() < 56; essai++) {
            float a = r.nextFloat() * Mth.TWO_PI;
            float ray = entre(r, 4.2F, 10.5F);
            if (sin(a) < 0 && Math.abs(cos(a) * ray) < 3) {
                continue; // dégage la vue entre la caméra et le joueur
            }
            Vec3 p = d.monde(base, cos(a) * ray, sin(a) * ray, 0);
            BlockPos pos = surface(BlockPos.containing(p));
            if (pos == null || blocs.stream().anyMatch(b -> b.pos.equals(pos))) {
                continue;
            }
            BlockState etat = monde.getBlockState(pos);
            blocs.add(new Bloc(etat, pos, entre(r, 104, 142), entre(r, .4F, 1.6F), entre(r, .6F, 3.2F), r.nextFloat() * 6, entre(r, 286, 304),
                new Vector3f(entre(r, -.22F, .22F), entre(r, -.22F, .22F), entre(r, -.22F, .22F))));
        }
    }

    /** Bloc plein à l'air libre le plus proche du niveau du joueur, ou {@code null}. */
    private BlockPos surface(BlockPos depart) {
        for (int dy = 4; dy >= -5; dy--) {
            BlockPos pos = depart.above(dy);
            BlockState etat = monde.getBlockState(pos);
            if (etat.getRenderShape() == RenderShape.MODEL && etat.isCollisionShapeFullBlock(monde, pos)) {
                return monde.getBlockState(pos.above()).isCollisionShapeFullBlock(monde, pos.above()) ? null : pos;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ état

    float image(float partiel) {
        return 1 + (monde.getGameTime() - debutTick + partiel) * 1.5F;
    }

    boolean finie() {
        return monde.getGameTime() - debutTick > Tribulation.DUREE_TICKS;
    }

    /** Hauteur de lévitation du joueur, en blocs. */
    static float levitation(float f) {
        if (f >= 318) {
            return 6.1F * (1 - lisse((f - 318) / 12));
        }
        return doux(f, 222, 0, 235, .7F, 275, 5.2F, 330, 6.1F);
    }

    static float flash(float f) {
        return lin(f, 225, 0, 226, .12F, 228, 0, 233, 0, 236, .55F, 237, 1, 240, .9F, 247, .25F, 254, 0);
    }

    static float secousse(float f) {
        float s = f >= 236 ? (float) Math.exp(-(f - 236) / 8) : f >= 226 ? .5F : 0;
        for (int i : Tribulation.imagesFoudre()) {
            if (f >= i && f < i + 7) {
                s += .16F * (float) Math.exp(-(f - i) / 2);
            }
        }
        return s;
    }

    /** Hauteur du point visé par la caméra cinématique. */
    static float hauteurVisee(float f) {
        return doux(f, 1, 1.6F, 74, 1.7F, 104, 5.4F, 150, 5.8F, 178, 8.4F, 214, 8.2F, 226, 6.8F, 240, 4.6F, 275, 6.2F, 312, 6.8F, 330, 1.6F);
    }

    /** Distance de la caméra au point visé. */
    static float recul(float f) {
        return doux(f, 1, 4, 30, 8, 78, 8.5F, 104, 14.5F, 150, 15, 178, 16.5F, 238, 16.5F, 275, 13.5F, 312, 14, 330, 4);
    }

    /** Force de la nuit violette, de 0 à 1. */
    static float sombre(float f) {
        return lin(f, 15, 0, 75, .62F, 138, .68F, 165, 1, 232, 1, 262, .4F, 312, .3F, 330, 0);
    }

    /** Force de la lumière dorée, de 0 à 1. */
    static float dore(float f) {
        return lin(f, 228, 0, 238, .75F, 262, 1, 305, .9F, 330, 0);
    }

    /** Lent mouvement latéral de la caméra, en degrés. */
    static float derive(float f) {
        return doux(f, 1, -14, 104, 6, 178, 0, 226, 0, 300, -10, 330, 0);
    }

    /** Tangage de la caméra (positif : vers le bas). Elle passe en contre-plongée pour l'œil. */
    static float tangage(float f) {
        return doux(f, 1, 14, 74, 12, 104, -13, 150, -14, 178, -24, 226, -21, 240, -8, 275, 5, 312, 6, 330, 10);
    }

    // ------------------------------------------------------------------ rendu

    void dessiner(float partiel, Camera camera, float portee) {
        float f = image(partiel);
        float t = f / 30;
        d.placer(base, camera.getPosition(), camera.getLeftVector(), camera.getUpVector());
        float sombre = sombre(f);
        float dore = dore(f);

        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.enableDepthTest();
        RenderSystem.setShaderColor(1, 1, 1, 1);

        ambiance(sombre, dore, portee);
        blocs(f, camera, partiel);
        if (f > 146 && f < 276) {
            nuee(f, t, dore);
        }
        Dessin.additif();
        symboles(f, t);
        if (f > 177 && f < 250) {
            oeil(f, t);
        }
        Dessin.additif();
        anneaux(f, t);
        filaments(f, t);
        foudre(f);
        if (f > 238) {
            lotus(f);
        }
        Dessin.additif();
        explosion(f, t);
        lueurs(f);
        particules(f);

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    /** Assombrit le monde, puis teinte le ciel : violet nuit, puis or. */
    private void ambiance(float sombre, float dore, float portee) {
        if (sombre <= 0 && dore <= 0) {
            return;
        }
        Dessin.translucide();
        RenderSystem.disableDepthTest();
        voute(.6F, argb(0x0A0418, .50F * sombre * (1 - dore)), argb(0x0A0418, .50F * sombre * (1 - dore)));
        voute(.6F, argb(0xFFB25A, .20F * dore), argb(0xFFB25A, .20F * dore));
        RenderSystem.enableDepthTest();
        voute(portee, argb(0x1D0F33, .92F * sombre), argb(0x05020C, .96F * sombre));
        voute(portee, argb(0xFFCB86, .90F * dore), argb(0xB1754F, .85F * dore));
    }

    private void voute(float r, int bas, int haut) {
        if ((bas >>> 24 | haut >>> 24) == 0) {
            return;
        }
        d.debutCouleur();
        Vector3f c = d.camera;
        int n = 24;
        float[] e = {-1.5F, -.05F, .3F, .8F, 1.5707F};
        for (int j = 1; j < e.length; j++) {
            int c0 = j <= 1 ? bas : melange(bas, haut, (j - 2) / 3F);
            int c1 = melange(bas, haut, (j - 1) / 3F);
            for (int i = 0; i < n; i++) {
                float a0 = Mth.TWO_PI * i / n;
                float a1 = Mth.TWO_PI * (i + 1) / n;
                d.point(c.x + r * cos(a0) * cos(e[j - 1]), c.y + r * sin(a0) * cos(e[j - 1]), c.z + r * sin(e[j - 1]), c0);
                d.point(c.x + r * cos(a1) * cos(e[j - 1]), c.y + r * sin(a1) * cos(e[j - 1]), c.z + r * sin(e[j - 1]), c0);
                d.point(c.x + r * cos(a1) * cos(e[j]), c.y + r * sin(a1) * cos(e[j]), c.z + r * sin(e[j]), c1);
                d.point(c.x + r * cos(a0) * cos(e[j]), c.y + r * sin(a0) * cos(e[j]), c.z + r * sin(e[j]), c1);
            }
        }
        d.fin();
    }

    private static int melange(int a, int b, float u) {
        return net.minecraft.util.FastColor.ARGB32.lerp(borne(u), a, b);
    }

    private void blocs(float f, Camera camera, float partiel) {
        if (f < 104 || f > 326) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        MultiBufferSource.BufferSource tampon = mc.renderBuffers().bufferSource();
        Vec3 cam = camera.getPosition();
        RenderSystem.depthMask(true);
        for (Bloc b : blocs) {
            float am = lisse((f - b.debut) / 28) * (1 - lisse((f - b.finit) / 20));
            if (am < .02F) {
                continue;
            }
            float h = am * (b.h + b.h2 * lisse((f - 205) / 55) + .12F * sin(f / 11 + b.phase));
            float tour = am * (1 + sin(f / 25 + b.phase));
            PoseStack pose = new PoseStack();
            pose.translate(b.pos.getX() - cam.x + .5, b.pos.getY() - cam.y + .5 + h, b.pos.getZ() - cam.z + .5);
            pose.mulPose(new Matrix4f().rotateXYZ(b.tour.x * tour, b.tour.y * tour, b.tour.z * tour));
            pose.scale(1.002F, 1.002F, 1.002F);
            pose.translate(-.5, -.5, -.5);
            int lumiere = LevelRenderer.getLightColor(monde, b.pos.above());
            mc.getBlockRenderer().renderSingleBlock(b.etat, pose, tampon, lumiere, OverlayTexture.NO_OVERLAY,
                net.neoforged.neoforge.client.model.data.ModelData.EMPTY, null);
        }
        tampon.endBatch();
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
    }

    private void nuee(float f, float t, float dore) {
        ShaderInstance s = CTDShaders.nuee();
        if (s == null) {
            return;
        }
        float eclair = .25F;
        for (int i : Tribulation.imagesFoudre()) {
            eclair = Math.max(eclair, eclat(f - i));
        }
        eclair = Math.max(eclair, f > 226 && f < 240 ? 2.4F : 0);
        Dessin.translucide();
        RenderSystem.setShader(CTDShaders::nuee);
        RenderSystem.setShaderTexture(0, Dessin.tex("bruit"));
        s.safeGetUniform("Temps").set(t);
        s.safeGetUniform("Forme").set(doux(f, 146, 2, 158, 13, 180, 33, 276, 36), doux(f, 146, -4, 172, 3, 182, 4.5F, 236, 4.5F, 246, 12, 274, 37),
            lin(f, 146, 0, 156, 1, 240, 1, 274, .15F), eclair);
        s.safeGetUniform("Dore").set(dore);
        d.debutBrut();
        boolean dessous = d.camera.z < 18;
        for (int i = 0; i < COUCHES_NUEE; i++) {
            float u = (dessous ? COUCHES_NUEE - 1 - i : i) / (COUCHES_NUEE - 1F);
            float z = 18.3F - 4 + 11 * u;
            int c = argb((int) (u * 255) << 16, 1);
            d.point(-36, 11 - 36, z, -36, -36, c);
            d.point(36, 11 - 36, z, 36, -36, c);
            d.point(36, 11 + 36, z, 36, 36, c);
            d.point(-36, 11 + 36, z, -36, 36, c);
        }
        d.fin();
    }

    private static float eclat(float x) {
        return x < -.5F || x > 6 ? 0 : lin(x, -.5F, .35F, 0, 2.4F, 1.2F, .9F, 1.8F, 1.9F, 6, .3F);
    }

    private void runes(String tex, float f, float rayon, float z, float debut, float vitesse, float force) {
        if (f < debut || force <= 0) {
            return;
        }
        d.debut(tex);
        d.disque(new Vector3f(0, 0, z), new Vector3f(rayon, 0, 0), new Vector3f(0, rayon, 0), vitesse * f / 30, lin(f, debut, 0, debut + 30, 1.05F), 0xFFFFFF, force);
        d.fin();
    }

    private void dao(String tex, float f, float rayon, float debut, float vitesse, float force, float taille) {
        if (f < 80 || force <= 0 || taille <= 0) {
            return;
        }
        float r = rayon * taille;
        d.debut(tex);
        d.disque(new Vector3f(0, 7, 7.4F), new Vector3f(r, 0, 0), new Vector3f(0, 0, r), vitesse * f / 30, debut <= 0 ? 1.05F : lin(f, debut, 0, debut + 26, 1.05F), 0xFFFFFF, force);
        d.fin();
    }

    private void symboles(float f, float t) {
        float sol = lin(f, 150, .85F, 222, .9F, 236, 1, 250, .75F, 300, .5F, 322, 0);
        runes("runes_etoile", f, 1.98F, .035F, 16, .5F, sol);
        runes("runes_trigrammes", f, 3.3F, .047F, 22, -.35F, sol);
        runes("runes_branches", f, 4.5F, .059F, 30, .22F, sol);
        runes("runes_mille", f, 5.75F, .071F, 40, -.14F, sol);

        float taille = doux(f, 80, 0, 98, 1.06F, 104, 1, 232, 1, 240, 1.35F, 262, 1.15F);
        float force = lin(f, 80, 0, 92, 1, 150, .9F, 172, .30F, 222, .30F, 236, 1, 258, .75F, 300, .7F, 326, 0);
        float coeur = lin(f, 80, 0, 92, 1, 99, 1, 106, .35F, 132, .35F, 150, .9F, 172, .18F, 222, .18F, 236, 1, 258, .7F, 300, .65F, 326, 0);
        dao("taiji", f, 4.6F * 1.02F, 0, -.35F, coeur, taille);
        dao("dao_trigrammes", f, 6.5F, 88, .16F, force, taille);
        dao("dao_texte", f, 7.9F, 94, -.10F, force, taille);
        dao("dao_rayons", f, 9.4F, 100, .06F, force, taille);

        // silhouette de l'immortel, qui se révèle de bas en haut puis vacille
        float im = lin(f, 98, 0, 104, 1, 128, 1, 131, .35F, 134, 1, 150, 0);
        if (im > 0) {
            float u = lin(f, 98, .02F, 118, 1);
            float h = 12 * 1.12F;
            float bas = .4F * (f - 98) / 40 - .2F;
            d.debut("immortel");
            d.plaque(new Vector3f(0, 4.2F, bas + h * u / 2), new Vector3f(9 * 1.12F / 2, 0, 0), new Vector3f(0, 0, h * u / 2), 0, 1 - u, 1, 1, argb(0xFFC68A, im * .5F));
            d.fin();
        }
    }

    /** L'œil s'ouvre dans l'orage, cherche, puis se fixe sur le joueur : son puits se creuse et s'embrase quand le châtiment tombe. */
    private void oeil(float f, float t) {
        float alpha = lin(f, 177, 0, 183, 1, 243, 1, 249, 0);
        float ouvert = doux(f, 179, 0, 200, 1.05F, 206, 1, 241, 1, 249, .1F);
        float cherche = lin(f, 200, 0, 205, -.8F, 210, -.8F, 215, .7F, 219, .7F, 223, 0);
        float fixe = lisse((f - 221) / 8);
        Vector3f lieu = new Vector3f(0, 1.4F, 12.8F);
        float a = 22 * Mth.DEG_TO_RAD;
        Vector3f v = new Vector3f(0, -sin(a), cos(a)).mul(17.2F * 1.4F / 2 * 352 / 640);
        d.debut("lueur");
        d.plaque(new Vector3f(0, 2.4F, 13), new Vector3f(17, 0, 0), new Vector3f(v).mul(1.5F), 0, 0, 1, 1, argb(0xB56BFF, .45F * alpha * lin(f, 177, 0, 195, 1, 236, 1.6F)));
        d.fin();
        PoseStack repere = d.repere(lieu);
        repere.mulPose(Axis.XP.rotation(a));
        repere.mulPose(Axis.YP.rotation(.15F * cherche));
        float taille = 17.2F * 1.4F / 2 / EyePainter.HALF;
        repere.scale(taille, taille, taille);
        MultiBufferSource.BufferSource tampons = Minecraft.getInstance().renderBuffers().bufferSource();
        new EyePainter(EyePainter.VIOLET, repere, tampons, t, new EyePainter.Look(ouvert, cherche, 0, fixe, alpha)).draw();
        tampons.endBatch();
        Dessin.ouvrir();
        Dessin.additif();
        d.debut("lueur");
        d.lueur(lieu.x, lieu.y - .5F, lieu.z, 5, argb(0xD8B0FF, alpha * (.15F * ouvert + .3F * fixe + .5F * lin(f, 222, 0, 228, 1, 242, .3F))));
        d.fin();
    }

    private void anneaux(float f, float t) {
        if (f < 96 || f > 326) {
            return;
        }
        float[][] def = {{1.7F, .35F, .1F, .10F, OR_CLAIR}, {2.1F, -.45F, .3F, .08F, JADE}, {2.5F, .15F, -.5F, .13F, OR}, {3, 0, .12F, .05F, OR_CLAIR}};
        float force = lin(f, 100, 1, 236, 1, 256, .7F, 300, .7F, 326, 0);
        d.debutCouleur();
        Vector3f p = new Vector3f();
        for (int k = 0; k < 4; k++) {
            float s = doux(f, 96 + 5 * k, 0, 108 + 5 * k, 1.1F, 113 + 5 * k, 1, 230, 1, 240, 1.7F, 256, 1.1F);
            if (s <= 0) {
                continue;
            }
            float r = def[k][0];
            Matrix4f m = new Matrix4f().translate(0, 0, 1.2F + levitation(f) + .25F * sin(f / 14 + k * 2))
                .rotateY(def[k][2] + .25F * cos(f / 29 + k)).rotateX(def[k][1] + .25F * sin(f / 33 + k)).scale(s);
            int n = 96;
            for (int moitie = -1; moitie <= 1; moitie += 2) {
                for (int i = 0; i < n; i++) {
                    for (int q = 0; q < 4; q++) {
                        int j = q == 1 || q == 2 ? i + 1 : i;
                        boolean bord = q >= 2;
                        float a = Mth.TWO_PI * j / n;
                        m.transformPosition(r * cos(a), r * sin(a), bord ? moitie * def[k][3] * .9F : 0, p);
                        float flux = puis(1 - fract((i + .5F) / n * 2 - t * .9F), 3) * .85F + .15F;
                        d.point(p, argb((int) def[k][4], bord ? 0 : flux * force));
                    }
                }
            }
        }
        d.fin();
    }

    private void filaments(float f, float t) {
        float force = lin(f, 45, 0, 62, 1, 120, 1, 149, 0);
        if (force <= 0) {
            return;
        }
        d.debut("halo");
        for (int i = 0; i < filaments.length; i++) {
            float[] g = filaments[i];
            Vector3f[] p = new Vector3f[41];
            for (int k = 0; k <= 40; k++) {
                float u = k / 40F;
                float r = g[1] * puis(1 - u, 1.25F);
                float a = g[0] + g[3] * u * u;
                p[k] = new Vector3f(r * cos(a), r * sin(a) - .18F, 1.02F + Mth.lerp(lisse(u), g[2], 0) + .5F * sin(u * 9 + i) * (1 - u));
            }
            for (int passe = 0; passe < 2; passe++) {
                boolean coeur = passe == 1;
                d.ruban(p, u -> (coeur ? .035F : .16F) * (.5F + u), u -> argb(coeur ? BLANC : (int) g[5],
                    force * borne(u * 3) * (.12F + puis(1 - fract(u * 1.4F - t * 1.5F + g[4]), 4) * (coeur ? .9F : .8F))));
            }
        }
        d.fin();
    }

    private void foudre(float f) {
        d.debut("halo");
        for (Frappe x : frappes) {
            float t = f - x.debut;
            if (t < x.vie[0] || t >= x.vie[x.vie.length - 2]) {
                continue;
            }
            float force = lin(t, x.vie);
            float avance = x.descente ? lin(t, x.vie[0], .05F, 0, 1.01F) : 1.01F;
            float vacille = .8F + .2F * sin(f * 9 + x.debut);
            for (Foudre.Trace r : x.foudre.traces) {
                Vector3f[] p = r.pts();
                Vector3f[] q = r.lisse();
                d.ruban(q, u -> x.foudre.halo * (.25F + .75F * Mth.lerp(u, r.k0(), r.k1())) * Math.min(1, Math.min(u, 1 - u) * 8 + .05F),
                    u -> argb(x.rgb, Mth.lerp(u, r.s0(), r.s1()) > avance ? 0 : force * vacille * .75F * Mth.lerp(u, r.k0(), r.k1())));
                d.ruban(p, u -> x.foudre.coeur * 2.2F * (.25F + .75F * Mth.lerp(u, r.k0(), r.k1())),
                    u -> argb(melange(0xFF000000 | x.rgb, 0xFFFFFFFF, .55F + .45F * Mth.lerp(u, r.k0(), r.k1())), Mth.lerp(u, r.s0(), r.s1()) > avance ? 0 : force * (.35F + .65F * Mth.lerp(u, r.k0(), r.k1()))));
            }
        }
        d.fin();
        d.debut("lueur");
        for (Impact i : impacts) {
            float t = f - i.image;
            if (t >= 0 && t < 14) {
                float r = i.rayon * lin(t, 0, .8F, 4, 1.5F, 14, 1.7F);
                int c = argb(i.rgb, 1 - t / 14);
                d.plaque(new Vector3f(i.lieu.x, i.lieu.y, .06F), new Vector3f(r, 0, 0), new Vector3f(0, r, 0), 0, 0, 1, 1, c);
                d.lueur(i.lieu.x, i.lieu.y, .5F, r * .6F, c);
            }
        }
        d.fin();
        d.debutCouleur();
        Random r = new Random(7);
        for (Impact i : impacts) {
            float t = (f - i.image) / 30;
            for (int k = 0; k < 9; k++) {
                float vx = entre(r, -3, 3);
                float vy = entre(r, -3, 3);
                float vz = entre(r, 3, 8);
                if (t >= 0 && t < .47F) {
                    d.pixel(i.lieu.x + vx * t, i.lieu.y + vy * t, Math.max(.05F, .05F + vz * t - 6 * t * t), .1F * (1 - t * 2), 1, argb(i.rgb, 1));
                }
            }
        }
        d.fin();
    }

    private void lotus(float f) {
        float s = doux(f, 238, .15F, 262, 1.06F, 270, 1) * (1 - lisse((f - 314) / 14));
        if (s <= .01F) {
            return;
        }
        Dessin.translucide();
        RenderSystem.depthMask(true);
        d.debut("petale");
        lotus.dessiner(d, f, Math.max(.12F, levitation(f) - .62F), lin(f, 236, -1.2F, 262, 0, 330, .5F), s, 1);
        d.fin();
        coeurLotus(f, Math.max(.12F, levitation(f) - .62F), s);
        RenderSystem.depthMask(false);
    }

    /** Réceptacle et étamines dorées. */
    private void coeurLotus(float f, float z, float s) {
        d.debutCouleur();
        int n = 28;
        for (int i = 0; i < n; i++) {
            float a0 = Mth.TWO_PI * i / n;
            float a1 = Mth.TWO_PI * (i + 1) / n;
            d.point(.42F * s * cos(a0), .42F * s * sin(a0), z - .1F * s, 0xFF8F6420);
            d.point(.42F * s * cos(a1), .42F * s * sin(a1), z - .1F * s, 0xFF8F6420);
            d.point(.82F * s * cos(a1), .82F * s * sin(a1), z + .33F * s, 0xFFF2B548);
            d.point(.82F * s * cos(a0), .82F * s * sin(a0), z + .33F * s, 0xFFF2B548);
            d.point(0, 0, z + .33F * s, 0xFFFFE39A);
            d.point(.82F * s * cos(a0), .82F * s * sin(a0), z + .33F * s, 0xFFE8A93C);
            d.point(.82F * s * cos(a1), .82F * s * sin(a1), z + .33F * s, 0xFFE8A93C);
            d.point(0, 0, z + .33F * s, 0xFFFFE39A);
        }
        Random r = new Random(11);
        float o = s * lisse((f - 250) / 22);
        for (int i = 0; i < 110 && o > 0; i++) {
            float a = r.nextFloat() * Mth.TWO_PI;
            float r0 = entre(r, .8F, .92F);
            float r1 = r0 + entre(r, .18F, .62F);
            float h = entre(r, .42F, .78F);
            float cx = cos(a);
            float cy = sin(a);
            float e = .012F * o;
            d.point(cx * r0 * o - cy * e, cy * r0 * o + cx * e, z, 0xFFD9A04A);
            d.point(cx * r0 * o + cy * e, cy * r0 * o - cx * e, z, 0xFFD9A04A);
            d.point(cx * r1 * o + cy * e, cy * r1 * o - cx * e, z + h * o, 0xFFFFD27A);
            d.point(cx * r1 * o - cy * e, cy * r1 * o + cx * e, z + h * o, 0xFFFFD27A);
            d.pixel(cx * r1 * o, cy * r1 * o, z + h * o, .085F * o, 1, 0xFFFFC445);
        }
        d.fin();
    }

    private void explosion(float f, float t) {
        // pilier de lumière
        float pilier = lin(f, 235.5F, 0, 236, 1, 254, .42F, 300, .25F, 326, 0);
        if (pilier > 0) {
            float r = doux(f, 236, .5F, 240, 4, 258, 2.6F, 330, 1.9F);
            cylindre(r, 60 * lin(f, 236, .2F, 240, 1), OR, t, .8F, pilier, false);
            cylindre(r * .45F, 60 * lin(f, 236, .2F, 240, 1), OR_CLAIR, t * 1.4F, .8F, pilier, false);
        }
        // onde dorée au sol
        if (f >= 236 && f < 272) {
            cylindre(1 + 36 * (1 - puis(1 - (f - 236) / 36, 2.2F)), 3.5F, OR_CLAIR, t, 5, lin(f, 236, 1, 250, .8F, 272, 0), true);
        }
        // dôme
        if (f >= 236 && f < 258) {
            float r = lin(f, 236, 1, 240, 8, 247, 16, 258, 25);
            float force = lin(f, 236, 1, 258, 0);
            d.debutCouleur();
            int n = 48;
            int k = 16;
            for (int j = 0; j < k; j++) {
                for (int i = 0; i < n; i++) {
                    dome(r, j, i, n, k, force);
                    dome(r, j, i + 1, n, k, force);
                    dome(r, j + 1, i + 1, n, k, force);
                    dome(r, j + 1, i, n, k, force);
                }
            }
            d.fin();
        }
    }

    private void dome(float r, int j, int i, int n, int k, float force) {
        float e = Mth.HALF_PI * j / k;
        float a = Mth.TWO_PI * i / n;
        float nx = cos(e) * cos(a);
        float ny = cos(e) * sin(a);
        float nz = sin(e);
        Vector3f v = new Vector3f(d.camera).sub(nx * r, ny * r, nz * r).normalize();
        float rasant = 1 - Math.abs(v.x * nx + v.y * ny + v.z * nz);
        d.point(nx * r, ny * r, nz * r, argb(OR_CLAIR, force * (rasant * rasant * rasant * .9F + .05F)));
    }

    private void cylindre(float r, float h, int rgb, float t, float repete, float force, boolean onde) {
        d.debut("energie");
        int n = 64;
        for (int i = 0; i < n; i++) {
            for (int q = 0; q < 4; q++) {
                int j = q == 1 || q == 2 ? i + 1 : i;
                boolean haut = q >= 2;
                float a = Mth.TWO_PI * j / n;
                float x = cos(a);
                float y = sin(a);
                float alpha;
                if (onde) {
                    alpha = haut ? 0 : force;
                } else {
                    Vector3f v = new Vector3f(d.camera.x - x * r, d.camera.y - y * r, 0).normalize();
                    alpha = force * puis(Math.abs(v.x * x + v.y * y), 1.4F) * (haut ? .15F : 1);
                }
                d.point(x * r, y * r, haut ? h : .03F, (float) j / n * Math.max(2, repete * 2), haut ? t * .6F : t * .6F + (onde ? .35F : 3), argb(rgb, alpha));
            }
        }
        d.fin();
    }

    private void lueurs(float f) {
        float z = levitation(f);
        float s = f < 44 ? 0 : (lisse((f - 46) / 45) * .55F + .5F * lisse((f - 222) / 16) * (1 - lisse((f - 242) / 14))) * (1 + .12F * sin(f * .55F));
        float fin = 1 - lisse((f - 305) / 20);
        d.debut("lueur");
        if (s > 0) {
            d.lueur(0, -.25F, 1.02F + z, s * 2.6F, argb(OR, .55F * fin));
            d.lueur(0, -.25F, 1.02F + z, s * .9F, argb(BLANC, .55F * fin));
        }
        float aura = lin(f, 60, 0, 110, .22F, 225, .22F, 236, 1, 256, .35F, 326, 0);
        d.lueur(0, .4F, 1.3F + z, 5, argb(OR, aura));
        float sol = lin(f, 20, 0, 70, .30F, 222, .30F, 236, 1, 256, .3F, 322, 0);
        d.plaque(new Vector3f(0, 0, .03F), new Vector3f(8, 0, 0), new Vector3f(0, 8, 0), 0, 0, 1, 1, argb(OR, sol));
        d.fin();
    }

    private void particules(float f) {
        d.debutCouleur();
        if (f < 165) {
            for (float[] p : qi) {
                float dv = f - p[3];
                float u0 = (f - p[4]) / p[5];
                if (dv <= 0 || u0 >= 1) {
                    continue;
                }
                float x = p[0] + .18F * sin(f / 17 + p[7]);
                float y = p[1] + .18F * cos(f / 19 + p[7]);
                float z = p[2] + .012F * dv;
                if (u0 > 0) {
                    float u = puis(u0, 1.9F);
                    float a = p[8] * u;
                    float dx = x * (1 - u);
                    float dy = (y + .18F) * (1 - u);
                    x = dx * cos(a) - dy * sin(a);
                    y = dx * sin(a) + dy * cos(a) - .18F;
                    z = 1.02F + (z - 1.02F) * (1 - u);
                }
                d.pixel(x, y, z, p[6] * lisse(dv / 7) * (.75F + .35F * sin(f * .5F + p[7])) * (1 - .6F * borne(u0)), 1, argb((int) p[9], 1));
            }
        }
        if (f > 236) {
            for (float[] p : ascension) {
                float k = (f - p[0]) / p[6];
                if (k <= 0 || k >= 1) {
                    continue;
                }
                float g = (f - p[0]) / 30;
                float a = p[2] + p[5] * g;
                float r = Mth.lerp(k, p[1], p[8]);
                float s = p[4] * Math.min(1, k * 7) * (1 - lisse((k - .7F) / .3F));
                d.pixel(r * cos(a), r * sin(a), p[7] + p[3] * g * (.6F + .4F * k), s, 1 + p[3] * .35F, argb((int) p[9], .95F));
            }
        }
        d.fin();
    }
}
