package net.ctd.ctdmod.herb.guardian;

import net.ctd.ctdmod.herb.HerbStage;

/** Numbers of the guardians; those in lists go from a young to an ancestral herb. */
public final class GuardianSettings {
    private static final double[] HEALTH = {40, 70, 140};
    private static final double[] DAMAGE = {5, 7, 11};

    /** How close to its herb it lets a player come, and one who sneaks. */
    static final double NOTICES = 7;
    static final double NOTICES_SNEAKING = 2.5;
    /** How far it walks around its herb, and how far it chases from it. */
    static final int ROAMS = 6;
    static final double CHASES = 28;
    /** From how far it sees its herb stolen, and how long it hunts the thief wherever they go. */
    static final double SEES_THEFT = 24;
    static final int RAGE = 600;

    /** The great blow: ticks before the first in a fight, at least between two, and to gather its strength. */
    static final int POWER_FIRST = 40;
    static final int POWER_EVERY = 140;
    public static final int GATHERS = 24;

    public static final double LEAP_RADIUS = 3;
    public static final int LEAP_TICKS = 10;
    static final double LEAP_HEIGHT = 3.5;
    public static final double BREATH_REACH = 8;
    /** Cosine of the half of its angle. */
    public static final double BREATH_NARROW = 0.9;
    public static final double HOWL_REACH = 7;
    /** One whose feet are higher than this is above the wave. */
    static final double HOWL_HEIGHT = 0.5;
    static final int BOLTS = 3;
    static final int BOLT_EVERY = 12;
    public static final double BOLT_RADIUS = 1.8;
    public static final double ROAR_REACH = 10;
    static final double ROAR_WIDTH = 0.9;
    /** Between two furrows, in radians. */
    public static final float ROAR_SPREAD = 0.42f;

    static final float HEALS = 2;
    static final float STUN_CHANCE = 0.25f;
    static final int STUN_TICKS = 25;
    static final int COLD_TICKS = 100;
    static final int FIRE_SECONDS = 4;

    private GuardianSettings() {
    }

    private static int rank(HerbStage stage) {
        return Math.max(0, stage.ordinal() - 1);
    }

    static double health(HerbStage stage) {
        return HEALTH[rank(stage)];
    }

    static double damage(HerbStage stage) {
        return DAMAGE[rank(stage)];
    }
}
