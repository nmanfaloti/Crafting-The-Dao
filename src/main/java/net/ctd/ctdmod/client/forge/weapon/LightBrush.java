package net.ctd.ctdmod.client.forge.weapon;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.function.Function;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.Util;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Paints light in the frame of the caster of a power: x to their left, y up, z ahead, in blocks. Everything goes in one
 * draw call, so what is painted first is behind.
 */
public final class LightBrush {
    /** The order is the number the shader knows them by. */
    public enum Light { SLASH, CUT, STAR, SPARK, SMOKE, RIFT, BLADE, SHOCK, GROUND, MOON, PILLAR, NIGHT, FLAME, SCALES, PETAL, ECLIPSE, EYE, TAIJI, SHARD, SEAL, MOLTEN, SIGIL, VEIL, HALF_MOON, FULLMOON,
        BOLT, PALM, FLOWER, TALISMAN, BANNER, GUST, BELL, TIGER, SURF, FIGURE, GATE, INK, SPEAR, LOTUS, CHAIN, PRINT, NIGHTFIRE, SCORCH, NIGHTARC, PYRE, FIREWALL, RING, LIQUID }

    /** Room between two numbers packed with the texture coordinates; the square itself goes from 1 to 3. */
    private static final int PACK = 4;
    private static final ResourceLocation NOISE = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/vfx/tribulation/bruit.png");
    private static ShaderInstance shader;

    /** From the frame of the caster to the camera. */
    private final Matrix4f frame;
    private final Vector3f eye;
    private final BufferBuilder out;

    public LightBrush(Matrix4f frame) {
        this.frame = frame;
        this.eye = new Matrix4f(frame).invert().transformPosition(new Vector3f());
        this.out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    static void registerShader(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "forge_light"),
                    DefaultVertexFormat.POSITION_TEX_COLOR), loaded -> shader = loaded);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static Vector3f v(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    private void corner(Light light, Vector3f p, float u, float v, int rgb, float strength, int seed) {
        Vector3f q = frame.transformPosition(p, new Vector3f());
        out.addVertex(q.x, q.y, q.z).setUv(light.ordinal() * PACK + 2 + u, (seed & 63) * PACK + 2 + v)
                .setColor(Math.round(Mth.clamp(strength, 0, 1) * 255) << 24 | rgb);
    }

    public void quad(Light light, Vector3f at, Vector3f u, Vector3f v, int rgb, float strength, int seed) {
        if (strength < 0.004f) {
            return;
        }
        corner(light, new Vector3f(at).sub(u).sub(v), -1, -1, rgb, strength, seed);
        corner(light, new Vector3f(at).add(u).sub(v), 1, -1, rgb, strength, seed);
        corner(light, new Vector3f(at).add(u).add(v), 1, 1, rgb, strength, seed);
        corner(light, new Vector3f(at).sub(u).add(v), -1, 1, rgb, strength, seed);
    }

    /** 0 at the eye of the viewer, 1 from the given distance on: light that crosses the eye must not blind. */
    public float away(Vector3f p, float distance) {
        return Math.min(1, eye.distance(p) / distance);
    }

    /** Turned to the viewer. */
    public void facing(Light light, Vector3f at, float size, float turn, int rgb, float strength, int seed) {
        if (light == Light.STAR) {                       // seen through the eyes of the caster, it would hide everything
            size = Math.min(size, 0.6f * eye.distance(at));
        }
        oval(light, at, size, size, turn, rgb, strength, seed);
    }

    /** Turned to the viewer, not as high as wide. */
    public void oval(Light light, Vector3f at, float halfWidth, float halfHeight, float turn, int rgb, float strength, int seed) {
        Vector3f toEye = new Vector3f(eye).sub(at);
        if (toEye.lengthSquared() < 0.04f) {
            return;
        }
        toEye.normalize();
        Vector3f right = new Vector3f(0, 1, 0).cross(toEye);
        if (right.lengthSquared() < 1e-4f) {
            right.set(1, 0, 0);
        }
        right.normalize().rotateAxis(turn, toEye.x, toEye.y, toEye.z);
        Vector3f up = new Vector3f(toEye).cross(right).mul(halfHeight);
        quad(light, at, right.mul(halfWidth), up, rgb, strength, seed);
    }

    /** Lying on the ground. */
    public void ground(Light light, float x, float y, float z, float size, int rgb, float strength, int seed) {
        ground(light, x, y, z, size, 0, rgb, strength, seed);
    }

    public void ground(Light light, float x, float y, float z, float size, float turn, int rgb, float strength, int seed) {
        float c = size * Mth.cos(turn);
        float s = size * Mth.sin(turn);
        quad(light, v(x, y, z), v(c, 0, s), v(-s, 0, c), rgb, strength, seed);
    }

    /** A line on the ground, from a point towards an angle (0 is ahead, a quarter turn is to the left). */
    void ray(Light light, float x, float y, float z, float angle, float from, float to, float halfWidth, int rgb, float strength, int seed) {
        float s = Mth.sin(angle);
        float c = Mth.cos(angle);
        float half = Math.max(0.01f, (to - from) / 2);
        float mid = (from + to) / 2;
        quad(light, v(x + mid * s, y, z + mid * c), v(halfWidth * c, 0, -halfWidth * s), v(half * s, 0, half * c), rgb, strength, seed);
    }

    /** A number along a ribbon, 0 at its first point, 1 at its last. */
    public interface Along {
        float at(float progress);
    }

    /**
     * A strip through points, turned to the viewer.
     *
     * @param whole whether the light is stretched over it all; if not, it is repeated on each part
     */
    public void ribbon(Light light, Vector3f[] p, Along halfWidth, int rgb, Along strength, boolean whole, int seed) {
        int last = p.length - 1;
        Vector3f before = null;
        for (int i = 0; i <= last; i++) {
            float k = (float) i / last;
            Vector3f side = new Vector3f(p[Math.min(last, i + 1)]).sub(p[Math.max(0, i - 1)]).cross(new Vector3f(eye).sub(p[i]));
            if (side.lengthSquared() < 1e-8f) {
                side.set(1, 0, 0);
            }
            side.normalize(Math.max(1e-3f, halfWidth.at(k)));
            if (i > 0) {
                float l = (i - 1f) / last;
                float v0 = whole ? 2 * l - 1 : -1;
                float v1 = whole ? 2 * k - 1 : 1;
                corner(light, new Vector3f(p[i - 1]).sub(before), -1, v0, rgb, strength.at(l), seed);
                corner(light, new Vector3f(p[i - 1]).add(before), 1, v0, rgb, strength.at(l), seed);
                corner(light, new Vector3f(p[i]).add(side), 1, v1, rgb, strength.at(k), seed);
                corner(light, new Vector3f(p[i]).sub(side), -1, v1, rgb, strength.at(k), seed);
            }
            before = side;
        }
    }

    /** A curtain of light standing around a circle, its foot on the ground. */
    void wall(float radius, float height, int rgb, float strength, int seed) {
        int parts = 24;
        for (int i = 0; i < parts && strength > 0.004f; i++) {
            Vector3f from = onRim(radius, i, parts);
            Vector3f to = onRim(radius, i + 1, parts);
            float shown = strength * away(from, 1.6f);
            corner(Light.PILLAR, from, -0.3f, -1, rgb, shown, seed + i);
            corner(Light.PILLAR, to, 0.3f, -1, rgb, shown, seed + i);
            corner(Light.PILLAR, to.add(0, height, 0), 0.3f, 1, rgb, shown, seed + i);
            corner(Light.PILLAR, from.add(0, height, 0), -0.3f, 1, rgb, shown, seed + i);
        }
    }

    private static Vector3f onRim(float radius, int i, int parts) {
        float w = Mth.TWO_PI * i / parts;
        return v(radius * Mth.cos(w), 0.03f, radius * Mth.sin(w));
    }

    /**
     * The circle of the one who strikes: it opens while they gather, flares when they strike, then flies apart.
     *
     * @param t      seconds since the strike, negative before
     * @param charge seconds from the start to the strike
     */
    void sigil(float t, float charge, int rank, int rgb) {
        float open = LightArt.ramp(t, -charge, 0.6f * charge);
        float after = Mth.clamp(t / 0.7f, 0, 1);
        float shown = open * (1 - after) * (1 - after);
        if (shown <= 0) {
            return;
        }
        float radius = (1.5f + 0.38f * rank) * (0.35f + 0.65f * open) * (1 + 0.7f * LightArt.burst(Math.max(0, t), 0.7f));
        float flare = LightArt.fade(t, 0, 0.25f);
        ground(Light.SIGIL, 0, 0.035f, 0, radius, 0.6f * open * open, rgb, shown * (0.7f + 0.3f * flare), rank);
        wall(radius * 0.96f, (0.5f + 0.28f * rank) * open * (1 + 1.5f * flare), rgb, shown * (0.28f + 0.2f * flare), 3);
        for (int i = 0; i < 6 * rank; i++) {                                      // embers rising from the rim
            float way = Mth.frac((t + charge) * 0.9f + i * 0.382f);
            float w = i * 2.4f + 0.5f * way;
            Vector3f at = v(radius * Mth.cos(w), (0.6f + 0.35f * rank) * way, radius * Mth.sin(w));
            line(Light.SPARK, new Vector3f(at).sub(0, 0.22f, 0), at, 0.035f, rgb, shown * Mth.sin(way * Mth.PI), i);
        }
    }

    /**
     * A wall that goes once round a vertical axis: a bell, a whirlwind.
     *
     * @param foot   the lowest point of the axis
     * @param radius at each height, from 0 to 1
     * @param lean   how far the axis is from the vertical at each height, in blocks
     */
    public void round(Light light, Vector3f foot, float high, Along radius, Function<Float, Vector3f> lean, int rgb, float strength, int seed) {
        int rows = 10;
        int parts = 20;
        for (int row = 0; row < rows && strength > 0.004f; row++) {
            float low = (float) row / rows;
            float top = (row + 1f) / rows;
            for (int i = 0; i < parts; i++) {
                float u = 2f * i / parts - 1;
                float v = 2f * (i + 1) / parts - 1;
                corner(light, about(foot, high, low, radius, lean, u), u, 2 * low - 1, rgb, strength, seed);
                corner(light, about(foot, high, low, radius, lean, v), v, 2 * low - 1, rgb, strength, seed);
                corner(light, about(foot, high, top, radius, lean, v), v, 2 * top - 1, rgb, strength, seed);
                corner(light, about(foot, high, top, radius, lean, u), u, 2 * top - 1, rgb, strength, seed);
            }
        }
    }

    private static Vector3f about(Vector3f foot, float high, float up, Along radius, Function<Float, Vector3f> lean, float turn) {
        float far = radius.at(up);
        return new Vector3f(foot).add(lean.apply(up)).add(far * Mth.cos(turn * Mth.PI), up * high, far * Mth.sin(turn * Mth.PI));
    }

    /** From one point to another, as wide as asked across the view. */
    public void line(Light light, Vector3f from, Vector3f to, float halfWidth, int rgb, float strength, int seed) {
        Vector3f middle = new Vector3f(from).add(to).mul(0.5f);
        Vector3f half = new Vector3f(to).sub(from).mul(0.5f);
        Vector3f side = new Vector3f(half).cross(new Vector3f(eye).sub(middle));
        if (side.lengthSquared() > 1e-8f) {
            float k = Mth.clamp(new Vector3f(eye).sub(middle).dot(half) / half.lengthSquared(), -1, 1);
            strength *= away(new Vector3f(middle).fma(k, half), Math.max(0.01f, 2.5f * halfWidth));
            quad(light, middle, side.normalize(halfWidth), half, rgb, strength, seed);
        }
    }

    /**
     * The trail of a blade that sweeps a part of a disc.
     *
     * @param u    where the angle 0 is, seen from the centre
     * @param w    where the angle of a quarter turn is
     * @param from angle of the tail, in radians
     * @param to   angle of the head
     */
    public void sweep(Vector3f centre, Vector3f u, Vector3f w, float inner, float outer, float from, float to, int rgb, float strength, int seed) {
        int parts = Math.max(2, Mth.ceil(Math.abs(to - from) * 9));
        for (int i = 0; i < parts; i++) {
            float k = (float) i / parts;
            float l = (i + 1f) / parts;
            // the trail narrows towards its tail
            corner(Light.SLASH, onDisc(centre, u, w, Mth.lerp(k, outer * 0.93f, inner), Mth.lerp(k, from, to)), -1, 2 * k - 1, rgb, strength, seed);
            corner(Light.SLASH, onDisc(centre, u, w, outer, Mth.lerp(k, from, to)), 1, 2 * k - 1, rgb, strength, seed);
            corner(Light.SLASH, onDisc(centre, u, w, outer, Mth.lerp(l, from, to)), 1, 2 * l - 1, rgb, strength, seed);
            corner(Light.SLASH, onDisc(centre, u, w, Mth.lerp(l, outer * 0.93f, inner), Mth.lerp(l, from, to)), -1, 2 * l - 1, rgb, strength, seed);
        }
    }

    /** The trail of a blade whose two ends went through these points, its head last. */
    public void trail(Light light, Vector3f[] inner, Vector3f[] outer, int rgb, float strength, int seed) {
        trail(light, inner, outer, 1, rgb, strength, seed);
    }

    /** @param head where the light is cut, from -1 at its tail to 1: right before its very head, that fades, two trails can meet */
    public void trail(Light light, Vector3f[] inner, Vector3f[] outer, float head, int rgb, float strength, int seed) {
        int last = outer.length - 1;
        for (int i = 0; i < last; i++) {
            float v0 = (1 + head) * i / last - 1;
            float v1 = (1 + head) * (i + 1) / last - 1;
            corner(light, inner[i], -1, v0, rgb, strength, seed);
            corner(light, outer[i], 1, v0, rgb, strength, seed);
            corner(light, outer[i + 1], 1, v1, rgb, strength, seed);
            corner(light, inner[i + 1], -1, v1, rgb, strength, seed);
        }
    }

    private static Vector3f onDisc(Vector3f centre, Vector3f u, Vector3f w, float radius, float angle) {
        return new Vector3f(u).mul(radius * Mth.cos(angle)).fma(radius * Mth.sin(angle), w).add(centre);
    }

    /** Darkens all that is already drawn: light looks brighter in the dark. */
    void night(int rgb, float strength) {
        Vector3f toEye = new Vector3f();
        Matrix4f back = new Matrix4f(RenderSystem.getModelViewMatrix()).invert();
        // a wall right in front of the eye, given in the frame of the camera
        Vector3f ahead = back.transformDirection(new Vector3f(0, 0, -1), toEye).mul(0.1f);
        Vector3f right = back.transformDirection(new Vector3f(1, 0, 0), new Vector3f());
        Vector3f up = back.transformDirection(new Vector3f(0, 1, 0), new Vector3f());
        Matrix4f undo = new Matrix4f(frame).invert();
        quad(Light.NIGHT, undo.transformPosition(ahead), undo.transformDirection(right), undo.transformDirection(up), rgb, strength, 0);
    }

    public void paint() {
        paint(false);
    }

    /** @param solid whether it hides what is behind it and is drawn later */
    void paint(boolean solid) {
        MeshData mesh = out.build();
        if (mesh == null) {
            return;
        }
        if (shader == null) {
            mesh.close();
            return;
        }
        shader.safeGetUniform("Temps").set((Util.getMillis() % 1_000_000) / 1000f);
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, NOISE);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(solid);
        RenderSystem.disableCull();
        BufferUploader.drawWithShader(mesh);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }
}
