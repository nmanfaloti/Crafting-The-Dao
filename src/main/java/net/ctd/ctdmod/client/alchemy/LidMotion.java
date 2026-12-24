package net.ctd.ctdmod.client.alchemy;

import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.ctd.ctdmod.alchemy.CauldronTier;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The lid of a cauldron on its way between the pot and the place where it leans: it rises, swings over and comes down. */
public final class LidMotion {
    /** Ticks from one place to the other. */
    private static final float DURATION = AlchemyCauldronEntity.LID_TIME;
    /** How high it rises over both places. */
    private static final double LIFT = 1.1;

    private static final Map<AlchemyCauldronEntity, LidMotion> MOTIONS = new WeakHashMap<>();

    /** 0 on the pot, 1 set aside. */
    private float open;
    private double movedAt;

    private LidMotion(boolean closed, double now) {
        this.open = closed ? 0 : 1;
        this.movedAt = now;
    }

    /** Places the pose where the lid of this cauldron is now. */
    public static void place(AlchemyCauldronEntity cauldron, CauldronTier.Lid lid, float rattle, float partialTick, PoseStack pose) {
        double now = cauldron.getLevel().getGameTime() + partialTick;
        LidMotion motion = MOTIONS.computeIfAbsent(cauldron, key -> new LidMotion(cauldron.isLidClosed(), now));
        motion.advance(cauldron, now);

        float t = motion.open * motion.open * (3 - 2 * motion.open);
        Vec3 from = lid.closed();
        Vec3 to = lid.open();
        double top = Math.max(from.y, to.y) + LIFT;
        // a curve that leaves upwards and arrives downwards
        Vec3 at = bezier(t, from, new Vec3(from.x, top, from.z), new Vec3(to.x, top, to.z), to);
        double shiver = rattle * (1 - t);
        double beat = now * 2.9;
        pose.translate(at.x + shiver * Math.sin(beat * 1.3), at.y + shiver * Math.abs(Math.sin(beat)), at.z + shiver * Math.cos(beat * 1.1));
        pose.mulPose(Axis.XP.rotationDegrees(lid.tilt() * Mth.clamp((t - 0.35f) / 0.6f, 0, 1) + (float) (shiver * 60 * Math.sin(beat * 0.9))));
        pose.mulPose(Axis.ZP.rotationDegrees((float) (shiver * 60 * Math.cos(beat * 0.7))));
    }

    private void advance(AlchemyCauldronEntity cauldron, double now) {
        float target = cauldron.isLidClosed() ? 0 : 1;
        float before = open;
        double elapsed = Mth.clamp(now - movedAt, 0, DURATION);
        movedAt = now;
        open = Mth.approach(open, target, (float) (elapsed / DURATION));
        if (open != before) {
            Vec3 at = cauldron.getBlockPos().getCenter();
            if (before == 0 || before == 1) {
                WorldEffects.sound(at, SoundEvents.COPPER_TRAPDOOR_OPEN, 0.7f, 0.6f);
            }
            if (open == 0) {
                WorldEffects.sound(at, SoundEvents.ANVIL_LAND, 0.25f, 1.3f);
            } else if (open == 1) {
                WorldEffects.sound(at, SoundEvents.COPPER_PLACE, 0.8f, 0.6f);
            }
        }
    }

    private static Vec3 bezier(double t, Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
        double s = 1 - t;
        return a.scale(s * s * s).add(b.scale(3 * s * s * t)).add(c.scale(3 * s * t * t)).add(d.scale(t * t * t));
    }
}
