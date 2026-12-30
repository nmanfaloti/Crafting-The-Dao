package net.ctd.ctdmod.client.vfx;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.mesh.MeshBuffer;
import net.ctd.ctdmod.client.mesh.Meshes;
import net.minecraft.client.renderer.RenderType;

/**
 * The open hand of a gilded statue, the hand of Shaolin. The graphics card keeps its model: many of them cost next to nothing.
 * Only its outside is ever drawn, so whoever is caught in one sees through it.
 */
public final class GoldenHand {
    /** A hand this high is seen in detail up to this many times its height. */
    private static final float DETAILED = 9;
    private static final float WHOLE = 0.995f;

    private static final class Type extends RenderType {
        private static final RenderType HAND = create("ctdmod_golden_hand", MeshBuffer.FORMAT, VertexFormat.Mode.QUADS, 0, false, false,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(CTDShaders::goldenHand))
                        .setTransparencyState(new TransparencyStateShard("ctdmod_golden_hand", () -> {
                            RenderSystem.enableBlend();
                            RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
                        }, () -> {
                            RenderSystem.disableBlend();
                            RenderSystem.defaultBlendFunc();
                        }))
                        .setCullState(CULL)
                        .setWriteMaskState(COLOR_DEPTH_WRITE)
                        .createCompositeState(false));

        private Type() {
            super("", MeshBuffer.FORMAT, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
        }
    }

    private GoldenHand() {
    }

    /**
     * Painted at once, under the light that is still being drawn.
     *
     * @param at      its middle, from the camera
     * @param way     where its palm looks, of length 1
     * @param fingers where its fingers point, of length 1 and square to the way
     * @param half    half of its height, in blocks
     * @param right   whether it is a right hand
     * @param shown   0 (gone) to 1
     */
    public static void paint(FxBrush fx, Vector3f at, Vector3f way, Vector3f fingers, float half, boolean right, int rgb, float shown) {
        paint(fx, Spirit.Shape.HAND, at, way, fingers, half, right, rgb, shown);
    }

    /** The same with its fingers apart. */
    public static void spread(FxBrush fx, Vector3f at, Vector3f way, Vector3f fingers, float half, boolean right, int rgb, float shown) {
        paint(fx, Spirit.Shape.HAND_OPEN, at, way, fingers, half, right, rgb, shown);
    }

    private static void paint(FxBrush fx, Spirit.Shape hand, Vector3f at, Vector3f way, Vector3f fingers, float half, boolean right, int rgb, float shown) {
        if (shown <= 0.01f) {
            return;
        }
        Vector3f side = new Vector3f(way).cross(fingers).mul(right ? 1 : -1);
        PoseStack stack = fx.pose();
        stack.pushPose();
        stack.mulPose(new Matrix4f(way.x, way.y, way.z, 0, fingers.x, fingers.y, fingers.z, 0, side.x, side.y, side.z, 0, at.x, at.y, at.z, 1).scale(half));
        Meshes.kept(hand.id, at.length() > DETAILED * half).ifPresent(model -> draw(model, stack.last().pose(), right, rgb, Math.min(1, shown)));
        stack.popPose();
    }

    private static void draw(MeshBuffer model, Matrix4f place, boolean right, int rgb, float shown) {
        // a left hand is a right one in a mirror: its outside is turned the other way
        GL11.glCullFace(right ? GL11.GL_BACK : GL11.GL_FRONT);
        if (shown < WHOLE) {
            // its nearest side first, without any colour: then one never sees a finger through another
            RenderSystem.colorMask(false, false, false, false);
            send(model, place, rgb, shown);
            RenderSystem.colorMask(true, true, true, true);
        }
        send(model, place, rgb, shown);
        GL11.glCullFace(GL11.GL_BACK);
    }

    private static void send(MeshBuffer model, Matrix4f place, int rgb, float shown) {
        model.draw(Type.HAND, place, shader ->
                shader.safeGetUniform("Tint").set((rgb >> 16 & 0xFF) / 255f, (rgb >> 8 & 0xFF) / 255f, (rgb & 0xFF) / 255f, shown));
    }
}
