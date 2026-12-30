package net.ctd.ctdmod.client.skill;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** Thin smooth things, almost transparent: surfaces and lines with a colour and an opacity at each point. */
final class Veil {
    private static final int BUFFER = 1 << 18;

    private static final class Type extends RenderStateShard {
        private static final RenderType VEIL = RenderType.create("ctdmod_veil", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, BUFFER, false, false,
                RenderType.CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE).createCompositeState(false));

        private Type() {
            super("", () -> {}, () -> {});
        }
    }

    private final PoseStack.Pose pose;
    private final VertexConsumer out;

    Veil(PoseStack pose, MultiBufferSource buffers) {
        this.pose = pose.last();
        out = buffers.getBuffer(Type.VEIL);
    }

    /** A colour and an opacity in one number. */
    static int paint(int rgb, float alpha) {
        return Math.round(Mth.clamp(alpha, 0, 1) * 255) << 24 | rgb & 0xFFFFFF;
    }

    static int mix(int from, int to, float amount) {
        float k = Mth.clamp(amount, 0, 1);
        int mixed = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            mixed |= Math.round(Mth.lerp(k, from >> shift & 255, to >> shift & 255)) << shift;
        }
        return mixed;
    }

    static float smooth(float from, float to, float at) {
        float k = Mth.clamp((at - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    void point(float x, float y, float z, int paint) {
        out.addVertex(pose, x, y, z).setColor(paint);
    }

    void quad(Vector3f a, int first, Vector3f b, int second, Vector3f c, int third, Vector3f d, int fourth) {
        if ((first | second | third | fourth) >>> 24 != 0) {
            point(a.x, a.y, a.z, first);
            point(b.x, b.y, b.z, second);
            point(c.x, c.y, c.z, third);
            point(d.x, d.y, d.z, fourth);
        }
    }

    /**
     * A line that turns to the eyes, which are at the origin.
     *
     * @param paints one for each point
     */
    void line(Vector3f[] points, float halfWidth, int[] paints) {
        Vector3f left = null;
        Vector3f right = null;
        for (int i = 0; i < points.length; i++) {
            Vector3f side = new Vector3f(points[Math.min(i + 1, points.length - 1)]).sub(points[Math.max(i - 1, 0)]).cross(points[i]);
            if (side.lengthSquared() > 1e-12f) {
                side.normalize(halfWidth);
            }
            Vector3f nextLeft = new Vector3f(points[i]).sub(side);
            Vector3f nextRight = new Vector3f(points[i]).add(side);
            if (i > 0) {
                quad(left, paints[i - 1], right, paints[i - 1], nextRight, paints[i], nextLeft, paints[i]);
            }
            left = nextLeft;
            right = nextRight;
        }
    }

    /** A line that lies on a surface. @param normals of the surface, of length 1 */
    void lying(Vector3f[] points, Vector3f[] normals, float halfWidth, int[] paints) {
        Vector3f left = null;
        Vector3f right = null;
        for (int i = 0; i < points.length; i++) {
            Vector3f side = new Vector3f(points[Math.min(i + 1, points.length - 1)]).sub(points[Math.max(i - 1, 0)]).cross(normals[i]);
            if (side.lengthSquared() > 1e-12f) {
                side.normalize(halfWidth);
            }
            Vector3f nextLeft = new Vector3f(points[i]).sub(side);
            Vector3f nextRight = new Vector3f(points[i]).add(side);
            if (i > 0) {
                quad(left, paints[i - 1], right, paints[i - 1], nextRight, paints[i], nextLeft, paints[i]);
            }
            left = nextLeft;
            right = nextRight;
        }
    }
}
