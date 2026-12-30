package net.ctd.ctdmod.client.creature;

import java.util.Arrays;
import net.ctd.ctdmod.herb.guardian.HerbGuardian;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** What is kept of a guardian from one image to the next, for it never to change at once. */
final class BeastMotion {
    /** Ticks it takes to lie down or to rise, and to give a blow. */
    private static final float LIES_DOWN = 26;
    private static final float BLOW = 13;
    private static final float DYING = 20;
    private static final float HEAD_TURNS = 60;
    private static final int PIXELS = 16;

    private final BeastPose pose = new BeastPose();
    /** The way its body looked, from the last place of its trail to the oldest. */
    private final float[] trail = new float[BeastPose.TRAIL];
    private float seen = Float.NaN;
    private float speed;
    private float trot;
    private float gallop;
    private float phase;
    private float lying;
    private float blow = 1;
    private float swung;
    private float body;
    private float head;

    /** @param hip how high its legs turn, in blocks, and {@code size} how large it is */
    BeastPose now(HerbGuardian guardian, float partialTick, float hip, float size) {
        float now = guardian.tickCount + partialTick;
        float yaw = Mth.rotLerp(partialTick, guardian.yBodyRotO, guardian.yBodyRot);
        boolean isNew = Float.isNaN(seen);
        float passed = isNew ? 0 : Mth.clamp(now - seen, 0, 4);
        seen = now;
        if (isNew) {
            body = yaw;
            head = guardian.yHeadRot;
            lying = guardian.isLying() ? 1 : 0;
            Arrays.fill(trail, yaw);
        }
        Vec3 moved = guardian.position().subtract(guardian.xo, guardian.yo, guardian.zo);
        float far = guardian.isPassenger() ? 0 : (float) moved.horizontalDistance();
        float quick = 1 - (float) Math.pow(0.65, passed);
        float slow = 1 - (float) Math.pow(0.84, passed);

        speed += (far - speed) * quick;
        trot += (Gait.trots(speed, hip) - trot) * slow;
        gallop += (Gait.gallops(speed, hip) - gallop) * slow;
        float stride = Gait.stride(speed, hip);
        phase = (phase + passed * far / stride) % 4096;
        pose.gait = new Gait(phase, Gait.moves(speed), trot, gallop, stride * PIXELS / size);
        follow(yaw, passed * far * PIXELS / size, passed);

        float turned = passed <= 0 ? 0 : Mth.wrapDegrees(yaw - body) / passed;
        body = yaw;
        if (passed > 0) {
            pose.bend += (Mth.clamp(turned * 1.6f, -14, 14) - pose.bend) * slow;
        }
        float looks = Mth.rotLerp(partialTick, guardian.yHeadRotO, guardian.yHeadRot);
        head += Mth.wrapDegrees(looks - head) * quick;
        pose.turn = -Mth.clamp(Mth.wrapDegrees(head - yaw), -HEAD_TURNS, HEAD_TURNS);
        pose.nod += (Mth.lerp(partialTick, guardian.xRotO, guardian.getXRot()) - pose.nod) * quick;

        float dying = guardian.deathTime > 0 ? Math.min(1, (guardian.deathTime + partialTick) / DYING) : 0;
        lying = Mth.approach(lying, guardian.isLying() ? 1 : 0, passed / LIES_DOWN);
        pose.lying = Math.max(lying, Math.min(1, dying * 2.4f));
        pose.dead = dying;
        pose.hurt = guardian.hurtTime <= 0 || dying > 0 ? 0 : Mth.sin(Mth.PI * Mth.clamp((guardian.hurtTime - partialTick) / Math.max(1, guardian.hurtDuration), 0, 1));

        float drawn = guardian.drawnBack(partialTick);
        pose.gathers = Math.max(0, drawn);
        pose.gives = Math.max(0, -drawn);
        boolean isInAir = !guardian.onGround() && !guardian.isInWater() && dying == 0 && Math.abs(moved.y) > 0.02;
        pose.air += ((isInAir ? 1 : 0) - pose.air) * quick;
        float falls = isInAir ? (float) (-Mth.atan2(moved.y, Math.max(0.12, far)) * Mth.RAD_TO_DEG) : 0;
        pose.falls += (Mth.clamp(falls, -45, 40) - pose.falls) * quick;

        float swing = guardian.getAttackAnim(partialTick);
        if (swing > 0 && (swung <= 0 || swing < swung - 0.3f)) {
            blow = 0;
            pose.paw = -pose.paw;
        }
        swung = swing;
        blow = Math.min(1, blow + passed / BLOW);
        pose.blow = blow < 1 ? blow : 0;
        pose.isAngry = guardian.isAggressive() || pose.gathers > 0 || pose.gives > 0;
        pose.age = now;
        pose.seed = guardian.getId() % 997;
        return pose;
    }

    /** Keeps the way it went; when it stays there, its body gets straight again little by little. */
    private void follow(float yaw, float far, float passed) {
        int steps = Mth.floor((pose.went % BeastPose.TRAIL_STEP + far) / BeastPose.TRAIL_STEP);
        pose.went = (pose.went + far) % (BeastPose.TRAIL_STEP * 65536);
        for (int i = 0; i < Math.min(steps, trail.length); i++) {
            System.arraycopy(trail, 0, trail, 1, trail.length - 1);
            trail[0] = yaw;
        }
        float eases = 1 - (float) Math.pow(0.985, passed);
        float before = yaw;
        for (int i = 0; i < trail.length; i++) {
            float apart = Mth.wrapDegrees(trail[i] - before);
            apart = Mth.clamp(apart, -20, 20) * (1 - eases);
            trail[i] = before + apart;
            before = trail[i];
            pose.trail[i] = -(trail[i] - yaw);
        }
    }
}
