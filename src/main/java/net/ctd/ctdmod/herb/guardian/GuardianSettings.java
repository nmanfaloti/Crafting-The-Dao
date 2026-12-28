package net.ctd.ctdmod.herb.guardian;

import net.ctd.ctdmod.herb.HerbStage;

/** Numbers of the guardians; those in lists go from a young to an ancestral herb. */
public final class GuardianSettings {
    private static final double[] HEALTH = {40, 70, 140};
    private static final double[] DAMAGE = {5, 7, 11};

    /** How close to its herb it lets a player come, and one who sneaks. */
    public static final double NOTICES = 7;
    static final double NOTICES_SNEAKING = 2.5;
    /** How far it walks around its herb, and how far it chases from it. */
    static final int ROAMS = 6;
    static final double CHASES = 28;
    /** From how far it sees its herb stolen, and how long it hunts the thief wherever they go. */
    static final double SEES_THEFT = 24;
    public static final int RAGE = 600;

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
