package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Tracé dans le repère de la scène Blender : x vers la droite, y vers l'arrière du joueur, z vers le haut,
 * origine à ses pieds. Tout est converti en coordonnées relatives à la caméra.
 */
final class Dessin {

    private final Vector3f origine = new Vector3f();
    private final Vector3f droite;
    private final Vector3f arriere;
    /** Caméra dans le repère de la scène. */
    final Vector3f camera = new Vector3f();
    /** Axes de l'écran dans le repère de la scène. */
    final Vector3f ecranX = new Vector3f();
    final Vector3f ecranY = new Vector3f();
    private BufferBuilder tampon;
    private final Vector3f tmp = new Vector3f();

    Dessin(float yaw) {
        float a = yaw * Mth.DEG_TO_RAD;
        arriere = new Vector3f(Mth.sin(a), 0, -Mth.cos(a));
        droite = new Vector3f(-arriere.z, 0, arriere.x);
    }

    void placer(Vec3 base, Vec3 cam, Vector3f gauche, Vector3f haut) {
        origine.set((float) (base.x - cam.x), (float) (base.y - cam.y), (float) (base.z - cam.z));
        versScene(new Vector3f(origine).negate(), camera);
        versScene(new Vector3f(gauche).negate(), ecranX);
        versScene(haut, ecranY);
    }

    private void versScene(Vector3f monde, Vector3f sortie) {
        sortie.set(monde.dot(droite), monde.dot(arriere), monde.y);
    }

    /** Convertit sur place un vecteur du monde (relatif aux pieds du joueur) vers la scène. */
    Vector3f scene(Vector3f v) {
        return v.set(v.dot(droite), v.dot(arriere), v.y);
    }

    /** Convertit sur place une position du monde (relative aux pieds du joueur) en position relative à la caméra. */
    Vector3f versCamera(Vector3f v) {
        return v.add(origine);
    }

    /** Convertit sur place une position relative à la caméra vers la scène. */
    Vector3f deCamera(Vector3f v) {
        return scene(v.sub(origine));
    }

    /** Repère du jeu à cette place de la scène, tourné comme le joueur : z devant lui, y vers le haut. */
    PoseStack repere(Vector3f place) {
        PoseStack pose = new PoseStack();
        pose.translate(origine.x + droite.x * place.x + arriere.x * place.y, origine.y + place.z, origine.z + droite.z * place.x + arriere.z * place.y);
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(-arriere.x, -arriere.z)));
        return pose;
    }

    /** Position dans le monde d'un point de la scène. */
    Vec3 monde(Vec3 base, float x, float y, float z) {
        return base.add(droite.x * x + arriere.x * y, z, droite.z * x + arriere.z * y);
    }

    static ResourceLocation tex(String nom) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/vfx/tribulation/" + nom + ".png");
    }

    /** Prépare le tracé des effets : mélange additif, faces des deux côtés, test de profondeur actif sans écriture. */
    static void ouvrir() {
        RenderSystem.enableBlend();
        additif();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.enableDepthTest();
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    /** Rend à Minecraft l'état qu'il attend. */
    static void fermer() {
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    static void additif() {
        RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
    }

    static void translucide() {
        RenderSystem.blendFuncSeparate(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
    }

    /**
     * Mélange qui retire du fond la couleur tracée, à préparer avec {@link #ombre} : il donne du corps aux effets sur
     * un fond clair. « halo » et « lueur » sont opaques sur fond noir, le mélange translucide y laisserait des rectangles.
     */
    static void absorbant() {
        RenderSystem.blendFuncSeparate(SourceFactor.ZERO, DestFactor.ONE_MINUS_SRC_COLOR, SourceFactor.ZERO, DestFactor.ONE);
    }

    /** Couleur à tracer en mélange absorbant pour teinter le fond en {@code rgb}, selon {@code force} (0 à 1). */
    static int ombre(int rgb, float force) {
        float f = Mth.clamp(force, 0, 1);
        return 0xFF000000 | (int) (f * (0xFF - (rgb >> 16 & 0xFF))) << 16 | (int) (f * (0xFF - (rgb >> 8 & 0xFF))) << 8
            | (int) (f * (0xFF - (rgb & 0xFF)));
    }

    void debut(String texture) {
        debut(tex(texture));
    }

    void debut(ResourceLocation texture) {
        RenderSystem.setShader(CTDShaders::effet);
        RenderSystem.setShaderTexture(0, texture);
        debutBrut();
    }

    /** Commence un tracé texturé avec le shader déjà choisi. */
    void debutBrut() {
        tampon = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    void debutCouleur() {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        tampon = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
    }

    void fin() {
        MeshData m = tampon.build();
        if (m != null) {
            BufferUploader.drawWithShader(m);
        }
        tampon = null;
    }

    private void position(float x, float y, float z) {
        tmp.set(origine).add(droite.x * x + arriere.x * y, z, droite.z * x + arriere.z * y);
        tampon.addVertex(tmp.x, tmp.y, tmp.z);
    }

    void point(float x, float y, float z, float u, float v, int c) {
        position(x, y, z);
        tampon.setUv(u, v).setColor(c);
    }

    void point(float x, float y, float z, int c) {
        position(x, y, z);
        tampon.setColor(c);
    }

    void point(Vector3f p, int c) {
        point(p.x, p.y, p.z, c);
    }

    static int argb(int rgb, float alpha) {
        return Mth.clamp((int) (alpha * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    /** Rectangle texturé : centre, demi-axes U (droite) et V (haut), sous-rectangle de texture. */
    void plaque(Vector3f c, Vector3f u, Vector3f v, float u0, float v0, float u1, float v1, int col) {
        point(c.x - u.x - v.x, c.y - u.y - v.y, c.z - u.z - v.z, u0, v1, col);
        point(c.x + u.x - v.x, c.y + u.y - v.y, c.z + u.z - v.z, u1, v1, col);
        point(c.x + u.x + v.x, c.y + u.y + v.y, c.z + u.z + v.z, u1, v0, col);
        point(c.x - u.x + v.x, c.y - u.y + v.y, c.z - u.z + v.z, u0, v0, col);
    }

    /**
     * Disque texturé tracé progressivement, avec une tête lumineuse.
     *
     * @param progres part déjà tracée, de 0 à 1
     */
    void disque(Vector3f c, Vector3f u, Vector3f v, float rotation, float progres, int rgb, float alpha) {
        int n = 72;
        for (int i = 0; i < n; i++) {
            float p = (i + .5F) / n;
            if (p > progres) {
                break;
            }
            float tete = progres < 1 ? Courbe.borne(1 - (progres - p) / .06F) : 0;
            int col = argb(tete > .3F ? 0xFFF2D0 : rgb, Math.min(1, alpha * (1 + tete)));
            float a0 = Mth.TWO_PI * i / n;
            float a1 = Mth.TWO_PI * (i + 1) / n;
            secteur(c, u, v, rotation, 0, 0, col);
            secteur(c, u, v, rotation, a0, 1.42F, col);
            secteur(c, u, v, rotation, (a0 + a1) / 2, 1.42F, col);
            secteur(c, u, v, rotation, a1, 1.42F, col);
        }
    }

    private void secteur(Vector3f c, Vector3f u, Vector3f v, float rot, float a, float r, int col) {
        // borné au carré de la texture
        float x = Courbe.sin(a) * r;
        float y = Courbe.cos(a) * r;
        float m = Math.max(1, Math.max(Math.abs(x), Math.abs(y)));
        x /= m;
        y /= m;
        float xr = x * Courbe.cos(rot) - y * Courbe.sin(rot);
        float yr = x * Courbe.sin(rot) + y * Courbe.cos(rot);
        point(c.x + u.x * xr + v.x * yr, c.y + u.y * xr + v.y * yr, c.z + u.z * xr + v.z * yr, .5F + x / 2, .5F - y / 2, col);
    }

    /** Carré tourné vers la caméra, étiré verticalement. */
    void pixel(float x, float y, float z, float t, float etire, int c) {
        float h = t / 2;
        float ax = ecranX.x * h;
        float ay = ecranX.y * h;
        float az = ecranX.z * h;
        float bx = ecranY.x * h;
        float by = ecranY.y * h;
        float bz = ecranY.z * h;
        if (etire > 1) {
            bx = 0;
            by = 0;
            bz = h * etire;
        }
        point(x - ax - bx, y - ay - by, z - az - bz, c);
        point(x + ax - bx, y + ay - by, z + az - bz, c);
        point(x + ax + bx, y + ay + by, z + az + bz, c);
        point(x - ax + bx, y - ay + by, z - az + bz, c);
    }

    /** Halo rond tourné vers la caméra (texture « lueur »). */
    void lueur(float x, float y, float z, float rayon, int c) {
        plaque(new Vector3f(x, y, z), new Vector3f(ecranX).mul(rayon), new Vector3f(ecranY).mul(rayon), 0, 0, 1, 1, c);
    }

    interface Couleur {
        int a(float u);
    }

    interface Largeur {
        float a(float u);
    }

    /** Ruban tourné vers la caméra (texture « halo », dégradé dans la largeur). */
    void ruban(Vector3f[] p, Largeur largeur, Couleur couleur) {
        int n = p.length;
        Vector3f t = new Vector3f();
        Vector3f vue = new Vector3f();
        Vector3f avant = new Vector3f();
        int cAvant = 0;
        for (int i = 0; i < n; i++) {
            t.set(p[Math.min(i + 1, n - 1)]).sub(p[Math.max(i - 1, 0)]);
            vue.set(camera).sub(p[i]);
            t.cross(vue);
            float u = (float) i / (n - 1);
            float l = largeur.a(u);
            if (t.lengthSquared() < 1e-10F) {
                t.set(ecranX);
            }
            t.normalize(l);
            int c = couleur.a(u);
            if (i > 0 && (c >>> 24 | cAvant >>> 24) != 0) {
                Vector3f a = p[i - 1];
                Vector3f b = p[i];
                point(a.x - avant.x, a.y - avant.y, a.z - avant.z, 0, .5F, cAvant);
                point(b.x - t.x, b.y - t.y, b.z - t.z, 0, .5F, c);
                point(b.x + t.x, b.y + t.y, b.z + t.z, 1, .5F, c);
                point(a.x + avant.x, a.y + avant.y, a.z + avant.z, 1, .5F, cAvant);
            }
            avant.set(t);
            cAvant = c;
        }
    }
}
