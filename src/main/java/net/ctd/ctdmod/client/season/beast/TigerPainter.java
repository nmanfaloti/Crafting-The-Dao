package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import java.util.stream.Stream;
import net.ctd.ctdmod.client.creature.PartPainter;
import net.ctd.ctdmod.season.beast.TigerSettings;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Puts together the White Tiger made by {@code tools/models3d/white_tiger.py}. Its paws are set on the ground first, then its legs bend for
 * them to be there, whatever its body does.
 */
public final class TigerPainter extends PartPainter {
    private static final List<String> JOINTS = List.of("chest", "rump", "neck", "head", "jaw", "arm", "forearm", "thigh", "shank", "hock", "paw", "tail", "tuft");
    public static final List<String> PARTS = Stream.concat(Stream.of("white_blade"), JOINTS.stream().flatMap(joint -> Stream.of("white_" + joint, "ghost_" + joint))).toList();

    /** Pixels of the tiger: how high its back is, its bones, and how high its ankles are when its paws are flat. */
    private static final float HIGH = 29;
    private static final float UPPER = 14;
    private static final float LOWER = 12;
    private static final float HOCK = 7.4f;
    private static final float ANKLE = 4;
    private static final int TAIL = 5;
    /** Part of a stride when a paw is on the ground, as it walks then as it runs. */
    private static final float WALKS_ON = 0.62f;
    private static final float RUNS_ON = 0.36f;

    private float ghost;

    /**
     * How it holds itself; all go from 0 to 1 but where it says so.
     *
     * @param yaw    where its body looks, in degrees
     * @param pitch  how much its head looks down, in degrees
     * @param climbs how much its body goes up or down, in degrees
     * @param stride where it is in its stride, in radians
     * @param reach  how far its body goes in one stride, in pixels
     * @param runs   how fast it goes
     * @param crouch how low it is
     * @param bows   its chest and head low before someone
     * @param leaps  stretched in the air
     * @param lies   fallen
     * @param raised its paw is up for a blow, then goes below 0 as it falls
     * @param roars  how far its jaws are open
     * @param ghost  how far its dark coat has spread, from its head to its tail
     */
    record Stance(float yaw, float pitch, float climbs, float stride, float reach, float runs, float crouch, float bows, float leaps, float lies, float raised, float roars, float ghost) {
    }

    /** @param pose at the middle of its feet */
    public TigerPainter(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        super(DragonPainter.FOLDER, pose, buffers, light, overlay);
    }

    @Override
    protected float ownLight() {
        return 0.3f;
    }

    /** @param late how far from its head this is, from 0 to 1 */
    private void joint(String joint, float late) {
        part((ghost > late ? "ghost_" : "white_") + joint, 0, 0, 0);
    }

    /** @return its two eyes, in the space the pose started from */
    Vector3f[] tiger(Stance how, float age) {
        ghost = how.ghost;
        Vector3f[] eyes = new Vector3f[2];
        float breath = Mth.sin(age * 0.06f);
        float moves = Math.min(1, how.runs * 4) * (1 - how.leaps);
        float gallop = Mth.clamp((how.runs - 0.45f) / 0.4f, 0, 1);
        float bend = 9 * gallop * Mth.sin(how.stride);                                        // its back works when it runs
        float high = HIGH - 9 * how.crouch - 19 * how.lies - 6 * how.bows + 2.4f * gallop * Mth.cos(how.stride) + 0.5f * moves * Mth.sin(2 * how.stride) + 0.25f * breath;
        float chest = 4 + bend + 16 * how.bows - 14 * Math.max(0, how.raised) + 6 * Math.min(0, how.raised) * -1 - 6 * how.roars * (1 - how.leaps);
        float rump = -5 - bend + 7 * how.crouch + 4 * how.bows;
        pose.pushPose();
        turnY(-how.yaw);
        turnX(how.climbs);
        pose.scale(PIXEL * TigerSettings.SCALE, PIXEL * TigerSettings.SCALE, PIXEL * TigerSettings.SCALE);
        pose.mulPose(Axis.ZP.rotationDegrees(14 * how.lies + 1.6f * moves * Mth.sin(how.stride)));

        pose.pushPose();
        pose.translate(0, high, 0);
        turnX(chest);
        turnY(2.5f * moves * (1 - gallop) * Mth.sin(how.stride));
        joint("chest", 0.25f);
        head(how, chest, age, breath, eyes);
        pose.popPose();

        pose.pushPose();
        pose.translate(0, high, 0);
        turnX(rump);
        turnY(-2.5f * moves * (1 - gallop) * Mth.sin(how.stride));
        joint("rump", 0.5f);
        tail(how, age);
        pose.popPose();

        for (int side = -1; side <= 1; side += 2) {
            foreleg(side, how, high, chest, moves, gallop);
            hindleg(side, how, high, rump, moves, gallop);
        }
        pose.popPose();
        return eyes;
    }

    /** Its head stays still while its body moves under it. */
    private void head(Stance how, float chest, float age, float breath, Vector3f[] eyes) {
        float nape = 12 + 7 * how.crouch + 8 * how.bows - 20 * how.roars * (1 - how.leaps) - 8 * how.leaps - 0.4f * breath;
        float looks = Mth.lerp(how.lies, Mth.lerp(how.bows, how.pitch - how.climbs + 6, 24), 22) - 12 * how.roars;
        pose.translate(0, 2, 18);
        turnX(nape);
        turnY(3 * Mth.sin(age * 0.023f));
        joint("neck", 0.1f);
        pose.translate(0, 1, 12);
        turnX(looks - nape - chest);
        pose.mulPose(Axis.ZP.rotationDegrees(-10 * how.lies + 3 * Mth.sin(age * 0.031f)));
        joint("head", 0.02f);
        for (int side = -1; side <= 1; side += 2) {
            eyes[side < 0 ? 0 : 1] = pose.last().pose().transformPosition(new Vector3f(side * 5, 2, 11.4f));
        }
        pose.translate(0, -5.2f, 6);
        turnX(9 + 5 * (1 - how.bows) + 2 * breath + 36 * how.roars);
        joint("jaw", 0.04f);
    }

    // ITS LEGS

    /** Where a paw is in its stride: how far behind its place, from -1 to 1, then how high it is lifted, from 0 to 1. It is on the ground at first. */
    private static float[] step(float stride, float grounded) {
        float part = Mth.positiveModulo(stride / Mth.TWO_PI, 1);
        if (part < grounded) {
            return new float[] {2 * part / grounded - 1, 0};
        }
        float air = (part - grounded) / (1 - grounded);
        return new float[] {Mth.cos(air * Mth.PI), Mth.sin(air * Mth.PI)};
    }

    /** Draws two bones that end there, {@code back} and {@code down} from here, and stays at their end, level. @param knee 1 when it bends forwards */
    private void bones(String upper, String lower, float late, float back, float down, int knee) {
        float far = Mth.clamp(Mth.sqrt(back * back + down * down), UPPER - LOWER + 0.5f, UPPER + LOWER - 0.01f);
        float one = (float) Math.acos((UPPER * UPPER + far * far - LOWER * LOWER) / (2 * UPPER * far));
        float two = (float) Math.acos((UPPER * UPPER + LOWER * LOWER - far * far) / (2 * UPPER * LOWER));
        float first = (float) (Mth.atan2(back, down) - knee * one) * Mth.RAD_TO_DEG;
        float second = knee * (Mth.PI - two) * Mth.RAD_TO_DEG;
        turnX(first);
        joint(upper, late);
        pose.translate(0, -UPPER, 0);
        turnX(second);
        joint(lower, late + 0.08f);
        pose.translate(0, -LOWER, 0);
        turnX(-first - second);
    }

    /** Where this place of its body is once it turned: how far behind its middle, then how high. */
    private static float[] turned(float back, float up, float degrees) {
        float cos = Mth.cos(degrees * Mth.DEG_TO_RAD);
        float sin = Mth.sin(degrees * Mth.DEG_TO_RAD);
        return new float[] {back * cos - up * sin, back * sin + up * cos};
    }

    private void foreleg(int side, Stance how, float high, float chest, float moves, float gallop) {
        float grounded = Mth.lerp(gallop, WALKS_ON, RUNS_ON);
        float[] step = step(how.stride + Mth.TWO_PI * Mth.lerp(gallop, side < 0 ? 0.25f : 0.75f, side < 0 ? 0.5f : 0.6f), grounded);
        float back = -14 - 4 * side * (1 - moves) + moves * how.reach * grounded / 2 * step[0];
        float up = moves * Mth.lerp(gallop, 4.5f, 9) * step[1];
        back = Mth.lerp(how.crouch, back, -17 - 2 * side);
        back = Mth.lerp(Math.max(how.bows, how.lies), back, -30 - side);
        back = Mth.lerp(how.leaps, back, -36);
        up = Mth.lerp(how.leaps, up, 17 + 2 * side);
        float toes = 28 * moves * step[1] * (1 - how.leaps) - 12 * how.leaps;
        float across = 0;
        if (side > 0 && how.raised != 0) {                                                    // up beside its head, then down across
            float much = Math.abs(how.raised);
            back = Mth.lerp(much, back, how.raised > 0 ? -29 : -34);
            up = Mth.lerp(much, up, how.raised > 0 ? 33 : 1);
            toes = Mth.lerp(much, toes, how.raised > 0 ? -50 : 8);
            across = how.raised > 0 ? 14 * much : -16 * much;
        }
        float[] shoulder = turned(-12, -1, chest);
        pose.pushPose();
        pose.translate(side * 6.6f, high + shoulder[1] + (step[1] > 0 ? 0 : 1.2f * moves), -shoulder[0]);
        pose.mulPose(Axis.ZP.rotationDegrees(across));
        bones("arm", "forearm", 0.3f, back - shoulder[0], high + shoulder[1] - ANKLE - up, -1);
        turnX(toes);
        joint("paw", 0.45f);
        pose.popPose();
    }

    private void hindleg(int side, Stance how, float high, float rump, float moves, float gallop) {
        float grounded = Mth.lerp(gallop, WALKS_ON, RUNS_ON);
        float[] step = step(how.stride + Mth.TWO_PI * Mth.lerp(gallop, side < 0 ? 0 : 0.5f, side < 0 ? 0 : 0.1f), grounded);
        float back = 16 + 5 * side * (1 - moves) + moves * how.reach * grounded / 2 * step[0];
        float up = moves * Mth.lerp(gallop, 4, 8) * step[1];
        back = Mth.lerp(how.crouch, back, 13 + 2 * side);
        back = Mth.lerp(how.lies, back, 6 + side);
        back = Mth.lerp(how.leaps, back, 42);
        up = Mth.lerp(how.leaps, up, 15 + 2 * side);
        float heel = Mth.lerp(Math.max(how.lies, 0.7f * how.crouch), 7, 1.5f);                 // over its ankle: it sits on it when it is low
        float behind = Mth.sqrt(HOCK * HOCK - Math.min(HOCK * HOCK, heel * heel)) + 0.6f;
        float tips = (float) Mth.atan2(-behind, heel) * Mth.RAD_TO_DEG + 55 * how.leaps + 20 * moves * step[1];
        float[] hip = turned(17, 0, rump);
        pose.pushPose();
        pose.translate(side * 5.8f, high + hip[1], -hip[0]);
        bones("thigh", "shank", 0.6f, back + behind - hip[0], high + hip[1] - ANKLE - heel - up, 1);
        turnX(tips);
        joint("hock", 0.72f);
        pose.translate(0, -HOCK, 0);
        turnX(-tips + 30 * moves * step[1] + 60 * how.leaps);
        joint("paw", 0.76f);
        pose.popPose();
    }

    private void tail(Stance how, float age) {
        pose.translate(0, 5, -24);
        turnX(Mth.lerp(Math.max(how.runs, how.leaps), -48, -12) - 6 * how.lies + 14 * how.crouch);
        for (int i = 0; i < TAIL; i++) {
            if (i > 0) {
                pose.translate(0, 0, -9);
            }
            turnX(i == 0 ? 0 : Mth.lerp(Math.max(how.runs, how.leaps), 14 + 5 * i, 6) - 12 * how.crouch);
            turnY((4 + 9 * how.crouch) * Mth.sin(age * (0.06f + 0.10f * how.crouch) - i * 0.7f));
            joint("tail", 0.8f + 0.03f * i);
        }
        pose.translate(0, 0, -7);
        joint("tuft", 0.96f);
    }

    /** A sword planted there, its point {@code high} blocks over the ground. */
    void blade(float high, float turn, float tilt, float size) {
        pose.pushPose();
        pose.translate(0, high, 0);
        turnY(turn);
        turnX(tilt);
        float pixel = PIXEL * 1.35f * size;
        pose.scale(pixel, pixel, pixel);
        part("white_blade", 0, 0, 0);
        pose.popPose();
    }
}
