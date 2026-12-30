package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import java.util.stream.Stream;
import net.ctd.ctdmod.client.creature.Gait;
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
    /** How far ahead of its ankle its claws are. */
    private static final float TOES = 9;
    private static final int TAIL = 5;

    private float ghost;
    private Gait gait = Gait.STILL;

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
        part(coat(late) + joint, 0, 0, 0);
    }

    private String coat(float late) {
        return ghost > late ? "ghost_" : "white_";
    }

    /** @return its two eyes, in the space the pose started from */
    Vector3f[] tiger(Stance how, float age) {
        ghost = how.ghost;
        Vector3f[] eyes = new Vector3f[2];
        float breath = Mth.sin(age * 0.06f);
        float moves = Math.min(1, how.runs * 4) * (1 - how.leaps);
        float gallop = Mth.clamp((how.runs - 0.45f) / 0.4f, 0, 1);
        gait = new Gait(how.stride / Mth.TWO_PI, moves, Mth.clamp((how.runs - 0.22f) / 0.2f, 0, 1), gallop, how.reach);
        float bend = 14 * gallop * gait.gathered() * (1 - how.leaps) - 7 * how.leaps;                 // its back folds as its paws come under it, then stretches
        float high = HIGH - 9 * how.crouch - 19 * how.lies - 6 * how.bows + gait.bounce(0.6f, 1.4f, 4) + 0.25f * breath;
        float rocks = 4 * moves * gallop * gait.once(0.24f);                                   // on its hind paws, then on the front ones
        float chest = 4 + bend - rocks + 16 * how.bows - 14 * Math.max(0, how.raised) + 6 * Math.min(0, how.raised) * -1 - 6 * how.roars * (1 - how.leaps);
        float rump = -5 - bend - rocks + 7 * how.crouch + 4 * how.bows;
        pose.pushPose();
        turnY(-how.yaw);
        turnX(how.climbs);
        pose.scale(PIXEL * TigerSettings.SCALE, PIXEL * TigerSettings.SCALE, PIXEL * TigerSettings.SCALE);
        pose.mulPose(Axis.ZP.rotationDegrees(14 * how.lies + 1.6f * moves * (1 - gallop) * gait.once(0.15f)));

        pose.pushPose();
        pose.translate(0, high, 0);
        turnX(chest);
        turnY(2.5f * moves * (1 - gallop) * gait.once(0.4f));
        joint("chest", 0.25f);
        head(how, chest, age, breath, eyes);
        pose.popPose();

        pose.pushPose();
        pose.translate(0, high, 0);
        turnX(rump);
        turnY(-2.5f * moves * (1 - gallop) * gait.once(0.4f));
        joint("rump", 0.5f);
        tail(how, age);
        pose.popPose();

        for (int side = -1; side <= 1; side += 2) {
            foreleg(side, how, high, chest);
            hindleg(side, how, high, rump);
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
        turnX(looks - nape - chest + 1.2f * gait.moves() * gait.twice(0.08f));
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

    private void bones(String upper, String lower, float late, float back, float down, int knee) {
        bones(coat(late) + upper, UPPER, coat(late + 0.08f) + lower, LOWER, back, down, knee);
    }

    /** Where this place of its body is once it turned: how far behind its middle, then how high. */
    private static float[] turned(float back, float up, float degrees) {
        float cos = Mth.cos(degrees * Mth.DEG_TO_RAD);
        float sin = Mth.sin(degrees * Mth.DEG_TO_RAD);
        return new float[] {back * cos - up * sin, back * sin + up * cos};
    }

    private void foreleg(int side, Stance how, float high, float chest) {
        float moves = gait.moves();
        Gait.Step step = gait.step(true, side < 0, true);
        float back = -14 - 4 * side * (1 - moves) + step.back();
        float up = Mth.lerp(gait.gallop(), 4.5f, 10) * step.up();
        back = Mth.lerp(how.crouch, back, -17 - 2 * side);
        back = Mth.lerp(Math.max(how.bows, how.lies), back, -30 - side);
        back = Mth.lerp(how.leaps, back, -36);
        up = Mth.lerp(how.leaps, up, 17 + 2 * side);
        float toes = (46 * step.curl() + 16 * step.pushes()) * (1 - how.leaps) - 12 * how.leaps;
        float across = -side * 5 * moves;                                                      // its paws land under its middle
        if (side > 0 && how.raised != 0) {                                                    // up beside its head, then down across
            float much = Math.abs(how.raised);
            back = Mth.lerp(much, back, how.raised > 0 ? -29 : -34);
            up = Mth.lerp(much, up, how.raised > 0 ? 33 : 1);
            toes = Mth.lerp(much, toes, how.raised > 0 ? -50 : 8);
            across += how.raised > 0 ? 14 * much : -16 * much;
        }
        up = Math.max(up, onToes(TOES, toes));
        float[] shoulder = turned(-12, -1, chest);
        pose.pushPose();
        pose.translate(side * 6.6f, high + shoulder[1] + 1.6f * moves * step.bears(), -shoulder[0]);
        pose.mulPose(Axis.ZP.rotationDegrees(across));
        bones("arm", "forearm", 0.3f, back - shoulder[0], high + shoulder[1] - ANKLE - up, -1);
        turnX(toes);
        joint("paw", 0.45f);
        pose.popPose();
    }

    private void hindleg(int side, Stance how, float high, float rump) {
        float moves = gait.moves();
        Gait.Step step = gait.step(false, side < 0, true);
        float back = 16 + 5 * side * (1 - moves) + step.back();
        float up = Mth.lerp(gait.gallop(), 4, 9) * step.up();
        back = Mth.lerp(how.crouch, back, 13 + 2 * side);
        back = Mth.lerp(how.lies, back, 6 + side);
        back = Mth.lerp(how.leaps, back, 42);
        up = Mth.lerp(how.leaps, up, 15 + 2 * side);
        up = Math.max(up, onToes(TOES, 34 * step.curl()));
        float heel = Mth.lerp(Math.max(how.lies, 0.7f * how.crouch), 7, 1.5f);                 // over its ankle: it sits on it when it is low
        float behind = Mth.sqrt(HOCK * HOCK - Math.min(HOCK * HOCK, heel * heel)) + 0.6f;
        float tips = (float) Mth.atan2(-behind, heel) * Mth.RAD_TO_DEG + 55 * how.leaps + 20 * step.curl() + 18 * step.pushes();
        float[] hip = turned(17, 0, rump);
        pose.pushPose();
        pose.translate(side * 5.8f, high + hip[1], -hip[0]);
        pose.mulPose(Axis.ZP.rotationDegrees(-side * 5 * moves));
        bones("thigh", "shank", 0.6f, back + behind - hip[0], high + hip[1] - ANKLE - heel - up, 1);
        turnX(tips);
        joint("hock", 0.72f);
        pose.translate(0, -HOCK, 0);
        turnX(-tips + 34 * step.curl() + 60 * how.leaps);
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
            turnX(i == 0 ? 0 : Mth.lerp(Math.max(how.runs, how.leaps), 14 + 5 * i, 6) - 12 * how.crouch + 5 * gait.moves() * gait.gallop() * gait.once(0.1f + 0.1f * i));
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
