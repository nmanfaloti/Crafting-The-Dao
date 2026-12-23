package net.ctd.ctdmod.client.vfx;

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
        DRAGON(true);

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
        private static final RenderType AURA = create("ctdmod_aura", DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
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
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));

        private Type() {
            super("", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
        }
    }

    /** Room between two numbers packed with the texture coordinates; the square itself goes from 1 to 3. */
    private static final int PACK = 4;

    private Aura() {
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
        int color = Math.min(255, Math.round(strength * 255)) << 24 | rgb & 0xFFFFFF;
        VertexConsumer out = buffers.getBuffer(Type.AURA);
        for (int corner = 0; corner < 4; corner++) {
            int u = corner == 1 || corner == 2 ? 1 : -1;
            int v = corner >= 2 ? 1 : -1;
            out.addVertex(centre.x + right.x * u + up.x * v, centre.y + right.y * u + up.y * v, centre.z + right.z * u + up.z * v)
                    .setUv(effect.ordinal() * PACK + 2 + u, seed * PACK + 2 + v)
                    .setColor(color);
        }
    }
}
