package net.ctd.ctdmod.client.insect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.ctd.ctdmod.client.creature.PartPainter;
import net.ctd.ctdmod.insect.InsectKind;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/**
 * Puts the parts of an insect together (made by {@code tools/models3d/venom_insects.py}) and moves them.
 */
public final class InsectPainter extends PartPainter {
    public static final String FOLDER = "insect";
    public static final List<String> PARTS = List.of("azure_head", "azure_body", "azure_tail", "azure_leg", "scorpion_body", "scorpion_leg",
            "scorpion_claw", "scorpion_tail", "scorpion_sting", "silk_head", "silk_body", "silk_tail");
    private static final int RINGS = 6;
    /** How far a ring is behind the one before. */
    private static final float WAVE = 0.75f;

    /** @param pose at the middle of the insect, on the ground, in blocks */
    public InsectPainter(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        super(FOLDER, pose, buffers, light, overlay);
    }

    /**
     * @param walk how far it has walked, as the game counts it for limbs
     * @param pace how fast it walks, from 0 to 1
     * @param age  its time, in ticks
     */
    public void draw(InsectKind kind, float walk, float pace, float age) {
        draw(kind, walk, pace, age, 0);
    }

    /** @param blow how far it is in a blow, from 0 to 1 */
    public void draw(InsectKind kind, float walk, float pace, float age, float blow) {
        float strikes = blow <= 0 ? 0 : Mth.sin(Mth.PI * (float) Math.pow(blow, 0.6));
        pose.pushPose();
        pose.scale(PIXEL, PIXEL, PIXEL);
        switch (kind) {
            case AZURE_CENTIPEDE -> centipede(walk * 1.6f, pace, age, strikes);
            case BLACK_SCORPION -> scorpion(walk * 1.6f, pace, age, strikes);
            case ICE_SILKWORM -> silkworm(walk * 0.9f, pace, age, strikes);
        }
        pose.popPose();
    }

    /** Its legs step one after the other, in a wave, and its body winds with them. */
    private void centipede(float walk, float pace, float age, float strikes) {
        float sway = 0.35f + 1.6f * pace;
        float time = walk + age * 0.02f;
        ring("azure_head", 12.5f + 2.5f * strikes, Mth.sin(time) * sway, Mth.cos(time) * sway * 7, 1.2f * strikes);
        for (int i = 0; i < RINGS; i++) {
            float late = time - WAVE * (i + 1);
            float side = Mth.sin(late) * sway;
            float z = 9.5f - 4 * i;
            ring("azure_body", z, side, Mth.cos(late) * sway * 7, 0);
            leg("azure_leg", side, 2, z, 3, 0, walk * 2 - i * 1.1f, 4 + 24 * pace, 16 * pace);
        }
        float late = time - WAVE * (RINGS + 1);
        ring("azure_tail", 9.5f - 4 * RINGS, Mth.sin(late) * sway, Mth.cos(late) * sway * 7, 0);
    }

    /** Four legs bear it while the four others step; its tail goes over it to sting. */
    private void scorpion(float walk, float pace, float age, float strikes) {
        float breath = Mth.sin(age * 0.08f);
        part("scorpion_body", 0, 1 + 0.15f * pace * Mth.sin(walk * 4), 0);
        for (int i = 0; i < 4; i++) {
            leg("scorpion_leg", 0, 2, 2.5f - 2 * i, 3, 14 - 10 * i, walk * 2 + i * 2.7f, 22 * pace, 18 * pace);
        }
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * 3, 2, 4);
            pose.scale(side, 1, 1);
            pose.mulPose(Axis.YP.rotationDegrees(4 * breath + 5 * pace * Mth.sin(walk + side) + 24 * strikes));
            turnX(-16 * strikes);
            part("scorpion_claw", 0, 0, 0);
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(0, 3, -7);
        pose.mulPose(Axis.XP.rotationDegrees(-62 + 2 * breath + 3 * pace * Mth.sin(walk * 2) + 60 * strikes));
        for (int i = 0; i < 5; i++) {
            part("scorpion_tail", 0, 0, 0);
            pose.translate(0, 2.7f, 0);
            pose.mulPose(Axis.XP.rotationDegrees(27 + 1.5f * breath - 5 * strikes));
        }
        part("scorpion_sting", 0, 0, 0);
        pose.popPose();
    }

    /** It creeps as a caterpillar: a wave goes from its tail to its head, and each ring rises and goes ahead in turn. */
    private void silkworm(float walk, float pace, float age, float strikes) {
        float time = walk * 1.5f + age * 0.06f;
        float rise = 0.35f + 1.5f * pace;
        float looks = pace < 0.1f ? Mth.sin(age * 0.04f) * 14 * Math.max(0, Mth.sin(age * 0.013f)) : 0;
        creeps("silk_tail", -9, time, rise, 0);
        for (int i = 2; i >= 0; i--) {
            creeps("silk_body", 3 - 4 * i, time - 1.1f * (3 - i), rise, 0);
        }
        creeps("silk_head", 5 + 2 * strikes, time - 4.4f, rise, looks);
    }

    private void creeps(String part, float z, float time, float rise, float turn) {
        ring(part, z - 0.5f * rise * Mth.cos(time), 0, turn, Math.max(0, Mth.sin(time)) * rise);
    }

    private void ring(String part, float z, float side, float turn, float up) {
        pose.pushPose();
        pose.translate(side, up, z);
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        part(part, 0, 0, 0);
        pose.popPose();
    }

    /**
     * One on each side, which step in turn.
     *
     * @param rests how much they are turned back at rest, in degrees
     * @param time  where they are in their step, in radians
     * @param wide  how far they swing, in degrees, and {@code lifts} how high as they go ahead
     */
    private void leg(String part, float x, float y, float z, float half, float rests, float time, float wide, float lifts) {
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(x + side * half, y, z);
            turnY((side < 0 ? 180 : 0) + rests + Mth.sin(time) * wide);
            pose.mulPose(Axis.ZP.rotationDegrees(lifts * Math.max(0, -side * Mth.cos(time))));
            part(part, 0, 0, 0.5f);
            pose.popPose();
        }
    }
}
