package net.ctd.ctdmod.combat;

import org.jetbrains.annotations.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Someone who went up after their target, until they are on the ground again. */
public final class Flight {
    /** Ticks before the ground counts: they are only just leaving it. */
    private static final int LEAVES = 4;
    private static final double UP = 0.78;
    /** How much of the gap to their target they cross at each blow, and how fast at most. */
    private static final double CLOSES = 0.15;
    private static final double FASTEST = 0.45;
    /** A blow up there holds them for an instant; the last one throws them down. */
    static final double HOVER = 0.26;
    static final double PLUNGE = -1.5;

    /** How high above the ground they meet, in blocks, and what the air takes from a rise each tick. */
    private static final double MEETS = 2.8;
    private static final double GRAVITY = 0.08;

    private int age;
    private int leaves;
    private int blows;
    private boolean on;
    /** Whom they threw up there. Only the server knows. */
    @Nullable
    private LivingEntity target;

    public boolean isOn() {
        return on;
    }

    /** Someone is on their way up. */
    void aim(LivingEntity thrown) {
        target = thrown;
    }

    /** Whom they went up there for, on the server only. */
    @Nullable
    public LivingEntity target() {
        return on && target != null && target.isAlive() ? target : null;
    }

    /** @param late ticks before what their client does is seen here */
    void start(int late) {
        on = true;
        age = 0;
        blows = 0;
        leaves = LEAVES + 2 * late;
    }

    void stop() {
        on = false;
        target = null;
    }

    /** Whoever was thrown waits for them up there: neither already down nor out of reach. */
    void hold(LivingEntity body) {
        if (target != null && target.isAlive()) {
            double left = Math.max(0, body.getY() + MEETS - target.getY());
            Aftermath.fling(target, new Vec3(0, Math.sqrt(2 * GRAVITY * left), 0));
        }
    }

    void tick(LivingEntity body) {
        if (on) {
            body.resetFallDistance();
            if (++age > leaves && body.onGround()) {
                stop();
            }
        }
    }

    /** The next light blow up there, from 0. */
    int next() {
        return blows++;
    }

    int blows() {
        return blows;
    }

    static Vec3 leap(Vec3 ahead, double gap) {
        return towards(ahead, gap).add(0, UP, 0);
    }

    static Vec3 blow(Vec3 ahead, double gap, boolean down) {
        return towards(ahead, gap).add(0, down ? PLUNGE : HOVER, 0);
    }

    private static Vec3 towards(Vec3 ahead, double gap) {
        return ahead.scale(Mth.clamp(gap * CLOSES, 0, FASTEST));
    }
}
