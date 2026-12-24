package net.ctd.ctdmod.client.flame;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.client.vfx.Spirit.Matter;
import net.ctd.ctdmod.client.vfx.Spirit.Shape;
import net.ctd.ctdmod.client.vfx.Spirit;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/** The lotus of the Purifying Demonic Flame, petal by petal: over the enemies, or open round a cauldron. */
public final class HeavenlyLotus {
    /**
     * A row of petals.
     *
     * @param lean how far they rise from flat when the flower is open, in radians
     */
    private record Row(int petals, float size, float lean, float lift) {
    }

    private static final Row[] ROWS = {new Row(10, 1, 0.02f, 0), new Row(9, 0.92f, 0.36f, 0.02f), new Row(8, 0.76f, 0.78f, 0.05f), new Row(6, 0.55f, 1.12f, 0.08f)};
    /** The same when it is shut. */
    private static final float SHUT = 1.42f;
    private static final float HEART = 0.44f;

    private HeavenlyLotus() {
    }

    /**
     * @param pose   at the root of its petals
     * @param radius of the open flower
     * @param open   0 (a bud) to 1
     * @param shown  0 (burnt away) to 1
     */
    public static void render(PoseStack pose, MultiBufferSource buffers, float radius, float open, float shown, int rgb) {
        for (int i = 0; i < ROWS.length; i++) {
            row(ROWS[i], pose, buffers, radius, 0, open, shown, i * 0.3f, rgb, false);
        }
        pose.pushPose();
        pose.translate(0, radius * 0.02, 0);
        float heart = radius * HEART * (0.6f + 0.4f * open);
        pose.scale(heart, heart, heart);
        Spirit.render(Shape.HEART, Matter.POD, pose, buffers, rgb, shown);
        pose.popPose();
    }

    /** The two outer rows only, their roots on a circle: an open flower with something in its middle. */
    public static void crown(PoseStack pose, MultiBufferSource buffers, float inside, float length, float open, float shown, int rgb, boolean far) {
        row(ROWS[1], pose, buffers, length, inside, open, shown, 0.3f, rgb, far);
        row(ROWS[0], pose, buffers, length, inside, open * 0.92f, shown, 0, rgb, far);
    }

    private static void row(Row row, PoseStack pose, MultiBufferSource buffers, float radius, float inside, float open, float shown, float turned, int rgb, boolean far) {
        for (int i = 0; i < row.petals; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation(Mth.TWO_PI * i / row.petals + turned));
            pose.translate(inside + radius * 0.05, radius * row.lift, 0);
            pose.mulPose(Axis.ZP.rotation(Mth.lerp(open, SHUT, row.lean)));
            float size = radius * row.size;
            pose.scale(size, size, size * (inside > 0 ? 1.5f : 1.15f));
            Spirit.render(Shape.PETAL, far, Matter.PETAL, pose, buffers, rgb, shown);
            pose.popPose();
        }
    }
}
