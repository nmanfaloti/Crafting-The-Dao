package net.ctd.ctdmod.client.vfx;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.client.mesh.Mesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;

/**
 * Shows the void through the facets of a mesh, with the {@code void_crystal} shader. To draw over the mesh itself, which
 * is what remains when a shader pack ignores ours. The right half of its texture is for its edges, that shine.
 */
public final class VoidCrystal {
    /** Places and directions, from -1 to 1, are given to the shader as whole numbers. */
    private static final int PRECISION = Short.MAX_VALUE;
    private static final float EDGES_FROM = 0.5f;

    private static final class Type extends RenderType {
        private static final RenderType VOID = create("ctdmod_void_crystal", DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                        .setShaderState(new ShaderStateShard(CTDShaders::voidCrystal))
                        .setTextureState(new TextureStateShard(Aura.NOISE, true, false))
                        .setCullState(NO_CULL)
                        .createCompositeState(false));

        private Type() {
            super("", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
        }
    }

    private VoidCrystal() {
    }

    /**
     * @param rgb      colour of the light in the void
     * @param strength of this light, 0 to 1
     */
    public static void draw(Mesh mesh, PoseStack pose, MultiBufferSource buffers, int rgb, float strength) {
        Matrix4f place = pose.last().pose();
        Matrix4f back = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(place).invert();
        boolean perspective = RenderSystem.getProjectionMatrix().m33() == 0;
        Vector3f eye = perspective ? back.transformPosition(new Vector3f())
                : back.transformDirection(new Vector3f(0, 0, 1)).normalize();
        int facet = FastColor.ARGB32.color(0, scale(rgb >> 16, strength), scale(rgb >> 8, strength), scale(rgb, strength));
        int edge = facet | 0xFF000000;
        VertexConsumer out = buffers.getBuffer(Type.VOID);
        Vector3f point = new Vector3f();
        Vector3f toEye = new Vector3f();
        mesh.visit((x, y, z, u, v, nx, ny, nz) -> {
            if (perspective) {
                eye.sub(x, y, z, toEye).normalize();
            } else {
                toEye.set(eye);
            }
            place.transformPosition(x, y, z, point);
            // All at once: the game has a much faster way for it
            out.addVertex(point.x, point.y, point.z, u > EDGES_FROM ? edge : facet, x, y,
                    pair(whole(toEye.x), whole(toEye.y)), pair(whole(toEye.z), whole(z)), nx, ny, nz);
        });
    }

    private static int scale(int channel, float strength) {
        return Math.round((channel & 0xFF) * strength);
    }

    private static int pair(int first, int second) {
        return first & 0xFFFF | second << 16;
    }

    private static int whole(float value) {
        return Math.round(value * PRECISION);
    }
}
