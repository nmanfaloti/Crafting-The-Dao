package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.ctd.ctdmod.client.creature.PartPainter;
import net.ctd.ctdmod.season.beast.TigerSettings;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Puts together the White Tiger made by {@code tools/models3d/white_tiger.py}, and makes it walk, run and leap. */
public final class TigerPainter extends PartPainter {
    public static final List<String> PARTS = List.of("white_chest", "white_rump", "white_head", "white_jaw", "white_arm", "white_forearm", "white_thigh", "white_shank",
            "white_tail", "white_tuft", "white_mail_chest", "white_mail_rump", "white_mask", "white_guard", "white_blade");

    /** Pixels of the tiger: the bones of its legs, and how low they start under its back. */
    private static final int ARM = 14;
    private static final int FOREARM = 20;
    private static final int UNDER = 4;
    /** Its head is modelled larger than it is, for its face to have more pixels. */
    private static final float HEAD_SIZE = 0.82f;
    private static final int TAIL = 7;

    /**
     * How it holds itself; all go from 0 to 1 but where it says so.
     *
     * @param yaw    where its body looks, in degrees
     * @param pitch  how much its head looks down, in degrees
     * @param climbs how much its body goes up or down, in degrees
     * @param stride where it is in its stride, in radians
     * @param runs   how fast it goes
     * @param crouch how low it is
     * @param bows   its chest and head low before someone
     * @param leaps  stretched in the air
     * @param lies   fallen
     * @param raised its paw is up for a blow, then goes below 0 as it falls
     * @param roars  how far its jaws are open
     * @param bare   how far the plates of its armour flew away, 1 when there are none
     */
    record Stance(float yaw, float pitch, float climbs, float stride, float runs, float crouch, float bows, float leaps, float lies, float raised, float roars, float bare) {
    }

    /** @param pose at the middle of its feet */
    public TigerPainter(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        super(DragonPainter.FOLDER, pose, buffers, light, overlay);
    }

    /** White fur, hardly darker from below. */
    @Override
    protected float ownLight() {
        return 0.3f;
    }

    /** @return its two eyes, in the space the pose started from */
    Vector3f[] tiger(Stance how, float age) {
        Vector3f[] eyes = new Vector3f[2];
        float breath = Mth.sin(age * 0.06f);
        float low = Math.min(1.25f, Math.max(how.crouch, 0.12f * (1 - how.leaps)) + 1.25f * how.lies + 0.9f * how.bows);
        float folds = 48 * low;
        float tall = UNDER + (ARM + FOREARM) * Mth.cos(folds * Mth.DEG_TO_RAD) + 1;
        float gallop = Mth.clamp((how.runs - 0.45f) / 0.4f, 0, 1);
        float bend = 9 * gallop * Mth.sin(how.stride);                                        // its back works when it runs
        pose.pushPose();
        turnY(-how.yaw);
        turnX(how.climbs);
        pose.scale(PIXEL * TigerSettings.SCALE, PIXEL * TigerSettings.SCALE, PIXEL * TigerSettings.SCALE);
        pose.translate(0, tall + 2.4f * gallop * Mth.cos(how.stride) + 0.7f * how.runs * Math.abs(Mth.sin(how.stride)), 0);
        pose.mulPose(Axis.ZP.rotationDegrees(16 * how.lies + 2.5f * how.runs * Mth.sin(how.stride)));

        pose.pushPose();
        turnX(-bend + 7 * how.crouch + 20 * how.bows - 9 * Math.max(0, how.raised) - 3 * how.roars * (1 - how.leaps));
        pose.pushPose();
        pose.scale(1 + 0.012f * breath, 1 + 0.012f * breath, 1);
        part("white_chest", 0, 0, 0);
        mail("white_mail_chest", how.bare, 0, 1);
        pose.popPose();
        head(how, age, breath, eyes);
        for (int side = -1; side <= 1; side += 2) {
            foreleg(side, how, folds, gallop);
        }
        pose.popPose();

        pose.pushPose();
        turnX(bend - 9 * how.crouch * (1 - how.lies));
        part("white_rump", 0, 0, 0);
        mail("white_mail_rump", how.bare, 0, 1);
        for (int side = -1; side <= 1; side += 2) {
            hindleg(side, how, folds, gallop);
        }
        tail(how, age);
        pose.popPose();
        pose.popPose();
        return eyes;
    }

    /** A plate that flies away as it breaks. */
    private void mail(String part, float bare, float aside, float up) {
        if (bare >= 1) {
            return;
        }
        pose.pushPose();
        if (bare > 0) {
            pose.translate(aside * 26 * bare, up * (34 * bare - 40 * bare * bare), 0);
            pose.mulPose(Axis.ZP.rotationDegrees(-aside * 150 * bare));
            turnX(70 * bare * up);
            pose.scale(1 - bare, 1 - bare, 1 - bare);
        }
        part(part, 0, 0, 0);
        pose.popPose();
    }

    private void head(Stance how, float age, float breath, Vector3f[] eyes) {
        pose.pushPose();
        float hunts = (1 - how.bows) * (1 - how.lies) * (1 - how.leaps);                    // its head hangs a little under its shoulders
        pose.translate(0, 9 - 4 * hunts, 37 + 1.5f * how.roars);
        float nod = how.pitch - how.climbs + 1.5f * breath + 5 * how.runs * Mth.sin(how.stride + 0.6f);
        turnX(Mth.lerp(how.lies, Mth.lerp(how.bows, nod, -10) - 7 * how.crouch, 26) - 9 * how.roars);
        pose.mulPose(Axis.ZP.rotationDegrees(-10 * how.lies));
        pose.scale(HEAD_SIZE, HEAD_SIZE, HEAD_SIZE);
        part("white_head", 0, 0, 0);
        mail("white_mask", how.bare, 0.4f, 1.3f);
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * 7, 3.5, 14);
            eyes[side < 0 ? 0 : 1] = pose.last().pose().transformPosition(new Vector3f());
            pose.popPose();
        }
        pose.translate(0, -7, 5);
        turnX(4 + 7 * (1 - how.bows) + 2 * Mth.sin(age * 0.05f) + 34 * how.roars);
        part("white_jaw", 0, 0, 0);
        pose.popPose();
    }

    /** Where a paw is in its stride: how far ahead, from -1 to 1, then how much it is lifted. */
    private static float ahead(float stride) {
        return Mth.sin(stride);
    }

    private static float lifted(float stride) {
        return Math.max(0, Mth.cos(stride));
    }

    private void foreleg(int side, Stance how, float folds, float gallop) {
        float at = how.stride + (side < 0 ? 0 : Mth.lerp(gallop, Mth.PI, 0.5f));
        float swing = Mth.lerp(gallop, 26, 46) * Math.min(1, how.runs * 1.8f);
        float shoulder = folds - swing * ahead(at);
        float elbow = -2 * folds + 1.5f * swing * lifted(at);
        shoulder = Mth.lerp(how.bows, shoulder, -74);                                          // its forelegs flat ahead of it
        elbow = Mth.lerp(how.bows, elbow, -8);
        shoulder = Mth.lerp(how.leaps, shoulder, -78 + 8 * side);
        elbow = Mth.lerp(how.leaps, elbow, 12);
        if (side > 0 && how.raised != 0) {                                                    // up beside its head, then down across
            float up = Math.max(0, how.raised);
            shoulder = Mth.lerp(Math.abs(how.raised), shoulder, up > 0 ? -118 : -28);
            elbow = Mth.lerp(Math.abs(how.raised), elbow, up > 0 ? 30 : -6);
        }
        pose.pushPose();
        pose.translate(side * 7, -UNDER, 18);
        pose.pushPose();
        turnX(shoulder * 0.35f);
        pose.scale(side, 1, 1);
        mail("white_guard", how.bare, 1.2f, 0.8f);
        pose.popPose();
        turnX(shoulder);
        pose.scale(side, 1, 1);
        part("white_arm", 0, 0, 0);
        pose.translate(0, -ARM, -3);
        turnX(elbow);
        part("white_forearm", 0, 0, 0);
        pose.popPose();
    }

    private void hindleg(int side, Stance how, float folds, float gallop) {
        float at = how.stride + Mth.lerp(gallop, side < 0 ? Mth.PI : 0, Mth.PI + (side < 0 ? 0 : 0.4f));
        float swing = Mth.lerp(gallop, 24, 48) * Math.min(1, how.runs * 1.8f);
        float hip = -folds - swing * ahead(at);
        float knee = 2 * folds + 1.3f * swing * lifted(at);
        hip = Mth.lerp(how.leaps, hip, 62 + 8 * side);
        knee = Mth.lerp(how.leaps, knee, 22);
        pose.pushPose();
        pose.translate(side * 6, -UNDER, -20);
        turnX(hip);
        pose.scale(side, 1, 1);
        part("white_thigh", 0, 0, 0);
        pose.translate(0, -12, 4);
        turnX(knee);
        part("white_shank", 0, 0, 0);
        pose.popPose();
    }

    private void tail(Stance how, float age) {
        pose.pushPose();
        pose.translate(0, 6, -31);
        turnX(Mth.lerp(how.runs, -46, -12) - 20 * how.lies + 30 * how.leaps);
        for (int i = 0; i < TAIL; i++) {
            turnX(Mth.lerp(how.runs, i < 2 ? 2 : 17, 5) - (how.crouch > 0.3f ? 4 : 0));
            turnY((5 + 9 * how.crouch) * Mth.sin(age * (0.06f + 0.10f * how.crouch) - i * 0.6f));
            part("white_tail", 0, 0, 0);
            pose.translate(0, 0, -7.6f);
        }
        part("white_tuft", 0, 0, 0);
        pose.popPose();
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
