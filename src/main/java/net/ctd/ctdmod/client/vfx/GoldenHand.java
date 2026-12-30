package net.ctd.ctdmod.client.vfx;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.minecraft.client.renderer.MultiBufferSource;

/** The open hand of a gilded statue, the hand of Shaolin. */
public final class GoldenHand {
    /** A hand this high is seen in detail up to this many times its height. */
    private static final float DETAILED = 9;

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
     * @param shown   0 (burnt away) to 1
     */
    public static void paint(FxBrush fx, Vector3f at, Vector3f way, Vector3f fingers, float half, boolean right, int rgb, float shown) {
        paint(fx, Spirit.Shape.HAND, at, way, fingers, half, right, rgb, shown);
    }

    /** The same with its fingers apart. */
    public static void spread(FxBrush fx, Vector3f at, Vector3f way, Vector3f fingers, float half, boolean right, int rgb, float shown) {
        paint(fx, Spirit.Shape.HAND_OPEN, at, way, fingers, half, right, rgb, shown);
    }

    private static void paint(FxBrush fx, Spirit.Shape hand, Vector3f at, Vector3f way, Vector3f fingers, float half, boolean right, int rgb, float shown) {
        Vector3f side = new Vector3f(way).cross(fingers).mul(right ? 1 : -1);
        PoseStack stack = fx.pose();
        stack.pushPose();
        stack.mulPose(new Matrix4f(way.x, way.y, way.z, 0, fingers.x, fingers.y, fingers.z, 0, side.x, side.y, side.z, 0, at.x, at.y, at.z, 1).scale(half));
        Spirit.render(hand, at.length() > DETAILED * half, Spirit.Matter.GOLD, stack, fx.buffers(), rgb, shown);
        stack.popPose();
        if (fx.buffers() instanceof MultiBufferSource.BufferSource now) {
            now.endBatch();
        }
    }
}
