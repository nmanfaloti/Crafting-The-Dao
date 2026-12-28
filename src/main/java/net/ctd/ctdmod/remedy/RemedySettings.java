package net.ctd.ctdmod.remedy;

/** Numbers of the remedies. Those in a row are for a Young, a Mature and an Ancestral herb. */
public final class RemedySettings {
    private static final int SECOND = 20;
    private static final int MINUTE = 60 * SECOND;

    /** How long an herb hangs before it is dry. */
    public static final int DRYING = 3 * MINUTE;
    /** Turns of the pestle until an herb is powder, and the least time between two. */
    public static final int GRINDS = 4;
    static final int GRIND_TICKS = 6;
    /** How many poultices an herb makes; it makes a single infusion. */
    static final int POULTICES = 2;

    static final int DRINK_TICKS = 32;
    static final int LAY_TICKS = 20;
    static final int INFUSION_COOLDOWN = 20 * SECOND;
    static final int POULTICE_COOLDOWN = 8 * SECOND;

    // INFUSIONS

    /** Percent of the whole reserve of Qi. */
    static final int[] RESERVE = {15, 30, 60};
    /** Percent more Qi from meditation. */
    static final int[] ACCUMULATION = {10, 20, 30};
    static final int ACCUMULATION_TICKS = 5 * MINUTE;
    /** Percent more speed. */
    static final int[] HASTE = {10, 15, 20};
    static final int[] HASTE_TICKS = {2 * MINUTE, 3 * MINUTE, 4 * MINUTE};
    /** Points of toxicity washed away. */
    static final int[] TOXICITY = {10, 20, 35};
    static final int[] NIGHT_VISION_TICKS = {2 * MINUTE, 4 * MINUTE, 8 * MINUTE};
    static final int[] IMMUNITY_TICKS = {MINUTE, 3 * MINUTE, 6 * MINUTE};

    static final int[] STRENGTH_TICKS = {2 * MINUTE, 4 * MINUTE, 8 * MINUTE};
    /** Percent more Qi from meditation, for longer than ginseng. */
    static final int[] CALM = {20, 35, 50};
    static final int CALM_TICKS = 10 * MINUTE;
    /** Levels of the effect: two hearts each, from the first one. */
    static final int[] LIFE = {0, 1, 2};
    static final int LIFE_TICKS = 10 * MINUTE;

    // POULTICES

    static final int[] HEAL = {4, 7, 10};
    static final int[] SMALL_HEAL = {2, 3, 4};
    static final int[] GREAT_HEAL = {7, 11, 16};
    static final int[] REGENERATION_TICKS = {10 * SECOND, 20 * SECOND, 40 * SECOND};
    static final int[] FIRE_RESISTANCE_TICKS = {10 * SECOND, 20 * SECOND, 40 * SECOND};
    /** Levels of the effect: two hearts each, from the first one. */
    static final int[] ABSORPTION = {0, 1, 2};
    static final int ABSORPTION_TICKS = MINUTE;

    private RemedySettings() {
    }
}
