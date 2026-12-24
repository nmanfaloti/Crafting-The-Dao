package net.ctd.ctdmod.client.vfx;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/** A black hole: a ball without light, a disc of fire round it, and the image of the world bent about it. */
public final class BlackHoleLens {
    /** Radius of the ball compared to that of the bent image; as in the shader. */
    private static final float CORE = 0.20f;
    private static final float FORWARD = 0.9f;

    private static final class Type extends RenderType {
        private static final RenderType HOLE = create("ctdmod_hole", DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL,
                VertexFormat.Mode.QUADS, 256, false, false, CompositeState.builder()
                        .setShaderState(new ShaderStateShard(CTDShaders::hole))
                        .setTextureState(new EmptyTextureStateShard(() -> RenderSystem.setShaderTexture(0, SceneCopy.take()), () -> { }))
                        .setTransparencyState(NO_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));

        private Type() {
            super("", DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
        }
    }

    private BlackHoleLens() {
    }

    /** To gather all of them in one buffer (see {@link LateBuffers}). */
    static RenderType type() {
        return Type.HOLE;
    }

    /**
     * @param pose  at its centre; in the world only
     * @param core  radius of the ball, in blocks
     * @param shown how much it bends and shines, 0 to 1
     */
    public static void render(PoseStack pose, MultiBufferSource buffers, float core, int rgb, float shown) {
        Matrix4f place = pose.last().pose();
        Vector3f centre = place.transformPosition(new Vector3f());
        float distance = centre.length();
        if (core <= 0.01f || shown <= 0.01f || distance < core) {
            return;                                                          // the eye is at the origin: inside, there is nothing to see
        }
        Vector3f toEye = centre.negate(new Vector3f()).div(distance);
        Vector3f right = new Vector3f(0, 1, 0).cross(toEye);
        right = right.lengthSquared() < 1e-6f ? right.set(1, 0, 0) : right.normalize();
        Vector3f up = toEye.cross(right, new Vector3f());
        float half = core / CORE;
        // nearer to the eye, but not looking bigger: the ground under it would cut its image
        float forward = Math.min(half * FORWARD, Math.max(0, distance - core) * 0.6f);
        centre.add(toEye.x * forward, toEye.y * forward, toEye.z * forward);
        half *= (distance - forward) / distance;
        int color = Math.clamp(Math.round(shown * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
        float tilt = Math.min(1, Math.abs(toEye.y));                          // the disc lies flat: how much of it is seen
        VertexConsumer out = buffers.getBuffer(Type.HOLE);
        for (int corner = 0; corner < 4; corner++) {
            int u = corner == 1 || corner == 2 ? 1 : -1;
            int v = corner >= 2 ? 1 : -1;
            out.addVertex(centre.x + (right.x * u + up.x * v) * half, centre.y + (right.y * u + up.y * v) * half, centre.z + (right.z * u + up.z * v) * half)
                    .setUv(u, v).setColor(color).setNormal(tilt, 0, 0);
        }
    }
}
