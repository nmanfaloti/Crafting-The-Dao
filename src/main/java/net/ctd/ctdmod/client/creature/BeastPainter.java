package net.ctd.ctdmod.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.ctd.ctdmod.herb.guardian.GuardianKind;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/** Puts together the beasts made by {@code tools/models3d/spirit_beasts.py}, and moves them. */
public final class BeastPainter extends PartPainter {
    static final String FOLDER = "beast";
    static final List<String> PARTS = List.of("tiger_body", "tiger_head", "tiger_leg", "tiger_hind", "tiger_tail",
            "wolf_body", "wolf_head", "wolf_leg", "wolf_hind", "wolf_tail", "qilin_body", "qilin_head", "qilin_leg", "qilin_hind", "qilin_tail",
            "lion_body", "lion_head", "lion_leg", "lion_hind", "lion_tail", "lion_tuft",
            "snake_head", "snake_neck", "snake_body", "snake_thin", "snake_tip");

    /**
     * Where the parts of a four-legged beast go.
     *
     * @param tall  length of its legs, from the ground to where they turn
     * @param wide  how far they are from its middle
     * @param front where the forelegs are, then the hind ones, its neck and its tail
     * @param neck  how much higher than its back its head turns
     */
    private record Frame(String name, float tall, float wide, float front, float hind, float head, float neck, float back, int links, float droop) {
    }

    private static final Frame TIGER = new Frame("tiger", 15, 3.5f, 12, -12, 18, 3, -17, 5, 24);
    private static final Frame WOLF = new Frame("wolf", 16, 3, 10, -10, 16, 3, -13, 3, 36);
    private static final Frame QILIN = new Frame("qilin", 18, 3, 10, -11, 15, 3, -14, 4, 28);
    private static final Frame LION = new Frame("lion", 15, 4, 12, -12, 19, 3, -17, 4, 26);

    private static final float APART = 0.09f;

    /** Links of the serpent behind its raised neck, and the space between two. */
    private static final int RINGS = 11;
    private static final float RING = 5;

    /**
     * What a beast is doing.
     *
     * @param walk  how far it has walked, as the game counts it for limbs
     * @param pace  how fast it walks, from 0 to 1
     * @param age   its time, in ticks
     * @param turn  where its head looks, in degrees, and how much down
     * @param lying from 0 standing to 1 at rest
     * @param bite  how far it is in a blow, from 0 to 1
     */
    public record Pose(float walk, float pace, float age, float turn, float nod, float lying, float bite) {
    }

    public BeastPainter(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        super(FOLDER, pose, buffers, light, overlay);
    }

    public void draw(GuardianKind kind, Pose at) {
        pose.pushPose();
        pose.scale(PIXEL, PIXEL, PIXEL);
        switch (kind) {
            case WHITE_TIGER -> beast(TIGER, at);
            case FROST_WOLF -> beast(WOLF, at);
            case THUNDER_QILIN -> beast(QILIN, at);
            case EMBER_LION -> beast(LION, at);
            case JADE_SERPENT -> serpent(at);
        }
        pose.popPose();
    }

    private void beast(Frame frame, Pose at) {
        float breath = Mth.sin(at.age * 0.07f);
        float strike = Mth.sin(at.bite * Mth.PI);
        float stride = at.walk * 0.62f;
        float bob = Math.abs(Mth.sin(stride)) * 1.2f * at.pace;
        float hip = frame.tall - at.lying * (frame.tall - 5) + bob;
        pose.pushPose();
        pose.translate(0, hip, 2 * strike);
        pose.pushPose();
        turnX(-6 * strike);
        part(frame.name + "_body", 0, 4 + 0.15f * breath, 0);

        pose.translate(0, 4 + frame.neck, frame.head);
        turnY(at.turn * 0.8f);
        turnX(at.nod * 0.7f + 2 * breath + 8 * at.pace * Mth.sin(2 * stride) * 0.4f + 26 * strike - 4 * at.lying);
        pose.scale(1 + APART / 8, 1 + APART / 8, 1);
        part(frame.name + "_head", 0, APART, APART);
        pose.popPose();

        pose.pushPose();                                                                    // the tail falls, and rises at its end
        pose.translate(0, 5, frame.back);
        turnX(-frame.droop * (1 - 0.6f * at.lying));
        for (int i = 0; i < frame.links; i++) {
            turnY((4 + 5 * at.pace) * Mth.sin(at.age * 0.08f - i * 0.7f));
            part(frame.name + "_tail", 0, 0, 0);
            pose.translate(0, 0, -5.4f);
            turnX(i < 1 ? -14 : 17);
        }
        if (frame == LION) {
            part("lion_tuft", 0, 0, 0);
        }
        pose.popPose();

        // It walks a leg at a time; when it runs, the two of a pair nearly go together
        float swing = 34 * at.pace;
        for (int side = -1; side <= 1; side += 2) {
            float late = side > 0 ? 0 : Mth.PI * (1 - 0.6f * at.pace);
            // A hair apart, or the faces that touch those of the body would flicker
            leg(frame.name + "_leg", side * (frame.wide + APART), frame.front + APART, Mth.sin(stride + late) * swing - 82 * at.lying - 30 * strike);
            leg(frame.name + "_hind", side * (frame.wide + APART), frame.hind + APART, Mth.sin(stride + late + Mth.HALF_PI + 0.6f) * swing - 74 * at.lying);
        }
        pose.popPose();
    }

    private void leg(String part, float x, float z, float angle) {
        pose.pushPose();
        pose.translate(x, 0, z);
        turnX(angle);
        part(part, 0, 0, 0);
        pose.popPose();
    }

    /** Its body waves behind a raised neck; at rest it coils around itself. */
    private void serpent(Pose at) {
        float strike = Mth.sin(at.bite * Mth.PI);
        float time = at.walk * 0.7f + at.age * 0.03f;
        float raised = 1 - 0.55f * at.lying;

        pose.pushPose();                                                                    // the neck, link after link from the ground
        pose.translate(0, 0, 14 + 4 * strike);
        float sway = 5 * Mth.sin(at.age * 0.05f);
        turnY(sway + at.turn * 0.3f);
        turnX(-62 * raised + 34 * strike);
        for (int i = 0; i < 4; i++) {
            part(i == 0 ? "snake_body" : "snake_neck", 0, i * APART, 0);
            pose.translate(0, 0, 4.6f);
            turnX((14 * raised) + (i > 1 ? 4 * raised : 0) - 6 * strike);
        }
        turnY(at.turn * 0.4f - sway);
        turnX(at.nod * 0.6f - 8 * raised + 6 * strike);
        part("snake_head", 0, 0, 3);
        pose.popPose();

        float x = 0;
        float z = 14;
        float heading = 180;
        for (int i = 0; i < RINGS; i++) {
            float wave = Mth.sin(time - i * 0.75f) * (16 + 14 * at.pace);
            heading += Mth.lerp(at.lying, wave, 41 - i * 0.5f);
            float step = i == 0 ? 2 : RING;
            x += Mth.sin(heading * Mth.DEG_TO_RAD) * step;
            z += Mth.cos(heading * Mth.DEG_TO_RAD) * step;
            pose.pushPose();
            pose.translate(x, i % 2 * APART, z);
            turnY(heading + 180);
            part(i == RINGS - 1 ? "snake_tip" : i > 6 ? "snake_thin" : "snake_body", 0, 0, 0);
            pose.popPose();
        }
    }
}
