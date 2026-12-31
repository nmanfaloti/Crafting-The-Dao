package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.client.creature.PartPainter;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The eye of the sky, made by {@code tools/models3d/celestial_eye.py}: an opening with a thread of light around it, plain rings that go in one
 * under the other, and a slit on their light. It has no lids: closed, there is nothing in the sky. Its edge is cut in slices, laid each time
 * along the curve of its opening.
 */
public final class EyePainter extends PartPainter {
    /** Of gold for the Heavenly Dao, of violet for the tribulation. */
    public static final String GOLD = "eye";
    public static final String VIOLET = "eye_violet";
    public static final List<String> PARTS = List.of("edge", "step0", "step1", "step2", "ring0", "ring1", "ring2", "slit");

    /** Half its width, in blocks, at its size of 1. */
    static final float HALF = 115 * PIXEL;
    /** How far in its pupil is, in blocks, at its size of 1. */
    static final float DEEP = 37 * PIXEL;
    private static final float WIDE = 104;
    private static final float UPPER = 46;
    private static final float LOWER = 34;
    /** How deep each terrace is: the first two are close, for no sky to be seen between them. */
    private static final float[] TERRACES = {-1, -7, -39};
    /** How far its edge goes past its opening, at each corner. */
    private static final float CORNER = 8;
    private static final float SLICE = 8;
    private static final int SLICES = 28;
    /** How many sides its opening has, above and below. */
    private static final int SIDES = 24;

    /**
     * @param open   from 0, closed, to 1
     * @param x      where it looks, across, from -1 to 1
     * @param y      the same, upwards
     * @param stares from 0 to 1: its well is dug, its pupil narrows
     * @param shown  from 0 to 1
     */
    record Look(float open, float x, float y, float stares, float shown) {
    }

    private final Look look;
    /** How much of its width is open: it starts as a point of light that stretches, and ends the same. */
    private final float across;
    /** What its well is seen through, while it is drawn. */
    private List<Vector3f> opening;
    private final float time;
    private final MultiBufferSource.BufferSource buffers;

    /** @param pose at its middle, turned as it looks, at its size */
    EyePainter(String folder, PoseStack pose, MultiBufferSource.BufferSource buffers, float time, Look look) {
        super(folder, pose, buffers, 230, OverlayTexture.NO_OVERLAY);
        this.buffers = buffers;
        this.time = time;
        this.look = look;
        this.across = Courbe.lisse(look.open / 0.16f);
    }

    @Override
    protected float ownLight() {
        return 0.4f;
    }

    @Override
    protected RenderType look() {
        return RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS);
    }

    @Override
    protected VertexConsumer through(VertexConsumer out) {
        VertexConsumer veiled = new Veiled(out, y -> look.shown);
        return opening == null ? veiled : new Opening(veiled, opening);
    }

    void draw() {
        if (look.shown <= 0 || across <= 0) {
            return;
        }
        pose.scale(PIXEL, PIXEL, PIXEL);
        well();
        for (int up = -1; up <= 1; up += 2) {
            rim(up);
        }
    }

    private void well() {
        List<Vector3f> around = new ArrayList<>();
        for (int i = 0; i < 2 * SIDES; i++) {
            // over it, then back under it
            float x = WIDE * across * (i < SIDES ? 2f * i / SIDES - 1 : 3 - 2f * i / SIDES);
            around.add(pose.last().pose().transformPosition(x, edge(x, i < SIDES ? 1 : -1), 0, new Vector3f()));
        }
        opening = Opening.planes(around, pose.last().pose().transformPosition(0, 0, 0, new Vector3f()));
        pose.pushPose();
        // it stays as it is while its opening closes in front of it; it is dug when it stares
        pose.scale(1, 1, 1 + 0.35f * look.stares);
        float x = 30 * look.x;
        float y = 5 + 3 * look.y;
        // from the bottom up: left to itself, the game sorts them by their middles, and the bottom may hide the pupil when it looks aside
        for (int k = 2; k >= 0; k--) {
            // the terraces go along with the iris, for it to stay in their middle
            layer("step" + k, 0.15f * k * x, 0.15f * k * (y - 5), TERRACES[k]);
            if (k == 2) {
                layer("ring2", 0.84f * x, y, -36);
                pose.pushPose();
                pose.translate(0.84f * x, y, -35.4f);
                pose.scale(1 - 0.45f * look.stares + 0.05f * Courbe.sin(1.6f * time), 1, 1);
                layer("slit", 0, 0, 0);
                pose.popPose();
                layer("ring1", 0.92f * x, y, -21);
                layer("ring0", x, y, -9);
            }
        }
        pose.popPose();
        opening = null;
    }

    private void layer(String part, float x, float y, float z) {
        part(part, x, y, z);
        buffers.endBatch();
    }

    /** The edge of its opening, above or below. */
    private float edge(float x, int up) {
        float out = x / (WIDE * across);
        return up * (up > 0 ? UPPER : LOWER) * look.open * (float) Math.pow(Math.max(0, 1 - out * out), 0.8);
    }

    private void rim(int up) {
        float end = (WIDE + CORNER) * across;
        float wide = 2 * end / SLICES;
        float thick = across * (0.4f + 0.6f * Math.min(1, 3 * look.open));
        for (int i = 0; i < SLICES; i++) {
            float x = i * wide - end;
            float from = edge(x, up);
            float middle = (x + wide / 2) / end;
            pose.pushPose();
            pose.translate(x, from, 0);
            // each slice leans to meet the next one
            pose.mulPose(new Matrix4f().m01((edge(x + wide, up) - from) / wide));
            pose.scale(wide / SLICE, up * thick * (float) Math.pow(1 - middle * middle, 0.6), 1);
            part("edge", 0, 0, 0);
            pose.popPose();
        }
    }
}
