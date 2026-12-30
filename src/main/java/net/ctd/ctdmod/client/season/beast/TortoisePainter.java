package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.client.creature.PartPainter;
import net.ctd.ctdmod.season.beast.TortoiseSettings;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Puts together the Black Tortoise made by {@code tools/models3d/black_tortoise.py}: the island, and the serpent coiled on its peak. */
public final class TortoisePainter extends PartPainter {
    public static final List<String> PARTS = List.of("black_shell", "black_garden", "black_peak", "black_neck", "black_head", "black_jaw", "black_leg", "black_tail",
            "ice_coil", "ice_tip", "ice_head", "ice_jaw", "ice_spire");

    /** Pixels of the tortoise: where the coils begin and end, how far from the middle of the peak,
     * and how long a link of them is. */
    private static final float COILS_FROM = 37;
    private static final float COILS_TO = 58;
    private static final float WIDE = 13.5f;
    private static final float NARROW = 9;
    private static final float TURNS = 2.1f;
    private static final float LINK_LONG = 12;
    private static final int COILS = 27;
    private static final int NECK = 11;
    private static final float HEAD_OVER = 78;
    private static final float HEAD_SIZE = 1.3f;
    /** That of its own head. */
    private static final float JAWS_SIZE = 1.25f;
    /** Part of a stride when a leg is on the ground. */
    private static final float STANDS_ON = 0.76f;

    /**
     * How it holds itself; all go from 0 to 1 but where it says so.
     *
     * @param yaw    where it looks, in degrees
     * @param stride where it is in its stride, in radians
     * @param runs   how fast it goes
     * @param sunk   how low it lies
     * @param swims  when there is nothing under it
     * @param rears  its forelegs are up
     * @param roars  how far its jaws are open
     * @param shakes how much it shakes itself
     * @param gaze   what its serpent looks at, in pixels, from the bottom of its shell, ahead being z
     * @param rises  the serpent is ready to strike
     * @param bites  its head is where it looks
     * @param breathes its jaws are open
     * @param rolls    how much its shell leans at each step: not while someone is on it
     */
    record Stance(float yaw, float stride, float runs, float sunk, float swims, float rears, float roars, float shakes, Vec3 gaze, float rises, float bites, float breathes, float rolls) {
    }

    /** @param pose at the middle of its feet */
    public TortoisePainter(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        super(DragonPainter.FOLDER, pose, buffers, light, overlay);
    }

    @Override
    protected float ownLight() {
        return 0.35f;
    }

    private void turnZ(float degrees) {
        pose.mulPose(Axis.ZP.rotationDegrees(degrees));
    }

    /** @return where the head of its serpent is, in pixels, from the bottom of its shell */
    Vec3 tortoise(Stance how, float age) {
        pose.pushPose();
        turnY(-how.yaw);
        pose.translate(0, TortoiseSettings.STANDS * (1 - how.sunk), 0);
        turnZ(4.5f * how.shakes * Mth.sin(age * 1.7f) + 1.3f * how.rolls * walks(how) * Mth.sin(how.stride + 0.9f));
        turnX(-9 * how.rears + 2 * how.swims * Mth.sin(age * 0.07f));
        pose.scale(PIXEL * TortoiseSettings.SCALE, PIXEL * TortoiseSettings.SCALE, PIXEL * TortoiseSettings.SCALE);
        part("black_shell", 0, 0, 0);
        part("black_garden", 0, 0, 0);
        part("black_peak", 0, 0, 0);
        for (int side = -1; side <= 1; side += 2) {
            for (int front = -1; front <= 1; front += 2) {
                leg(side, front, how, age);
            }
        }
        head(how, age);
        pose.pushPose();
        pose.translate(0, 2 + 3 * how.sunk, -53);
        turnY(9 * Mth.sin(age * 0.045f));
        turnX(4 * Mth.sin(age * 0.06f) - 10 * how.sunk);
        part("black_tail", 0, 0, 0);
        pose.popPose();
        Vec3 bite = serpent(how, age);
        pose.popPose();
        return bite;
    }

    private static float walks(Stance how) {
        return Math.min(1, 2 * how.runs) * (1 - how.swims) * (1 - how.sunk);
    }

    /** Heavy, it always has three legs on the ground: each goes back slowly under it, then forward at once. */
    private void leg(int side, int front, Stance how, float age) {
        float[] step = step(how.stride + Mth.TWO_PI * (front > 0 ? side < 0 ? 0.65f : 0.15f : side < 0 ? 0 : 0.5f), STANDS_ON);
        float walks = walks(how);
        pose.pushPose();
        pose.translate(side * (40 - 4 * how.sunk), 2 + 5 * how.sunk + 5 * walks * step[1] + (front > 0 ? 5 * how.rears : 0), front * 40);
        turnY(side * front * (12 + 14 * how.sunk));
        turnZ(side * (72 * how.sunk + 48 * how.swims));
        turnX(22 * walks * step[0] + how.swims * (28 * Mth.sin(age * 0.09f + (front > 0 ? 0 : 1.6f)) - 15) - (front > 0 ? 28 * how.rears : -12 * how.rears));
        pose.scale(side, 1, 1);
        part("black_leg", 0, 0, 0);
        pose.popPose();
    }

    private void head(Stance how, float age) {
        float breath = Mth.sin(age * 0.045f);
        float up = how.roars * (1 - how.rears);
        float proud = 17 * (1 - how.sunk) * (1 - how.rears);                                // its neck goes up, its head looks ahead
        pose.pushPose();
        pose.translate(0, 4, 49);
        turnX(3.5f * walks(how) * Mth.sin(2 * how.stride) - 10 - proud - 14 * how.sunk - 16 * up - 6 * how.rears + 1.5f * breath);
        turnY(3 * Mth.sin(age * 0.021f));
        part("black_neck", 0, 0, 0);
        pose.translate(0, 0.5f, 10);
        turnX(-2 + 8 * how.sunk - 8 * up + breath);
        part("black_neck", 0, 0, 0);
        pose.translate(0, 1.5f, 13);
        turnX(-3.5f * walks(how) * Mth.sin(2 * how.stride) + 13 + proud + 4 * how.sunk - 8 * up + 14 * how.rears - breath);
        pose.scale(JAWS_SIZE, JAWS_SIZE, JAWS_SIZE);
        part("black_head", 0, 0, 0);
        pose.translate(0, -6, 9);
        turnX(13 + 2 * breath + 24 * how.roars);
        part("black_jaw", 0, 0, 0);
        pose.popPose();
    }

    // THE SERPENT

    private static Vec3 coil(float part) {
        float angle = part * TURNS * Mth.TWO_PI;
        float wide = Mth.lerp(part, WIDE, NARROW);
        return new Vec3(wide * Mth.cos(angle), Mth.lerp(part * part * 0.4f + part * 0.6f, COILS_FROM, COILS_TO), wide * Mth.sin(angle));
    }

    private Vec3 serpent(Stance how, float age) {
        Vec3 flat = how.gaze.multiply(1, 0, 1);
        flat = flat.lengthSqr() < 1 ? new Vec3(0, 0, 1) : flat.normalize();
        float lean = 15 - 13 * how.rises + 8 * how.breathes;
        Vec3 calm = flat.scale(lean).add(2.5 * Mth.sin(age * 0.05f), HEAD_OVER + 9 * how.rises - 4 * how.breathes + 1.5 * Mth.sin(age * 0.08f), 2.5 * Mth.cos(age * 0.037f));
        Vec3 head = calm.lerp(how.gaze.subtract(flat.scale(9)).add(0, 9, 0), how.bites);
        Vec3 look = how.gaze.add(0, 4, 0).subtract(head).normalize();
        Vec3 proud = new Vec3(flat.x, Math.max(look.y, -0.3), flat.z).normalize();          // at rest it does not bow its head
        look = proud.lerp(look, Math.max(how.bites, how.breathes)).normalize();

        List<Vec3> line = new ArrayList<>();
        for (int i = 0; i <= COILS; i++) {
            line.add(coil(i / (float) COILS));
        }
        Vec3 from = line.getLast();
        Vec3 first = from.add(from.subtract(line.get(COILS - 1)).normalize().scale(11)).add(0, 12, 0);
        Vec3 last = head.subtract(look.scale(17)).add(0, 7, 0);
        for (int i = 1; i <= NECK; i++) {
            double t = i / (double) NECK;
            Vec3 a = from.lerp(first, t).lerp(first.lerp(last, t), t);
            Vec3 b = first.lerp(last, t).lerp(last.lerp(head, t), t);
            line.add(a.lerp(b, t));
        }
        for (int i = 1; i < line.size(); i++) {
            float thick = Math.min(1, 0.45f + 0.09f * i) * (1 + 0.03f * Mth.sin(age * 0.1f - i * 0.5f));
            link(i == 1 ? "ice_tip" : "ice_coil", line.get(i), line.get(i).subtract(line.get(i - 1)), thick, i == 1 ? 1 : 1.12f);
        }
        pose.pushPose();
        pose.translate(head.x, head.y, head.z);
        towards(look);
        pose.scale(HEAD_SIZE, HEAD_SIZE, HEAD_SIZE);
        float open = Math.max(Math.max(0.3f + 0.3f * how.rises, how.breathes), Mth.sin(how.bites * Mth.PI));
        turnX(-12 * open);
        part("ice_head", 0, 0, 0);
        pose.translate(0, -2, 3);
        turnX(4 + 44 * open);
        part("ice_jaw", 0, 0, 0);
        pose.popPose();
        return head.add(look.scale(18));
    }

    /** Turns what looks at z this way. */
    private void towards(Vec3 way) {
        Vec3 to = way.normalize();
        turnY((float) (Mth.atan2(to.x, to.z) * Mth.RAD_TO_DEG));
        turnX((float) (-Math.asin(Mth.clamp(to.y, -1, 1)) * Mth.RAD_TO_DEG));
    }

    /** From there back to the link before it. */
    private void link(String part, Vec3 at, Vec3 way, float thick, float over) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        towards(way);
        pose.scale(thick, thick, (float) way.length() / LINK_LONG * over);
        part(part, 0, 0, 0);
        pose.popPose();
    }

    /** Ice out of the ground, from 0 to 1. */
    void spire(float grown, float turn, float tilt, float size) {
        pose.pushPose();
        turnY(turn);
        turnX(tilt);
        pose.translate(0, -2.6f * size * (1 - grown), 0);
        float pixel = PIXEL * 1.25f * size;
        pose.scale(pixel, pixel, pixel);
        part("ice_spire", 0, 0, 0);
        pose.popPose();
    }
}
