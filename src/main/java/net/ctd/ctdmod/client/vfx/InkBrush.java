package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.minecraft.Util;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import java.io.IOException;

/**
 * Paints with black and white ink at places of the world, in blocks. Unlike light, it hides what is behind it. Everything goes in one draw call,
 * so what is painted first is behind.
 */
public final class InkBrush {
    /** The order is the number the shader knows them by. */
    private enum Shape { STROKE, HALVES, CIRCLE, SWIRL, SPLASH, SQUARES, COVER, SURGE, DROP, JET, RIPPLES, POOL }

    /** Which of the two, for the shader. */
    public static final float BLACK = 0;
    public static final float WHITE = 1;

    /** Room between two numbers packed with the texture coordinates; those of a shape are around its middle. */
    private static final int PACK = 8;
    private static final int SEEDS = 64;
    /** The shader counts the edge of what covers the ground in as many blocks. */
    private static final float COVER_UNIT = 20;
    /** The grain of the ink is the same again after so many blocks: the numbers stay small. */
    private static final double GRAIN = 400;
    private static final int AROUND = 48;
    /** The same for a wave that stands: one is often right before it, and its corners would be seen. */
    private static final int WAVE_AROUND = 144;
    /** Of a curl: its parts, how far round it goes, in radians, and when it starts to let go, as a share of its life. */
    private static final int CURL = 9;
    private static final float BENDS = 2.5f;
    private static final float LETS_GO = 0.45f;
    private static final int SIZE = 1 << 14;
    private static final float LIFT = 0.04f;
    private static final float FAINT = 0.004f;
    private static final ResourceLocation NOISE = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/vfx/tribulation/bruit.png");
    /** Its own: that of the game is already taken by the light painted at the same time. */
    private static final ByteBufferBuilder MEMORY = new ByteBufferBuilder(SIZE);

    private static ShaderInstance shader;

    /** A number along a stroke, 0 at its tail, 1 at its head. */
    public interface Along {
        float at(float progress);
    }

    private final FxBrush fx;
    private final BufferBuilder out = new BufferBuilder(MEMORY, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

    /** Only one of them at a time, until it has {@link #paint}ed. */
    public InkBrush(FxBrush fx) {
        this.fx = fx;
    }

    private void corner(Shape shape, Vec3 at, double u, double v, float tone, float a, float b, float shown, int seed) {
        Vec3 p = at.subtract(fx.camera());
        out.addVertex((float) p.x, (float) p.y, (float) p.z).setUv((float) (shape.ordinal() * PACK + PACK / 2 + u), (float) ((seed & SEEDS - 1) * PACK + PACK / 2 + v))
                .setColor(share(tone), share(a), share(b), share(shown));
    }

    private static int share(float value) {
        return Math.round(Mth.clamp(value, 0, 1) * 255);
    }

    private void quad(Shape shape, Vec3 at, Vec3 u, Vec3 v, float tone, float a, float b, float shown, int seed) {
        if (shown < FAINT) {
            return;
        }
        corner(shape, at.subtract(u).subtract(v), -1, -1, tone, a, b, shown, seed);
        corner(shape, at.add(u).subtract(v), 1, -1, tone, a, b, shown, seed);
        corner(shape, at.add(u).add(v), 1, 1, tone, a, b, shown, seed);
        corner(shape, at.subtract(u).add(v), -1, 1, tone, a, b, shown, seed);
    }

    /** Lying on the ground. @param turn in radians, from where x goes to where z does */
    private void flat(Shape shape, Vec3 at, float size, float turn, float tone, float a, float b, float shown, int seed) {
        double c = size * Mth.cos(turn);
        double s = size * Mth.sin(turn);
        quad(shape, at.add(0, LIFT, 0), new Vec3(c, 0, s), new Vec3(-s, 0, c), tone, a, b, shown, seed);
    }

    private void facing(Shape shape, Vec3 at, float half, float tone, float a, float shown, int seed) {
        Vec3 eye = fx.camera().subtract(at);
        if (eye.lengthSqr() < half * half * 0.3) {                       // it would hide everything
            return;
        }
        Vec3 right = new Vec3(eye.z, 0, -eye.x);
        right = right.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : right.normalize();
        quad(shape, at, right.scale(half), eye.normalize().cross(right).scale(half), tone, a, 0, shown, seed);
    }

    // ------------------------------------------------------------------ strokes

    /**
     * A stroke of the brush through points, turned to the viewer.
     *
     * @param dry how many gaps its hairs leave, 0 to 1
     */
    public void stroke(Vec3[] points, Along half, float tone, float dry, float shown, int seed) {
        int last = points.length - 1;
        Vec3 before = null;
        for (int i = 0; i <= last && shown >= FAINT; i++) {
            float k = (float) i / last;
            Vec3 side = points[Math.min(last, i + 1)].subtract(points[Math.max(0, i - 1)]).cross(fx.camera().subtract(points[i]));
            side = (side.lengthSqr() < 1e-8 ? new Vec3(1, 0, 0) : side.normalize()).scale(half.at(k));
            if (i > 0) {
                strip(points[i - 1].subtract(before), points[i - 1].add(before), points[i].add(side), points[i].subtract(side), (i - 1f) / last, k, tone, dry, shown, seed);
            }
            before = side;
        }
    }

    /** One between two edges: a sheet, as what a blade leaves. */
    public void sheet(Vec3[] inner, Vec3[] outer, float tone, float dry, float shown, int seed) {
        int last = outer.length - 1;
        for (int i = 0; i < last && shown >= FAINT; i++) {
            strip(inner[i], outer[i], outer[i + 1], inner[i + 1], (float) i / last, (i + 1f) / last, tone, dry, shown, seed);
        }
    }

    private void strip(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float from, float to, float tone, float dry, float shown, int seed) {
        corner(Shape.STROKE, a, -1, 2 * from - 1, tone, dry, 0, shown, seed);
        corner(Shape.STROKE, b, 1, 2 * from - 1, tone, dry, 0, shown, seed);
        corner(Shape.STROKE, c, 1, 2 * to - 1, tone, dry, 0, shown, seed);
        corner(Shape.STROKE, d, -1, 2 * to - 1, tone, dry, 0, shown, seed);
    }

    // ------------------------------------------------------------------ on the ground

    /**
     * The two halves of the great ultimate, one shape.
     *
     * @param turn  as {@link net.ctd.ctdmod.skill.art.score.Halves} has it
     * @param black how near that half is to strike, 0 to 1, and {@code white} the other: when one does, the other one fades
     */
    public void halves(Vec3 at, float size, float turn, float black, float white, float shown) {
        flat(Shape.HALVES, at, size, turn, 0, black, white, shown, 0);
    }

    /** The same in any plane, still. */
    public void halves(Vec3 at, Vec3 u, Vec3 v, float shown) {
        quad(Shape.HALVES, at, u, v, 0, 0, 0, shown, 0);
    }

    /** A ring in one stroke. @param drawn how much of it is there, 0 to 1 @param thick 0 to 1 */
    public void circle(Vec3 at, float size, float turn, float drawn, float thick, float tone, float shown, int seed) {
        flat(Shape.CIRCLE, at, size, turn, tone, drawn, thick, shown, seed);
    }

    /** Water that turns and goes down. @param fast 0 to 1 @param hole its width, as a share of the size */
    public void swirl(Vec3 at, float size, float fast, float hole, float shown) {
        flat(Shape.SWIRL, at, size, 0, 0, fast, hole, shown, 0);
    }

    /**
     * Squares of both inks, all within a circle.
     *
     * @param half    how many squares there are from the middle to the edge
     * @param white   which ones strike next
     * @param come    how near that is, 0 to 1
     * @param boiling how much what has just struck still moves, 0 to 1
     */
    public void squares(Vec3 at, float size, int half, boolean white, float come, float boiling, float shown) {
        flat(Shape.SQUARES, at, size, 0, 0, Mth.clamp(come, 0, 0.99f) / 2 + (white ? 0.5f : 0), boiling, shown, half);
    }

    /** Ink over a whole circle of ground, but for a smaller one. @param size of the whole @param spared where nothing is, and its size */
    public void cover(Vec3 at, float size, Vec3 spared, float hole, float tone, float shown) {
        Vec3 up = new Vec3(0, LIFT, 0);
        for (int i = 0; i < AROUND && shown >= FAINT; i++) {
            Vec3 a = way(i);
            Vec3 b = way(i + 1);
            double farA = Math.max(0.01, toEdge(at, size, spared, a) - hole);
            double farB = Math.max(0.01, toEdge(at, size, spared, b) - hole);
            corner(Shape.COVER, spared.add(a.scale(hole)).add(up), 0, 0, tone, 0, 0, shown, 0);
            corner(Shape.COVER, spared.add(a.scale(hole + farA)).add(up), farA / COVER_UNIT, 0, tone, 0, 0, shown, 0);
            corner(Shape.COVER, spared.add(b.scale(hole + farB)).add(up), farB / COVER_UNIT, 0, tone, 0, 0, shown, 0);
            corner(Shape.COVER, spared.add(b.scale(hole)).add(up), 0, 0, tone, 0, 0, shown, 0);
        }
    }

    private static Vec3 way(int part) {
        return way(part, AROUND);
    }

    private static Vec3 way(int part, int parts) {
        float angle = Mth.TWO_PI * part / parts;
        return new Vec3(Mth.cos(angle), 0, Mth.sin(angle));
    }

    /** How far a circle is from a point in it, along a way. */
    private static double toEdge(Vec3 middle, double size, Vec3 from, Vec3 way) {
        Vec3 off = from.subtract(middle).multiply(1, 0, 1);
        double along = off.dot(way);
        return -along + Math.sqrt(Math.max(0, along * along - off.lengthSqr() + size * size));
    }

    /** Rings that run on the water. @param gone 0 to 1 */
    public void ripples(Vec3 at, float size, float gone, float shown) {
        flat(Shape.RIPPLES, at, size, 0, 0, gone, 0, shown, 0);
    }

    /** Ink that spreads. @param open 0 to 1 */
    public void pool(Vec3 at, float size, float open, float tone, float shown, int seed) {
        flat(Shape.POOL, at, size, seed, tone, open, 0, shown, seed);
    }

    // ------------------------------------------------------------------ standing

    /** Ink thrown all around, facing the viewer. @param gone 0 to 1 */
    public void splash(Vec3 at, float size, float tone, float gone, float shown, int seed) {
        facing(Shape.SPLASH, at, size, tone, gone, shown, seed);
    }

    /** A drop, drawn out behind it. @param motion where it goes, as long as its tail, in blocks */
    public void drop(Vec3 at, Vec3 motion, float radius, float tone, float shown, int seed) {
        Vec3 eye = fx.camera().subtract(at);
        Vec3 way = motion.subtract(eye.scale(motion.dot(eye) / Math.max(1e-6, eye.lengthSqr())));   // as the viewer sees it
        double length = way.length();
        way = length < 1e-4 ? new Vec3(0, -1, 0) : way.scale(1 / length);
        Vec3 side = way.cross(eye);
        if (side.lengthSqr() > 1e-8) {
            double half = radius + length / 2;
            quad(Shape.DROP, at.subtract(way.scale(half - radius)), side.normalize().scale(radius), way.scale(half), tone, (float) (radius / half), 0, shown, seed);
        }
    }

    /**
     * Ink thrown up that bends over and falls, as the claw of a wave.
     *
     * @param way  where it bends to, flat, of length 1
     * @param gone 0 to 1, its whole life
     */
    public void curl(Vec3 foot, Vec3 way, float high, float reach, float half, float tone, float gone, float shown, int seed) {
        if (gone <= 0 || gone >= 1) {
            return;
        }
        float grown = BENDS * (1 - (1 - gone) * (1 - gone) * (1 - gone));
        float left = Mth.clamp((gone - LETS_GO) / (1 - LETS_GO), 0, 1);
        Vec3[] points = new Vec3[CURL];
        for (int i = 0; i < CURL; i++) {
            float on = grown * i / (CURL - 1);
            points[i] = foot.add(way.scale(reach * (1 - Mth.cos(on)) / 2)).add(0, high * (Mth.sin(on) - 0.35f * left * left), 0);
        }
        stroke(points, on -> half * (1.15f - 0.95f * on * on), tone, left, shown * (1 - left * left), seed);
    }

    /** A jet out of the ground. @param gone 0 to 1, its whole life */
    public void jet(Vec3 foot, float half, float high, float tone, float gone, float shown, int seed) {
        Vec3 eye = fx.camera().subtract(foot).multiply(1, 0, 1);
        if (gone > 0 && gone < 1 && eye.lengthSqr() > half * half) {
            Vec3 across = new Vec3(eye.z, 0, -eye.x).normalize().scale(half);
            quad(Shape.JET, foot.add(0, high / 2, 0), across, new Vec3(0, high / 2, 0), tone, gone, 0, shown, seed);
        }
    }

    /** A wave that stands round a place. @param lean how much farther out its crest is than its foot, in blocks */
    public void surge(Vec3 foot, float radius, float lean, float high, float tone, float shown, int seed) {
        for (int i = 0; i < WAVE_AROUND && shown >= FAINT; i++) {
            Vec3 a = way(i, WAVE_AROUND);
            Vec3 b = way(i + 1, WAVE_AROUND);
            double u = 2.0 * i / WAVE_AROUND - 1;
            double w = 2.0 * (i + 1) / WAVE_AROUND - 1;
            // bent twice, as a wave that is about to fall
            Vec3 low = new Vec3(0, high * 0.55, 0);
            Vec3 top = new Vec3(0, high, 0);
            double knee = radius + lean * 0.22;
            double crest = radius + lean;
            corner(Shape.SURGE, foot.add(a.scale(radius)), u, -1, tone, 0, 0, shown, seed);
            corner(Shape.SURGE, foot.add(b.scale(radius)), w, -1, tone, 0, 0, shown, seed);
            corner(Shape.SURGE, foot.add(b.scale(knee)).add(low), w, 0.1, tone, 0, 0, shown, seed);
            corner(Shape.SURGE, foot.add(a.scale(knee)).add(low), u, 0.1, tone, 0, 0, shown, seed);
            corner(Shape.SURGE, foot.add(a.scale(knee)).add(low), u, 0.1, tone, 0, 0, shown, seed);
            corner(Shape.SURGE, foot.add(b.scale(knee)).add(low), w, 0.1, tone, 0, 0, shown, seed);
            corner(Shape.SURGE, foot.add(b.scale(crest)).add(top), w, 1, tone, 0, 0, shown, seed);
            corner(Shape.SURGE, foot.add(a.scale(crest)).add(top), u, 1, tone, 0, 0, shown, seed);
        }
    }

    public void paint() {
        MeshData mesh = out.build();
        if (mesh == null) {
            return;
        }
        if (shader == null) {
            mesh.close();
            return;
        }
        Vec3 eye = fx.camera();
        shader.safeGetUniform("Eye").set((float) (eye.x % GRAIN), (float) eye.y, (float) (eye.z % GRAIN));
        shader.safeGetUniform("Time").set(Util.getMillis() % 1_000_000 / 1000f);
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, NOISE);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        BufferUploader.drawWithShader(mesh);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        static void onShaders(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "ink"), DefaultVertexFormat.POSITION_TEX_COLOR), loaded -> shader = loaded);
        }
    }
}
