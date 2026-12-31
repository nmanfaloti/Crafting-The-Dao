package net.ctd.ctdmod.client.vfx;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import net.minecraft.util.Mth;

/**
 * Solid things of the Tang, that change shape at each moment: needles, legs of steel, stakes, paper lanterns, petals. They are few and plain,
 * so they are all sent anew, in one draw call.
 */
public final class IronBrush {
    /** The order is the number the shader knows them by. */
    public enum Matter { IRON, NEEDLE, WOOD, PAPER, PETAL, JADE, VENOM }

    static final VertexFormat FORMAT = VertexFormat.builder()
            .add("Position", VertexFormatElement.POSITION)
            .add("Color", VertexFormatElement.COLOR)
            .add("UV0", VertexFormatElement.UV0)
            .add("Normal", VertexFormatElement.NORMAL)
            .padding(1)
            .build();
    /** Room between the numbers of two matters, packed with what goes once around. */
    private static final int PACK = 2;
    /** Up to so many sides, each face is flat. */
    private static final int FACETED = 6;
    private static final int ROOM = 1 << 17;
    /** Not that of the game: the light is being written in it meanwhile. */
    private static final ByteBufferBuilder BYTES = new ByteBufferBuilder(ROOM);

    @Nullable
    private BufferBuilder out;

    private void corner(Matter matter, Vector3f at, float around, float along, Vector3f normal, int rgb, float shown) {
        if (out == null) {
            out = new BufferBuilder(BYTES, VertexFormat.Mode.QUADS, FORMAT);
        }
        out.addVertex(at.x, at.y, at.z).setColor(Math.round(Mth.clamp(shown, 0, 1) * 255) << 24 | rgb & 0xFFFFFF)
                .setUv(matter.ordinal() * PACK + around, along).setNormal(normal.x, normal.y, normal.z);
    }

    /** A bar from one place to another, from the camera, as thick as told at both ends. @param sides of it */
    public void bar(Matter matter, Vector3f from, Vector3f to, float half, float end, int sides, int rgb, float shown) {
        Vector3f way = new Vector3f(to).sub(from);
        float length = way.length();
        if (shown < 0.01f || length < 1e-4f) {
            return;
        }
        way.div(length);
        Vector3f u = new Vector3f(Math.abs(way.y) > 0.9f ? 1 : 0, Math.abs(way.y) > 0.9f ? 0 : 1, 0).cross(way).normalize();
        Vector3f v = new Vector3f(way).cross(u);
        for (int i = 0; i < sides; i++) {
            Vector3f a = around(u, v, (float) i / sides);
            Vector3f b = around(u, v, (i + 1f) / sides);
            Vector3f face = around(u, v, (i + 0.5f) / sides);
            Vector3f na = sides <= FACETED ? face : a;
            Vector3f nb = sides <= FACETED ? face : b;
            corner(matter, new Vector3f(from).fma(half, a), (float) i / sides, 0, na, rgb, shown);
            corner(matter, new Vector3f(from).fma(half, b), (i + 1f) / sides, 0, nb, rgb, shown);
            corner(matter, new Vector3f(to).fma(end, b), (i + 1f) / sides, length, nb, rgb, shown);
            corner(matter, new Vector3f(to).fma(end, a), (float) i / sides, length, na, rgb, shown);
        }
    }

    private static Vector3f around(Vector3f u, Vector3f v, float turn) {
        return new Vector3f(u).mul(Mth.cos(turn * Mth.TWO_PI)).fma(Mth.sin(turn * Mth.TWO_PI), v);
    }

    /** A sheet between two edges, from its root to its tip. */
    public void sheet(Matter matter, Vector3f[] left, Vector3f[] right, int rgb, float shown) {
        int last = left.length - 1;
        for (int i = 0; i < last && shown >= 0.01f; i++) {
            Vector3f normal = new Vector3f(right[i]).sub(left[i]).cross(new Vector3f(left[i + 1]).sub(left[i]));
            if (normal.lengthSquared() < 1e-9f) {
                normal.set(0, 1, 0);
            }
            normal.normalize();
            corner(matter, left[i], 0, (float) i / last, normal, rgb, shown);
            corner(matter, right[i], 1, (float) i / last, normal, rgb, shown);
            corner(matter, right[i + 1], 1, (i + 1f) / last, normal, rgb, shown);
            corner(matter, left[i + 1], 0, (i + 1f) / last, normal, rgb, shown);
        }
    }

    /** Draws all of it at once. */
    public void paint() {
        MeshData mesh = out == null ? null : out.build();
        out = null;
        if (mesh == null) {
            return;
        }
        if (CTDShaders.tangIron() == null) {
            mesh.close();
            return;
        }
        RenderSystem.setShader(CTDShaders::tangIron);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        BufferUploader.drawWithShader(mesh);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }
}
