package net.ctd.ctdmod.alchemy.alchemist;

/** The numbers of the alchemist levels. */
public final class AlchemistSettings {
    public static final int MAX_LEVEL = 20;
    /** Levels needed for each recipe rank, from the first. */
    static final int[] RANK_LEVELS = {1, 6, 11, 16};
    /** Levels from which one more pill can be drawn at the Opening. */
    static final int[] PILL_LEVELS = {8, 15};
    /** Each level after the first: how much wider the green zone is, and how much less toxic the pills are. */
    static final float GREEN_ZONE_PER_LEVEL = 0.01f;
    static final int PURITY_PER_LEVEL = 1;

    /** Experience of a refining, for each rank of the recipe. */
    static final int XP_PER_RANK = 10;
    /** Share of the experience of a Mortal pill that a failure gives. */
    static final float FAILURE_SHARE = 0.25f;
    /** Bonus for each cultivation realm after the first. */
    static final float REALM_BONUS = 0.02f;
    /** Experience to go from level n to the next one: {@code BASE * n ^ CURVE}. */
    static final double LEVEL_BASE = 100;
    static final double LEVEL_CURVE = 1.5;

    private AlchemistSettings() {
    }

    /** Experience a refining gives, before any bonus. */
    public static int xpOf(int rank, int grade) {
        return grade > 0 ? XP_PER_RANK * rank * (1 + grade) : Math.round(xpOf(rank, 1) * FAILURE_SHARE);
    }
}
