package net.ctd.ctdmod.orchard;

/** Numbers of the spirit trees. */
public final class OrchardSettings {
    // PEACH TREE
    /** Chance at each random tick that a pit becomes a tree, on ordinary ground. */
    static final float TREE = 1 / 30f;
    /** Chance at each random tick that a leaf with nothing under it flowers, if no other fruit is this near. */
    static final float FLOWER = 1 / 50f;
    static final int APART = 2;
    static final float RIPENS = 1 / 8f;
    /** The same, for a ripe peach over a full soil. */
    static final float IMMORTAL = 1 / 12f;
    /** How far around and under a peach its tree looks for spirit soil. */
    static final int ROOTS_WIDE = 6;
    static final int ROOTS_DEEP = 14;
    static final int IMMORTAL_LIGHT = 9;

    // PEACHES
    static final float PEACH_QI = 0.15f;
    static final int PEACH_REGENERATION = 100;
    static final float PIT = 0.25f;
    public static final int LONGEVITY = 20 * 60 * 20;
    /** Share of their health someone comes back with. */
    static final float SAVED = 0.5f;

    // TEA
    static final float TEA = 1 / 6f;
    /** From this time of the day to that one, the buds are at their best. */
    static final int DAWN = 23000;
    static final int MORNING = 1500;

    // BAMBOO
    static final float BAMBOO = 1 / 4f;
    static final int BAMBOO_HIGH = 14;
    static final int BAMBOO_LIGHT = 4;

    private OrchardSettings() {
    }
}
