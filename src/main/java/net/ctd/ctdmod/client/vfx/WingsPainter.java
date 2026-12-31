package net.ctd.ctdmod.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import net.ctd.ctdmod.client.creature.PartPainter;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.util.Mth;

/**
 * The wings made by {@code tools/models3d/mahayana_wings.py}, built like those of a bird: three bones, long feathers on the hand, others on
 * the arm, and two rows that cover their roots. A move starts at the shoulder; the end of the wing follows, and its feathers bend.
 */
public final class WingsPainter extends PartPainter {
    public static final String FOLDER = "mahayana";
    public static final List<String> PARTS = List.of("primary_root", "primary_tip", "secondary", "covert", "down", "limb0", "limb1", "limb2");

    /** Of each bone: how long it is, then how much it rises when folded, open, lifted for the beat, and at the end of it, in degrees. */
    private static final float[][] BONES = {{24, 100, 52, 80, 6}, {28, -74, 20, 50, -20}, {18, -84, 38, 66, -34}};
    /** Seconds between two bones. */
    private static final float LATE = 0.07f;
    private static final int PRIMARIES = 10;
    private static final int SECONDARIES = 16;
    private static final int COVERTS = 22;
    private static final float PRIMARY_ROOT = 28;

    /** Where the wings are in their move, each from 0 to 1; {@code gone} is negative before the feathers leave, then in seconds. */
    record Stance(float open, float lifted, float beaten, float gone) {
    }

    interface Moves {
        Stance at(float time);
    }

    private final Moves moves;
    private final float time;
    private final float shown;
    private float alpha;
    private final float[] rises = new float[BONES.length];
    private final float[] speeds = new float[BONES.length];
    private final float[][] joints = new float[BONES.length + 1][2];
    private Stance now;

    /** @param pose between their two roots, turned as the one who wears them, at their size */
    WingsPainter(PoseStack pose, MultiBufferSource buffers, Moves moves, float time, float shown) {
        super(FOLDER, pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        this.moves = moves;
        this.time = time;
        this.shown = shown;
    }

    @Override
    protected float ownLight() {
        return 0.85f;
    }

    @Override
    protected RenderType look() {
        return RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS);
    }

    @Override
    protected VertexConsumer through(VertexConsumer out) {
        float much = alpha;
        return new Veiled(out, y -> much);
    }

    void draw() {
        now = moves.at(time);
        pose.scale(PIXEL, PIXEL, PIXEL);
        place();
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            turnY(side > 0 ? 0 : 180);
            pose.translate(2, 0, 0);
            wing(side);
            pose.popPose();
        }
    }

    private void turnZ(float degrees) {
        pose.mulPose(Axis.ZP.rotationDegrees(degrees));
    }

    private float rise(int bone, float time) {
        Stance at = moves.at(time - LATE * bone);
        float[] b = BONES[bone];
        float rise = Mth.lerp(at.open, b[1], b[2] + (2 + bone) * Courbe.sin(2.2f * (time - 0.2f * bone)));
        return Mth.lerp(at.beaten, Mth.lerp(at.lifted, rise, b[3]), b[4]);
    }

    private void place() {
        for (int i = 0; i < BONES.length; i++) {
            rises[i] = rise(i, time);
            speeds[i] = (rises[i] - rise(i, time - 0.05f)) / 0.05f;
            float much = BONES[i][0] * Mth.lerp(now.open, 0.6f, 1);
            joints[i + 1][0] = joints[i][0] + much * Courbe.cos(rises[i] * Mth.DEG_TO_RAD);
            joints[i + 1][1] = joints[i][1] + much * Courbe.sin(rises[i] * Mth.DEG_TO_RAD);
        }
    }

    /** In front of the wing is towards {@code side} of z: the left one is the right one turned around. */
    private void wing(int side) {
        for (int i = 0; i < BONES.length; i++) {
            alpha = shown * (1 - Courbe.lisse(now.gone / 0.35f));
            if (alpha > 0) {
                pose.pushPose();
                pose.translate(joints[i][0], joints[i][1], 0);
                turnZ(rises[i]);
                pose.scale(Mth.lerp(now.open, 0.6f, 1), 1, 1);
                part("limb" + i, 0, 0, 0);
                pose.popPose();
            }
        }
        for (int i = 0; i < SECONDARIES; i++) {
            float along = (i + 0.4f) / SECONDARIES;
            float fan = Mth.lerp(along, -16, 42);
            feather("secondary", 2 * along, fan, 0.82f + 0.5f * along * along, -1.5f - 0.12f * i, side, i);
        }
        for (int i = 0; i < PRIMARIES; i++) {
            float along = (i + 0.5f) / PRIMARIES;
            // the longest are not the last
            float size = 0.78f + 0.36f * Courbe.sin(Mth.PI * (0.2f + 0.6f * along));
            feather("primary", 2 + along, Mth.lerp(along, 47, 118), size, -3.6f - 0.14f * i, side, 20 + i);
        }
        for (int i = 0; i < COVERTS; i++) {
            float along = (i + 0.5f) / COVERTS;
            feather("covert", 3 * along, Mth.lerp(along * along, -12, 104), 0.9f + 0.2f * along, 3.2f + 0.08f * i, side, 40 + i);
        }
        for (int i = 0; i < COVERTS; i++) {
            float along = (i + 0.2f) / COVERTS;
            feather("down", 3 * along, Mth.lerp(along * along, -6, 96), 1, 5.4f + 0.06f * i, side, 70 + i);
        }
    }

    /**
     * @param along  where its root is: 0 the shoulder, 3 the end of the hand
     * @param fan    how far from straight down it points when the wing is open, in degrees
     * @param before how far in front of the bones it is
     */
    private void feather(String kind, float along, float fan, float size, float before, int side, int index) {
        int bone = Math.min(BONES.length - 1, (int) along);
        float on = along - bone;
        float chance = Mth.frac(0.618f * index + 0.31f * side);
        float gone = Math.max(0, now.gone - 0.04f * (3 - along) - 0.12f * chance);
        alpha = shown * (1 - Courbe.lisse(gone / (0.4f + 0.3f * chance)));
        if (alpha <= 0.02f) {
            return;
        }
        float turned = rises[bone] - BONES[bone][2];
        float angle = Mth.lerp(now.open, 5 + 4 * along, fan) + 0.72f * turned * now.open;
        float bends = Mth.clamp(-0.035f * speeds[bone], -26, 26) * (0.4f + 0.2f * along);
        float x = Mth.lerp(on, joints[bone][0], joints[bone + 1][0]);
        float y = Mth.lerp(on, joints[bone][1], joints[bone + 1][1]);
        // they leave with the beat, then drift down as they turn
        x += (50 + 50 * chance) * (1 - (float) Math.exp(-3 * gone)) * (0.4f + 0.3f * along);
        y += gone * (110 * Mth.frac(7.3f * chance) - 25) - 30 * gone * gone + 3 * Courbe.sin(5 * gone + 6 * chance) * Math.min(1, 2 * gone);
        pose.pushPose();
        pose.translate(x, y, side * (before + 90 * gone * (chance - 0.6f)));
        turnZ(angle + bends + gone * 260 * (Mth.frac(3.7f * chance) - 0.5f));
        turnY(gone * 300 * (chance - 0.5f));
        pose.scale(size, size, 1);
        if (kind.equals("primary")) {
            part("primary_root", 0, 0, 0);
            pose.translate(0, -PRIMARY_ROOT, 0);
            turnZ(1.1f * bends + 4);
            part("primary_tip", 0, 0, 0);
        } else {
            part(kind, 0, 0, 0);
        }
        pose.popPose();
    }
}
