package net.ctd.ctdmod.client.render.formation.puppet;

import net.minecraft.util.Mth;

/**
 * How the parts of a puppet are turned, in degrees. A lean goes forwards when it is positive, and a turn goes to its
 * left. The limbs swing around their joint: a positive lean takes them backwards.
 */
record PuppetPose(float waistLean, float waistTurn, float headLean, float headTurn, float rightArmLean,
        float rightArmTurn, float leftArmLean, float leftArmTurn, float halberdLean, float halberdTurn,
        float rightLegLean, float leftLegLean) {
    static final PuppetPose IDLE = new PuppetPose(0, 0, 0, 0, 0, 0, 4, 0, 0, 0, 0, 0);
    private static final PuppetPose BOWED = new PuppetPose(0, 0, 12, 0, 0, 0, 0, 0, 0, 0, 0, 0);
    /** A way to hit: just before it hurts, and when it does. */
    record Blow(PuppetPose raised, PuppetPose struck) {
    }

    /** With the weapon, and the one of a giant: both fists on the ground. */
    static final Blow CUT = new Blow(new PuppetPose(-6, -24, 0, 16, -130, 0, -95, 26, -25, 0, -12, 14),
            new PuppetPose(10, 28, 0, -18, -88, -16, -70, 26, 72, 22, 24, -26));
    static final Blow SLAM = new Blow(new PuppetPose(-14, 0, 6, 0, -165, 8, -165, -8, 0, 0, -10, 12),
            new PuppetPose(40, 0, -30, 0, -62, 6, -62, -6, 0, 0, 22, -24));
    /** Share of the time before the hit when the weapon is the highest. */
    private static final float RAISED_AT = 0.6f;

    // Of a walk
    private static final float STRIDE = 0.6f;
    private static final float LEGS = 38;
    private static final float ARM = 28;
    private static final float ARMED_ARM = 12;
    private static final float WAIST = 5;
    private static final float WEAPON_LEAN = 8;

    /**
     * @param distance walked so far
     * @param speed    from 0 to 1
     */
    static PuppetPose walking(float distance, float speed) {
        float swing = Mth.sin(distance * STRIDE) * speed;
        return new PuppetPose(0, WAIST * swing, 0, 0, ARMED_ARM * swing, 0, IDLE.leftArmLean - ARM * swing, 0,
                -WEAPON_LEAN * speed, 0, -LEGS * swing, LEGS * swing);
    }

    /** Coming out of the ground: from 0 to 1. */
    static PuppetPose rising(float progress) {
        return BOWED.towards(IDLE, progress);
    }

    /**
     * This pose during a hit.
     *
     * @param blow   the way it hits
     * @param time   since it began
     * @param impact when it hurts
     * @param end    when it is over
     */
    PuppetPose hitting(Blow blow, float time, float impact, float end) {
        float raised = impact * RAISED_AT;
        if (time < raised) {
            return towards(blow.raised, time / raised);
        }
        if (time < impact) {
            return blow.raised.towards(blow.struck, (time - raised) / (impact - raised));
        }
        return blow.struck.towards(this, Mth.clamp((time - impact) / (end - impact), 0, 1));
    }

    PuppetPose towards(PuppetPose other, float progress) {
        float t = Mth.sin(progress * Mth.HALF_PI);
        return new PuppetPose(Mth.lerp(t, waistLean, other.waistLean), Mth.lerp(t, waistTurn, other.waistTurn),
                Mth.lerp(t, headLean, other.headLean), Mth.lerp(t, headTurn, other.headTurn),
                Mth.lerp(t, rightArmLean, other.rightArmLean), Mth.lerp(t, rightArmTurn, other.rightArmTurn),
                Mth.lerp(t, leftArmLean, other.leftArmLean), Mth.lerp(t, leftArmTurn, other.leftArmTurn),
                Mth.lerp(t, halberdLean, other.halberdLean), Mth.lerp(t, halberdTurn, other.halberdTurn),
                Mth.lerp(t, rightLegLean, other.rightLegLean), Mth.lerp(t, leftLegLean, other.leftLegLean));
    }

    /** The same, looking somewhere else. */
    PuppetPose looking(float down, float left) {
        return new PuppetPose(waistLean, waistTurn, headLean + down, headTurn + left, rightArmLean, rightArmTurn,
                leftArmLean, leftArmTurn, halberdLean, halberdTurn, rightLegLean, leftLegLean);
    }
}
