package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import net.ctd.ctdmod.client.creature.PartPainter;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The judge of the tribulation, made by {@code tools/models3d/thunder_judge.py}: down to his waist, under an arc of drums of thunder that he
 * wakes one after the other, with the hammer that brings the lightning down.
 */
public final class JudgePainter extends PartPainter {
    public static final String FOLDER = "judge";
    public static final List<String> PARTS = List.of("head", "cap", "wing", "torso", "drum", "drum_awake", "rail", "hammer", "fist", "upper", "fore", "beard0", "beard1",
            "beard2", "roof0", "roof1", "roof2");

    static final int DRUMS = 7;
    /** The most light there is before a part is said to shine. */
    private static final int BRIGHT = 239;

    /**
     * @param raised  his hammer, from 0 at his side to 1 above his head
     * @param strikes from 0 to 1: he brings it down in front of him
     * @param nods    how far down he looks, in degrees
     * @param drums   how many drums he has struck
     */
    record Stance(float raised, float strikes, float nods, float drums) {
    }

    private final Stance now;
    private final float time;
    private final Veiled.Veil body;
    private final Veiled.Veil shining;
    private float much = 1;
    /** The middle of the head of his hammer, relative to the camera, once he is drawn. */
    final Vector3f hammer = new Vector3f();

    /**
     * @param pose    at his waist, turned as he is, at his size
     * @param lit     how lit he is, from 0 to 1
     * @param body    how much of him is seen, for the height of a point relative to the camera
     * @param shining the same for what shines on him
     */
    JudgePainter(PoseStack pose, MultiBufferSource buffers, float time, Stance now, float lit, Veiled.Veil body, Veiled.Veil shining) {
        super(FOLDER, pose, buffers, (int) (BRIGHT * lit), OverlayTexture.NO_OVERLAY);
        this.time = time;
        this.now = now;
        this.body = body;
        this.shining = shining;
    }

    @Override
    protected float ownLight() {
        return 0.3f;
    }

    @Override
    protected RenderType look() {
        return RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS);
    }

    @Override
    protected VertexConsumer through(VertexConsumer out) {
        float part = much;
        return new Veiled(out, y -> part * body.at(y), y -> part * shining.at(y));
    }

    void draw() {
        pose.scale(PIXEL, PIXEL, PIXEL);
        drums();
        float breath = Courbe.sin(1.5f * time);
        turnX(10 * now.strikes - 5 * now.raised * (1 - now.strikes));
        part("torso", 0, 0, 0);
        head();
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * 62, 68 + 0.6f * breath, 0);
            turnZ(-side * 14 + (side < 0 ? -8 * now.raised * (1 - now.strikes) : 0));
            for (int k = 0; k < 3; k++) {
                part("roof" + k, side * (6 - 3 * k), 2 + 11 * k, 0);
            }
            pose.popPose();
        }
        // the hand that keeps the book of sins closed
        arm(1, 0);
        arm(-1, now.raised);
    }

    private void turnZ(float degrees) {
        pose.mulPose(Axis.ZP.rotationDegrees(degrees));
    }

    private void drums() {
        // high enough to be seen from below
        pose.pushPose();
        pose.translate(0, 118, -30);
        pose.scale(1.3f, 1.3f, 1);
        part("rail", 0, 0, -10);
        for (int k = 0; k < DRUMS; k++) {
            // from his hammer to his other hand
            float angle = Mth.PI * (1 - (k + 0.5f) / DRUMS);
            float since = now.drums - k - 1;
            float beat = since < 0 ? 0 : (float) Math.exp(-1.1f * since);
            pose.pushPose();
            pose.translate(115 * Mth.cos(angle), 115 * Mth.sin(angle), 0);
            pose.scale(1 + 0.3f * beat, 1 + 0.3f * beat, 1);
            turnZ(-(since < 0 ? 0 : 60 * time) - 50 * k);
            part("drum", 0, 0, 0);
            if (since >= 0) {
                much = Math.min(1, 0.7f + beat);
                part("drum_awake", 0, 0, 0.6f);
                much = 1;
            }
            pose.popPose();
        }
        pose.popPose();
    }

    private void head() {
        pose.pushPose();
        pose.translate(0, 78, 10);
        turnX(now.nods);
        pose.scale(1.4f, 1.4f, 1.4f);
        part("head", 0, 0, 0);
        part("cap", 0, 40, 0);
        for (int k = 0; k < 3; k++) {
            pose.pushPose();
            pose.translate(0, 11, 13 + 3 * k);
            turnX(-0.6f * now.nods + 3 - 3 * k + 2 * Courbe.sin(2.2f * time - k));
            turnZ(2.5f * Courbe.sin(1.7f * time - 0.8f * k));
            part("beard" + k, 0, 0, 0);
            pose.popPose();
        }
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * 20, 50, -10);
            turnY(side > 0 ? 0 : 180);
            // they shake when he strikes
            turnZ(10 + 2 * Courbe.sin(3 * time) + 9 * now.strikes * Courbe.sin(30 * time));
            part("wing", 0, 0, 0);
            pose.popPose();
        }
        pose.popPose();
    }

    private void arm(int side, float up) {
        pose.pushPose();
        pose.translate(side * 64, 68, 0);
        if (side < 0) {
            // over his head, then forwards, down to the seal in front of him
            turnY(52 * now.strikes);
            turnX(88 * now.strikes);
        }
        turnZ(side > 0 ? -158 : -202 - 103 * up);
        turnX(20 - 14 * up);
        part("upper", 0, 0, 0);
        pose.translate(0, 44, 0);
        turnZ(side < 0 ? -52 * up * (1 - 0.6f * now.strikes) : 0);
        turnX(78 - 70 * up);
        part("fore", 0, 0, 0);
        part("fist", 0, 42, 0);
        if (side < 0) {
            pose.translate(0, 54, 2);
            turnZ(-62 + 40 * now.strikes);
            turnX(35 * now.strikes);
            part("hammer", 0, 0, 0);
            pose.last().pose().transformPosition(0, 78, 0, hammer);
        }
        pose.popPose();
    }
}
