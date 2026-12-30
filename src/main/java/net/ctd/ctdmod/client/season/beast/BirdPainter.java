package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.ctd.ctdmod.client.creature.PartPainter;
import net.ctd.ctdmod.season.beast.BirdSettings;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Puts together the Vermilion Bird made by {@code tools/models3d/vermilion_bird.py}, and beats its wings. */
public final class BirdPainter extends PartPainter {
    public static final List<String> PARTS = List.of("vermilion_body", "vermilion_neck", "vermilion_head", "vermilion_wing", "vermilion_pinion", "vermilion_fan",
            "vermilion_plume", "vermilion_eye", "vermilion_leg", "vermilion_quill", "vermilion_egg");

    /** Pixels of the bird. */
    private static final int ARM = 40;
    private static final int PLUME = 12;
    private static final int PLUMES = 6;
    /** Links of its neck, and how long one is. */
    private static final int NECK = 5;
    private static final float NECK_LINK = 7;
    private static final float HEAD_SIZE = 1.3f;
    private static final float TALONS = 1.5f;
    /** How late the end of a wing is on the rest of it. */
    private static final float LAG = 0.9f;
    /** How much slower its wings come down than they go up. */
    private static final float DOWN = 0.3f;

    /**
     * How it holds itself.
     *
     * @param yaw     where it looks, in degrees, as is {@code pitch}
     * @param roll    how much it leans in its turn, in degrees
     * @param upright 0 when it flies ahead, 1 when it hovers
     * @param bowed   1 when it bows
     * @param folded  0 with its wings spread, 1 when it dives
     * @param beat    where its wings are in their beat, in radians
     * @param force   how wide they beat, in degrees
     */
    record Flight(float yaw, float pitch, float roll, float upright, float bowed, float folded, float beat, float force) {
    }

    /** @param pose at the place the others are counted from */
    public BirdPainter(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        super(DragonPainter.FOLDER, pose, buffers, light, overlay);
    }

    /** Its feathers are lights: they are hardly darker from below. */
    @Override
    protected float ownLight() {
        return 0.55f;
    }

    private void toPixels(float size) {
        pose.scale(PIXEL * size, PIXEL * size, PIXEL * size);
    }

    /** @return the tips of its wings, then that of its longest feather, in the space the pose started from */
    Vector3f[] bird(Flight how, float age) {
        Vector3f[] tips = new Vector3f[3];
        float beat = how.beat + DOWN * Mth.sin(how.beat);
        float rises = -0.07f * how.force * Mth.sin(beat + 0.4f);                               // it rises when its wings come down
        pose.pushPose();
        turnY(-how.yaw);
        float lean = Mth.lerp(how.bowed, Mth.lerp(how.upright, how.pitch, -38), 16);
        pose.mulPose(Axis.ZP.rotationDegrees(how.roll));
        turnX(lean);
        toPixels(BirdSettings.SCALE);
        pose.translate(0, rises, 0);
        part("vermilion_body", 0, 0, 0);

        neck(how, lean, rises, age);

        for (int side = -1; side <= 1; side += 2) {
            tips[side < 0 ? 0 : 1] = wing(side, how, beat);
            pose.pushPose();
            pose.translate(side * 4, -6, -5);
            turnX(Mth.lerp(how.upright * (1 - how.bowed), 62, 28) + 4 * Mth.sin(age * 0.08f + side));
            pose.scale(TALONS, TALONS, TALONS);
            part("vermilion_leg", side < 0 ? 1 : 0, 0, 0);
            pose.popPose();
        }

        pose.translate(0, 3, -17);
        turnX(-6 + 5 * Mth.sin(beat - 1.4f) * how.force / 40);
        pose.pushPose();
        pose.scale(1 + 0.45f * how.upright * (1 - how.bowed) - 0.3f * how.folded, 1, 1);           // it opens its tail to stay there
        part("vermilion_fan", 0, 0, 0);
        pose.popPose();
        for (int side = -2; side <= 2; side++) {
            Vector3f tip = plume(side, how, age);
            tips[2] = side == 0 ? tip : tips[2];
        }
        pose.popPose();
        return tips;
    }

    /** It rises in an S from its breast; its head looks where it wants and stays at the same height, whatever its body does. */
    private void neck(Flight how, float lean, float rises, float age) {
        pose.pushPose();
        pose.translate(0, 6.5f, 16);
        float low = Math.max(how.bowed * 0.75f, how.folded);
        float turned = lean;
        for (int i = 0; i < NECK; i++) {
            float bend = Mth.lerp(low, i == 0 ? -52 - lean * 0.6f : -10 + 9 * i, i == 0 ? -12 : 5) + (i == 0 ? 1.5f * rises : 0) + 2.5f * Mth.sin(age * 0.06f - i * 0.8f);
            turned += bend;
            turnX(bend);
            float thick = 1.25f - 0.13f * i;                                                 // it gets thinner towards its head
            pose.pushPose();
            pose.scale(thick, thick, 1);
            part("vermilion_neck", 0, 0, 0);
            pose.popPose();
            pose.translate(0, 0, NECK_LINK);
        }
        turnX(how.pitch - turned + 6 * how.bowed);
        pose.scale(HEAD_SIZE, HEAD_SIZE, HEAD_SIZE);
        part("vermilion_head", 0, 0.5f, 2);
        pose.popPose();
    }

    private Vector3f here() {
        return pose.last().pose().transformPosition(new Vector3f());
    }

    /**
     * As those of an eagle: they come down open and strong, their ends bent up by the air; then the wrists rise first, and the wings
     * go up half folded, faster.
     */
    private Vector3f wing(int side, Flight how, float beat) {
        float much = how.force / 40;
        float up = Math.max(0, Mth.cos(beat - 0.25f)) * Math.min(1, much * 1.3f) * (1 - how.folded);
        float down = Math.max(0, -Mth.cos(beat - 0.25f)) * much * (1 - how.folded);
        pose.pushPose();
        pose.translate(side * 6, 5, 4);
        pose.scale(side, 1, 1);
        turnY(48 * how.folded + 16 * up);
        pose.mulPose(Axis.ZP.rotationDegrees(6 + how.force * Mth.sin(beat) * (1 - 0.7f * how.folded)));
        turnX(-10 * how.upright + 12 * down - 16 * up);                                         // its edge goes down with it, then up
        part("vermilion_wing", 0, 0, 0);
        pose.translate(ARM, 0, 0);
        turnY(62 * how.folded + 44 * up);
        pose.mulPose(Axis.ZP.rotationDegrees(-4 - 30 * up + 14 * down + 0.3f * how.force * Mth.sin(beat - LAG) * (1 - 0.7f * how.folded)));
        part("vermilion_pinion", 0, 0.05f, 0);
        pose.translate(48, 0, -8);
        Vector3f tip = here();
        pose.popPose();
        return tip;
    }

    /** One of the three long feathers: each link follows the one before. */
    private Vector3f plume(int side, Flight how, float age) {
        pose.pushPose();
        pose.translate(side * 2.4f, 0.1f * side, -18);
        turnY(-side * (9 - 4 * how.folded));
        int links = PLUMES + 1 - Math.abs(side);
        for (int i = 0; i < links; i++) {
            turnX(6 * Mth.sin(age * 0.11f - i * 0.75f + side) - 3 * how.upright);
            turnY(4 * Mth.sin(age * 0.07f - i * 0.6f + 2 * side) + side * 0.8f - how.roll * 0.08f);
            part("vermilion_plume", 0, 0, 0);
            pose.translate(0, 0, -PLUME);
        }
        part("vermilion_eye", 0, 0, 0);
        pose.translate(0, 0, -PLUME);
        Vector3f tip = here();
        pose.popPose();
        return tip;
    }

    /** Its foot is on the ground; it trembles more and more, up to 1. */
    void egg(float near, float age, float turn) {
        pose.pushPose();
        toPixels(BirdSettings.SCALE * (1 + 0.03f * near * Mth.sin(age * 0.5f)));
        turnY(turn);
        pose.mulPose(Axis.ZP.rotationDegrees(5 * near * near * Mth.sin(age * 1.1f)));
        turnX(3 * near * near * Mth.sin(age * 1.7f));
        part("vermilion_egg", 0, 0, 0);
        pose.popPose();
    }

    /** A feather planted there, its point {@code high} blocks over the ground. */
    void quill(float high, float tilt, float turn, float size) {
        pose.pushPose();
        turnY(turn);
        turnX(90 + tilt);
        pose.translate(0, 0, -high);
        toPixels(2.2f * size);
        part("vermilion_quill", 0, 0, -11);
        pose.popPose();
    }
}
