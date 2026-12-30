package net.ctd.ctdmod.client.vfx;

import java.util.List;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.serialization.Codec;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.StringRepresentable;

/**
 * Energy effects drawn by the {@code aura} shader on squares facing the viewer: they work in the world, in
 * the hand and in the inventory alike. The shader makes them from the noise of the Tribulation clouds.
 */
public final class Aura {
    /** The effects of the shader; the order is the number the shader knows them by. */
    public enum Effect implements StringRepresentable {
        /** Soft round light that breathes. */
        GLOW,
        /** Shafts of light turning slowly. */
        RAYS,
        /** Streams of energy whirling round. */
        SWIRL,
        /** Mist creeping up. */
        MIST,
        /** A tongue of spirit fire, its foot at the bottom of the square. */
        FLAME,
        /** Bright threads crackling round. */
        THREADS,
        /** Sparks floating up and dying. */
        SPARKS,
        /** A ball of fire (to put inside glass). */
        FIREBALL(true),
        /** The sheen of a glass ball. */
        GLASS(true),
        /** A ball holding a starry night and its galaxy, like the sphere of the seventh breakthrough. */
        COSMOS(true),
        /** A ball of molten gold that beats like a heart. */
        NECTAR(true),
        /** A ball where Qi whirls down into a pearl. */
        WHIRLPOOL(true),
        /** A ball of clear water with a white lotus breathing in it. */
        LOTUS(true),
        /** A ball of boiling poison with serpents swimming in it. */
        VENOM(true),
        /** A heart of Qi in an openwork ball of blue jade that turns round it. */
        FILIGREE(true),
        /** A captive storm; a dragon of light is coiled round it. The ball takes 0.60 of the square. */
        DRAGON(true),
        /** A stream of Qi: for {@link #ribbon}. */
        RIBBON,
        /** A shaft of light rising from the ground: for {@link #ribbon}, with two points. */
        BEAM,
        /** A shock wave, on the rim of the square. */
        WAVE,
        /** One layer of a whirling storm; the colour is the light inside it. */
        CLOUD,
        /** A small plump cloud of Qi, that carries things. */
        CUSHION,
        /** Lightning: for {@link #ribbon}. */
        BOLT,
        /** Heavy coals thrown up and falling back. */
        EMBERS,
        /** A fire in the shape of the head of a beast, which is seen dark in its heart; the beast changes. */
        BEAST,
        /** A butterfly of poison fire beating its wings. */
        BUTTERFLY,
        /** A living fire, in sheets of tongues; its foot is at the bottom of the square. */
        FIRE,
        /** Fire that parts round an empty heart. An even seed gives the whole fire, an odd one a few tongues to put over it. */
        BLAZE,
        /** The hide of a beast of fire, black with embers running under it: for {@link #skin}. */
        HIDE,
        /** Burning eyes: for {@link #skin}. */
        EYES,
        /** A lotus of fire with eight petals. */
        BLOSSOM,
        /** A fire as heavy as water, that rises and breaks like a wave. */
        SURGE,
        /** A fire that can hardly be seen, with a serpent coiled in it. */
        SERPENT,
        /** The fire of a petal: for {@link #sheet}, from its root up. */
        PETAL,
        /** A wall of burning water: for {@link #sheet}, from its foot up. */
        SURF,
        /** A white fire that smokes with cold over spikes of ice. */
        FROST,
        /** A fire of silver and violet, with a dragon of lightning coiled in it. */
        STORM,
        /** A fire through which the night sky is seen. */
        STARRY,
        /** A tender fire where sprouts grow and petals fall. */
        LIFE,
        /** A white lotus with a pink heart. */
        PURITY,
        /** A black fire that drinks the light. */
        VOID,
        /** Frost over the ground: for {@link #sheet}, across it round the centre, upwards from the centre out. */
        RIME,
        /** A hole in the sky, through which the stars are seen. */
        NIGHT,
        /** Hides what is behind, more along its middle: under a {@link #BEAM}, for it to be seen on snow. */
        SHADE;

        private final boolean inside;

        Effect() {
            this(false);
        }

        Effect(boolean inside) {
            this.inside = inside;
        }

        public static final Codec<Effect> CODEC = StringRepresentable.fromEnum(Effect::values);

        /** Whether it fills the item (and so keeps its size) instead of surrounding it. */
        public boolean isInside() {
            return inside;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final class Type extends RenderType {
        /** Light is added, and mist hides a little of what is behind: both in one pass (premultiplied). */
        private static final RenderType AURA = aura("ctdmod_aura", false);
        /** For models: their faces hide each other. */
        private static final RenderType SKIN = aura("ctdmod_aura_skin", true);

        private static RenderType aura(String name, boolean solid) {
            return create(name, DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                        .setShaderState(new ShaderStateShard(CTDShaders::aura))
                        .setTextureState(new TextureStateShard(Dessin.tex("bruit"), true, false))
                        .setTransparencyState(new TransparencyStateShard("ctdmod_aura", () -> {
                            RenderSystem.enableBlend();
                            RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
                        }, () -> {
                            RenderSystem.disableBlend();
                            RenderSystem.defaultBlendFunc();
                        }))
                        .setCullState(NO_CULL)
                        .setWriteMaskState(solid ? COLOR_DEPTH_WRITE : COLOR_WRITE)
                        .createCompositeState(false));
        }

        private Type() {
            super("", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
        }
    }

    /** The noise the shaders are made of. */
    public static final net.minecraft.resources.ResourceLocation NOISE = Dessin.tex("bruit");

    /** Room between two numbers packed with the texture coordinates; the square itself goes from 1 to 3. */
    private static final int PACK = 4;

    private Aura() {
    }

    /** To gather all of them in one buffer (see {@link LateBuffers}). */
    static RenderType type() {
        return Type.AURA;
    }

    /**
     * @param x        centre of the square, in the pose
     * @param size     half its side
     * @param toViewer how far it is moved towards the viewer (to pass in front of what it surrounds)
     * @param rgb      colour of the effect
     * @param strength 0 to 1
     * @param seed     0 to 255: makes two effects of the same kind different
     */
    public static void draw(Effect effect, PoseStack pose, MultiBufferSource buffers, float x, float y, float z,
            float size, float toViewer, int rgb, float strength, int seed) {
        Matrix4f place = pose.last().pose();
        Matrix4f view = RenderSystem.getModelViewMatrix();
        Matrix3f back = new Matrix3f(view).invert();
        Matrix4f projection = RenderSystem.getProjectionMatrix();
        Vector3f centre = place.transformPosition(new Vector3f(x, y, z));
        float scale = place.transformDirection(new Vector3f(1, 0, 0)).length();
        float half = size * scale;
        float forward = toViewer * scale + 1e-4f;

        // the square faces the eye, not the screen: held at the edge of the view, it must stay round its item
        Vector3f right = new Vector3f(1, 0, 0);
        Vector3f up = new Vector3f(0, projection.m11() < 0 ? -1 : 1, 0);          // screens count y downwards
        Vector3f toEye = new Vector3f(0, 0, 1);
        if (projection.m33() == 0) {                                              // perspective: the eye is at the origin
            view.transformPosition(centre, toEye).negate();
            float distance = toEye.length();
            if (distance < 1e-3f) {
                return;
            }
            toEye.div(distance);
            up.cross(toEye, right).normalize();
            toEye.cross(right, up);
            forward = Math.min(forward, distance * 0.8f);
            half *= (distance - forward) / distance;                              // nearer, but not looking bigger
        }
        back.transform(right).normalize(half);
        back.transform(up).normalize(half);
        centre.add(back.transform(toEye).normalize(forward));
        square(effect, buffers, centre, right, up, color(rgb, strength), seed);
    }

    /**
     * Draws an effect on a square that does not turn: a wave on the ground, a layer of clouds...
     *
     * @param u half of one side of the square, from its centre, in the pose
     * @param v half of the other side
     */
    public static void drawFixed(Effect effect, PoseStack pose, MultiBufferSource buffers, Vector3f centre, Vector3f u, Vector3f v,
            int rgb, float strength, int seed) {
        Matrix4f place = pose.last().pose();
        square(effect, buffers, place.transformPosition(centre, new Vector3f()), place.transformDirection(u, new Vector3f()),
                place.transformDirection(v, new Vector3f()), color(rgb, strength), seed);
    }

    private static void square(Effect effect, MultiBufferSource buffers, Vector3f centre, Vector3f right, Vector3f up, int color, int seed) {
        VertexConsumer out = buffers.getBuffer(Type.AURA);
        for (int corner = 0; corner < 4; corner++) {
            int u = corner == 1 || corner == 2 ? 1 : -1;
            int v = corner >= 2 ? 1 : -1;
            vertex(out, effect, centre.x + right.x * u + up.x * v, centre.y + right.y * u + up.y * v,
                    centre.z + right.z * u + up.z * v, u, v, color, seed);
        }
    }

    /** Where to render a model so that this effect covers it. Its faces turned upwards are the brightest. */
    public static VertexConsumer skin(Effect effect, MultiBufferSource buffers, int rgb, int seed) {
        return new Skin(buffers, effect, rgb, seed);
    }

    /** Turns the vertices of a model into those of the shader. */
    private record Skin(MultiBufferSource buffers, Effect effect, int rgb, int seed) implements VertexConsumer {
        private static final float DARKEST = 0.55f;

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            float shade = net.minecraft.util.Mth.lerp(ny * 0.5f + 0.5f, DARKEST, 1);
            int shaded = net.minecraft.util.FastColor.ARGB32.color(255, Math.round((rgb >> 16 & 0xFF) * shade),
                    Math.round((rgb >> 8 & 0xFF) * shade), Math.round((rgb & 0xFF) * shade));
            vertex(buffers.getBuffer(Type.SKIN), effect, x, y, z, u * 2 - 1, v * 2 - 1, shaded, seed);
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            throw new UnsupportedOperationException("Models only");
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }

    /** A value along a ribbon, from 0 at its first point to 1 at its last. */
    @FunctionalInterface
    public interface Along {
        float at(float progress);
    }

    /**
     * Draws a strip through the points, turned towards the viewer; for effects that run along it. In the world only.
     *
     * @param width    half its width
     * @param strength 0 to 1
     */
    public static void ribbon(Effect effect, PoseStack pose, MultiBufferSource buffers, List<Vector3f> points, Along width, int rgb,
            Along strength, int seed) {
        int last = points.size() - 1;
        if (last < 1) {
            return;
        }
        Matrix4f place = pose.last().pose();
        Vector3f[] p = points.stream().map(point -> place.transformPosition(point, new Vector3f())).toArray(Vector3f[]::new);
        VertexConsumer out = buffers.getBuffer(Type.AURA);
        Vector3f side = new Vector3f();
        Vector3f sideBefore = new Vector3f();
        int colorBefore = 0;
        for (int i = 0; i <= last; i++) {
            float along = (float) i / last;
            // the eye is at the origin: the strip lies across the view
            p[Math.min(i + 1, last)].sub(p[Math.max(i - 1, 0)], side).cross(p[i]);
            if (side.lengthSquared() < 1e-9f) {
                side.set(1e-3f, 0, 0);
            }
            side.normalize(Math.max(width.at(along), 1e-4f));
            int color = color(rgb, strength.at(along));
            if (i > 0) {
                float from = 2f * (i - 1) / last - 1;
                float to = 2 * along - 1;
                vertex(out, effect, p[i - 1].x - sideBefore.x, p[i - 1].y - sideBefore.y, p[i - 1].z - sideBefore.z, -1, from, colorBefore, seed);
                vertex(out, effect, p[i].x - side.x, p[i].y - side.y, p[i].z - side.z, -1, to, color, seed);
                vertex(out, effect, p[i].x + side.x, p[i].y + side.y, p[i].z + side.z, 1, to, color, seed);
                vertex(out, effect, p[i - 1].x + sideBefore.x, p[i - 1].y + sideBefore.y, p[i - 1].z + sideBefore.z, 1, from, colorBefore, seed);
            }
            sideBefore.set(side);
            colorBefore = color;
        }
    }

    /** A curved surface: gives the place of a point of it, and the strength of the effect there. */
    @FunctionalInterface
    public interface Surface {
        /**
         * @param u   across, -1 to 1
         * @param v   upwards, -1 to 1
         * @param out receives the place, in the pose
         * @return the strength, 0 to 1
         */
        float at(float u, float v, Vector3f out);
    }

    /** Draws an effect on a curved surface, cut into this many squares each way. */
    public static void sheet(Effect effect, PoseStack pose, MultiBufferSource buffers, int across, int up, Surface surface, int rgb, int seed) {
        sheet(effect, pose, buffers, across, up, surface, -1, 2, rgb, seed);
    }

    /** A piece of a wider sheet, that takes this share of the effect: from {@code start}, over {@code width}, out of -1 to 1. */
    public static void sheet(Effect effect, PoseStack pose, MultiBufferSource buffers, int across, int up, Surface surface, float start, float width,
            int rgb, int seed) {
        Matrix4f place = pose.last().pose();
        VertexConsumer out = buffers.getBuffer(Type.AURA);
        Vector3f[][] points = new Vector3f[up + 1][across + 1];
        int[][] colors = new int[up + 1][across + 1];
        for (int j = 0; j <= up; j++) {
            for (int i = 0; i <= across; i++) {
                Vector3f point = new Vector3f();
                colors[j][i] = color(rgb, surface.at(2f * i / across - 1, 2f * j / up - 1, point));
                points[j][i] = place.transformPosition(point);
            }
        }
        for (int j = 0; j < up; j++) {
            for (int i = 0; i < across; i++) {
                for (int corner = 0; corner < 4; corner++) {
                    int a = corner == 1 || corner == 2 ? i + 1 : i;
                    int b = corner >= 2 ? j + 1 : j;
                    Vector3f p = points[b][a];
                    vertex(out, effect, p.x, p.y, p.z, start + width * a / across, 2f * b / up - 1, colors[b][a], seed);
                }
            }
        }
    }

    private static int color(int rgb, float strength) {
        return Math.clamp(Math.round(strength * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    private static void vertex(VertexConsumer out, Effect effect, float x, float y, float z, float u, float v, int color, int seed) {
        out.addVertex(x, y, z).setUv(effect.ordinal() * PACK + 2 + u, (seed & 0xFF) * PACK + 2 + v).setColor(color);
    }

    /** Draws what is waiting; needed after drawing outside of the usual renderers. */
    public static void flush(MultiBufferSource.BufferSource buffers) {
        buffers.endBatch(Type.SKIN);
        buffers.endBatch(Type.AURA);
    }
}
