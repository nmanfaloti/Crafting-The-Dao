package net.ctd.ctdmod.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.stream.Stream;
import net.ctd.ctdmod.herb.guardian.GuardianKind;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/** Puts together the beasts made by {@code tools/models3d/herb_guardians.py}, and moves them: their paws are set on the ground, then their legs bend. */
public final class BeastPainter extends PartPainter {
    static final String FOLDER = "beast";
    private static final List<String> LEGS = List.of("leg", "shin", "hind", "shank", "heel", "paw");
    static final List<String> PARTS = Stream.concat(
            Stream.of("tiger", "wolf", "qilin", "lion").flatMap(beast -> Stream.concat(LEGS.stream(), Stream.of("body", "head", "tail")).map(part -> beast + "_" + part)),
            Stream.of("tiger_jaw", "wolf_jaw", "lion_jaw", "lion_tuft", "snake_head", "snake_jaw", "snake_neck", "snake_body", "snake_thin", "snake_tip")).toList();

    /**
     * Where the parts of a four-legged beast go.
     *
     * @param tall   how high its legs turn, and {@code bone} the length of the upper ones
     * @param wide   how far they are from its middle
     * @param fore   where the forelegs are, then the hind ones
     * @param head   where its head turns, then how much higher than its back
     * @param jaw    where its jaw turns from there, then how much lower; 0 if it is one with its head
     * @param back   where its tail is, and of how many links
     */
    private record Frame(String name, float tall, float bone, float wide, float fore, float hind, float head, float neck, float jaw, float chin, float back, int links) {
        float shin() {
            return Math.round(tall - bone - ANKLE + 1);
        }

        float shank() {
            return tall - bone - 1;
        }

        /** The bone over its hind paw. */
        float heel() {
            return tall < 16 ? 3 : 4;
        }
    }

    private static final Frame TIGER = new Frame("tiger", 15, 8, 4, 11, -12, 19, 5, 3, 4, -17, 6);
    private static final Frame WOLF = new Frame("wolf", 16, 8, 3, 10, -10, 17, 6, 2, 3, -13, 3);
    private static final Frame QILIN = new Frame("qilin", 18, 9, 3, 10, -11, 13, 5, 0, 0, -14, 4);
    private static final Frame LION = new Frame("lion", 15, 8, 5, 11, -13, 18, 5, 3, 5, -17, 4);

    private static final float APART = 0.09f;
    private static final float ANKLE = 2.5f;
    /** How high its legs turn when it lies. */
    private static final float LIES = 5;
    /** Its stride turns this much for each step the game counts, a quarter of a block: its paws do not slide. */
    private static final float STRIDE = 0.9f;
    private static final float REACH = 4 * Mth.TWO_PI / STRIDE;
    private static final float GROUNDED = 0.6f;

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

    /** How far its jaws are open: it bites, or throws its head back to roar. */
    private static float opens(Pose at) {
        return Math.max(Mth.sin(at.bite * Mth.PI), Mth.clamp((-at.nod - 20) / 30, 0, 1));
    }

    private void beast(Frame frame, Pose at) {
        float breath = Mth.sin(at.age * 0.07f);
        float strike = Mth.sin(at.bite * Mth.PI);
        float stride = at.walk * STRIDE;
        float moves = Math.min(1, at.pace * 2.5f) * (1 - at.lying);
        float hip = Mth.lerp(at.lying, frame.tall - 0.4f, LIES) + 0.5f * moves * Mth.sin(2 * stride) - 1.5f * strike;
        pose.pushPose();
        pose.translate(0, hip, 0);
        pose.pushPose();
        pose.translate(0, 0, 3 * strike);
        turnX(5 * strike + 0.8f * moves * Mth.sin(2 * stride + 1));
        turnY(2 * moves * Mth.sin(stride));
        part(frame.name + "_body", 0, 4 + 0.15f * breath, 0);
        tail(frame, at);

        pose.translate(0, 4 + frame.neck, frame.head);
        turnY(at.turn * 0.8f - 2 * moves * Mth.sin(stride));
        turnX(at.nod * 0.7f + 2 * breath + 12 * strike + 10 * at.lying);
        part(frame.name + "_head", 0, 0, 0);
        if (frame.jaw > 0) {
            pose.translate(0, -frame.chin, frame.jaw);
            turnX(8 + 1.5f * breath + 34 * opens(at) - 5 * at.lying);
            part(frame.name + "_jaw", 0, 0, 0);
        }
        pose.popPose();

        for (int side = -1; side <= 1; side += 2) {
            foreleg(frame, side, at, hip, moves, strike);
            hindleg(frame, side, at, hip, moves);
        }
        pose.popPose();
    }

    /** It falls, and rises at its end. */
    private void tail(Frame frame, Pose at) {
        pose.pushPose();
        pose.translate(0, 4 + frame.neck - 1, frame.back);
        turnX(-50 + 34 * at.lying + 22 * Math.min(1, at.pace));
        for (int i = 0; i < frame.links; i++) {
            turnY((4 + 5 * at.pace) * Mth.sin(at.age * 0.08f - i * 0.7f));
            part(frame.name + "_tail", 0, 0, 0);
            pose.translate(0, 0, -5.4f);
            turnX(Mth.lerp(Math.min(1, at.pace), 16, 8) * (1 - 0.7f * at.lying));
        }
        if (frame == LION) {
            part("lion_tuft", 0, 0, 0);
        }
        pose.popPose();
    }

    private void foreleg(Frame frame, int side, Pose at, float hip, float moves, float strike) {
        float[] step = step(at.walk * STRIDE + Mth.TWO_PI * (side < 0 ? 0.25f : 0.75f), GROUNDED);
        float raised = side > 0 ? strike : 0;                                                 // it strikes with a paw as it bites
        float back = -1 - side * (1 - moves) + moves * REACH * GROUNDED / 2 * step[0];
        back = Mth.lerp(Math.max(at.lying, raised), back, 2 - frame.bone - frame.shin() + side * at.lying);
        float up = 3.5f * moves * step[1] + 7 * raised;
        pose.pushPose();
        pose.translate(side * frame.wide, 0, frame.fore + 2 * strike);
        bones(frame.name + "_leg", frame.bone, frame.name + "_shin", frame.shin(), back, hip - ANKLE - up, -1);
        turnX(30 * moves * step[1] - 25 * raised);
        part(frame.name + "_paw", 0, 0, 0);
        pose.popPose();
    }

    private void hindleg(Frame frame, int side, Pose at, float hip, float moves) {
        float[] step = step(at.walk * STRIDE + (side < 0 ? 0 : Mth.PI), GROUNDED);
        float back = 2.5f + side * (1 - moves) + moves * REACH * GROUNDED / 2 * step[0];
        float up = 3 * moves * step[1];
        float tips = -78 * at.lying + 18 * moves * step[1];                                    // it sits on its heels when it lies
        float heel = frame.heel() * Mth.cos(tips * Mth.DEG_TO_RAD);
        pose.pushPose();
        pose.translate(side * frame.wide, 0, frame.hind);
        bones(frame.name + "_hind", frame.bone, frame.name + "_shank", frame.shank(), Mth.lerp(at.lying, back, 3), hip - ANKLE - heel - up, 1);
        turnX(tips);
        part(frame.name + "_heel", 0, 0, 0);
        pose.translate(0, -frame.heel(), 0);
        turnX(-tips + 30 * moves * step[1]);
        part(frame.name + "_paw", 0, 0, 0);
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
        pose.translate(0, 0, 3);
        part("snake_head", 0, 0, 0);
        pose.translate(0, 0, 1);
        turnX(5 + 2 * Mth.sin(at.age * 0.07f) + 34 * opens(at));
        part("snake_jaw", 0, 0, 0);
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
