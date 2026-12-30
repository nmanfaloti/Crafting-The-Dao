package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.ctd.ctdmod.client.creature.PartPainter;
import net.ctd.ctdmod.season.beast.DragonSettings;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Puts together the Azure Dragon made by {@code tools/models3d/azure_dragon.py}, along the places of its body. */
public final class DragonPainter extends PartPainter {
    public static final String FOLDER = "beast";
    public static final List<String> PARTS = List.of("azure_head", "azure_jaw", "azure_ring", "azure_bloom", "azure_tail", "azure_leg", "azure_whisker",
            "azure_root", "azure_bud");

    private static final int FRONT_LEGS = 6;
    private static final int HIND_LEGS = 19;
    private static final int BLOOMS = 4;
    private static final int WHISKER = 8;
    /** Larger than the body behind it. */
    private static final float HEAD_SIZE = 1.3f;
    private static final double TOO_CLOSE = 2.4;
    /** A hair, for links that touch not to flicker. */
    private static final float APART = 0.012f;

    /** @param pose at the place the others are counted from */
    public DragonPainter(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        super(FOLDER, pose, buffers, light, overlay);
    }

    /**
     * @param head  the middle of its head
     * @param look  where it looks
     * @param body  the links of its body, then two more places behind them
     * @param open  how far its jaws are open, from 0 to 1
     * @param age   its time, in ticks
     * @param swims how far its waves went down its body, in radians: more when it is fast
     * @param fast  how fast it goes, from 0 to 1
     * @param eye   where it is seen from: the links around it are not drawn, for the view not to be inside them
     */
    void dragon(Vec3 head, Vec3 look, List<Vec3> body, float open, float age, float swims, float fast, Vec3 eye) {
        at(head, look, HEAD_SIZE);
        turnY(4 * Mth.sin(swims + 0.9f));                                                     // it leads the wave that runs down its body
        pose.mulPose(Axis.ZP.rotationDegrees(3 * Mth.sin(swims + 0.2f)));
        pose.scale(1, 1, HEAD_SIZE);
        part("azure_head", 0, 0, 0);
        pose.pushPose();
        pose.translate(0, -3, 3);
        turnX(15 + 3 * Mth.sin(age * 0.07f) + 22 * open);
        part("azure_jaw", 0, 0, 0);
        pose.popPose();
        for (int side = -1; side <= 1; side += 2) {
            whisker(side, age, fast);
        }
        pose.popPose();

        Vec3 before = head;
        for (int i = 0; i < DragonSettings.RINGS; i++) {
            Vec3 here = waved(body, i, swims);
            Vec3 next = waved(body, i + 1, swims);
            if (here.distanceTo(eye) < TOO_CLOSE) {
                before = here;
                continue;
            }
            at(here, before.subtract(next), thick(i) * (1 + i % 2 * APART));
            part(i == DragonSettings.RINGS - 1 ? "azure_tail" : i % BLOOMS == 2 ? "azure_bloom" : "azure_ring", 0, 0, 0);
            pose.popPose();
            if (i == FRONT_LEGS || i == HIND_LEGS) {
                for (int side = -1; side <= 1; side += 2) {
                    at(here, before.subtract(next), 1);
                    pose.translate(side * 6.5f, -3, 0);
                    // Its legs lie along its body when it is fast; slowly, they step on the air, two by two across
                    float steps = Mth.sin(swims * 0.8f + (side > 0 == (i == FRONT_LEGS) ? 0 : Mth.PI));
                    pose.mulPose(Axis.ZP.rotationDegrees(side * (24 - 10 * fast)));
                    turnX(Mth.lerp(fast, 34, 72) + Mth.lerp(fast, 24, 5) * steps);
                    part("azure_leg", 0, 0, 0);
                    pose.popPose();
                }
            }
            before = here;
        }
    }

    /** Thin behind its head, then strong, then thinner and thinner. */
    private static float thick(int link) {
        float part = link / (float) (DragonSettings.RINGS - 1);
        return part < 0.25f ? Mth.lerp(part / 0.25f, 0.86f, 1.08f) : Mth.lerp((part - 0.25f) / 0.75f, 1.08f, 0.5f);
    }

    /** It swims as an eel does: the waves run from its neck to its tail, wider and wider, even when its head is still. */
    private static Vec3 waved(List<Vec3> body, int link, float swims) {
        Vec3 here = body.get(link);
        Vec3 along = body.get(Math.max(0, link - 1)).subtract(body.get(link + 1));
        Vec3 aside = along.cross(new Vec3(0, 1, 0));
        double much = Math.min(1, link / 7.0) * (0.6 + 0.9 * link / DragonSettings.RINGS);
        double wave = Math.sin(swims - link * 0.42) * much;
        aside = aside.lengthSqr() < 1.0e-4 ? Vec3.ZERO : aside.normalize().scale(1.1 * wave);
        return here.add(aside).add(0, 0.5 * Math.sin(swims * 0.78 - link * 0.33) * much, 0);
    }

    /** Goes there, towards {@code look}, in pixels of the dragon. */
    private void at(Vec3 place, Vec3 look, float thick) {
        Vec3 way = look.normalize();
        pose.pushPose();
        pose.translate(place.x, place.y, place.z);
        turnY((float) (Mth.atan2(way.x, way.z) * Mth.RAD_TO_DEG));
        turnX((float) -(Math.asin(Mth.clamp(way.y, -1, 1)) * Mth.RAD_TO_DEG));
        float pixel = PIXEL * DragonSettings.SCALE;
        pose.scale(pixel * thick, pixel * thick, pixel);
    }

    private void whisker(int side, float age, float fast) {
        pose.pushPose();
        pose.translate(side * 3.6f, 1.5f, 23);
        turnY(-side * Mth.lerp(fast, 105, 62));                                                 // they stream behind it
        turnX(-14);
        for (int i = 0; i < WHISKER; i++) {
            part("azure_whisker", 0, 0, 0);
            pose.translate(0, 0, -5.6f);
            turnY(side * (Mth.lerp(fast, 13, 7) + 5 * Mth.sin(age * 0.08f - i * 0.8f)));
            turnX(5 * Mth.sin(age * 0.1f - i * 0.7f + side));
        }
        pose.popPose();
    }

    /** Roots out of the ground, from 0 under it to 1. */
    void root(float out, float turn) {
        pose.pushPose();
        pose.scale(PIXEL * 1.5f, PIXEL * 1.5f, PIXEL * 1.5f);
        turnY(turn);
        part("azure_root", 0, -44 * (1 - out), 0);
        pose.popPose();
    }

    void bud(float grown, float turn) {
        pose.pushPose();
        float size = PIXEL * 1.35f * grown;
        pose.scale(size, size, size);
        turnY(turn);
        part("azure_bud", 0, 0, 0);
        pose.popPose();
    }
}
