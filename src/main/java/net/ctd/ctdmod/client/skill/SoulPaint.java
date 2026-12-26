package net.ctd.ctdmod.client.skill;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The pictures of the souls (see {@code tools/soul_banner_art.py}) and how they are laid: pale, whatever the light around. */
public final class SoulPaint extends RenderType {
    /** The squares of the picture. */
    public enum Shape {
        HALO(0), DISC(1);

        private final int column;

        Shape(int column) {
            this.column = column;
        }

        /** @param u from -1 to 1, as in {@link #v} */
        float u(float u) {
            return (column + 0.5f + u / 2) / 2;
        }

        float v(float v) {
            return (0.5f - v / 2) / 2;
        }
    }

    public static final int SOUL = 0x7CBFB3;
    public static final int BONE = 0xD4F6EB;
    public static final int HOLE = 0x0D1619;

    static final ResourceLocation PICTURE = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/entity/skill/soul.png");
    /** With nothing at its edges, that go on for ever. */
    private static final ResourceLocation FACE_PICTURE = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/entity/skill/soul_face.png");
    /** Where the picture is only white. */
    static final float WHITE = 0.75f;
    private static final int BUFFER = 1 << 14;
    public static final RenderType PALE = pale("ctdmod_soul", PICTURE);
    static final RenderType FACE = pale("ctdmod_soul_face", FACE_PICTURE);

    private static RenderType pale(String name, ResourceLocation picture) {
        return create(name, DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, BUFFER, false, false, CompositeState.builder()
                    .setShaderState(new ShaderStateShard(GameRenderer::getPositionTexColorShader))
                    .setTextureState(new TextureStateShard(picture, true, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));
    }

    private SoulPaint(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    private static void corner(PoseStack.Pose pose, VertexConsumer out, Shape shape, Vector3f at, float u, float v, int rgb, float alpha) {
        vertex(pose, out, at, shape.u(u), shape.v(v), rgb, alpha);
    }

    /** A point of a {@link #FACE}. @param x from -1 to 1 across the face, as y up it; beyond, there is nothing */
    static void face(PoseStack.Pose pose, VertexConsumer out, Vector3f at, float x, float y, int rgb, float alpha) {
        vertex(pose, out, at, 0.5f + x / 2, 0.5f - y / 2, rgb, alpha);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, Vector3f at, float u, float v, int rgb, float alpha) {
        out.addVertex(pose, at.x, at.y, at.z).setUv(u, v).setColor(Math.round(Mth.clamp(alpha, 0, 1) * 255) << 24 | rgb);
    }

    /** @param u from its middle to its side, as {@code v} */
    public static void lay(PoseStack.Pose pose, VertexConsumer out, Shape shape, Vector3f middle, Vector3f u, Vector3f v, int rgb, float alpha) {
        corner(pose, out, shape, new Vector3f(middle).sub(u).sub(v), -1, -1, rgb, alpha);
        corner(pose, out, shape, new Vector3f(middle).add(u).sub(v), 1, -1, rgb, alpha);
        corner(pose, out, shape, new Vector3f(middle).add(u).add(v), 1, 1, rgb, alpha);
        corner(pose, out, shape, new Vector3f(middle).sub(u).add(v), -1, 1, rgb, alpha);
    }
}
