package net.ctd.ctdmod.cuisine;

/** Numbers of the kitchen. Those in a row are for each {@link Quality} but the burnt one, from the least to the best. */
public final class CookingSettings {
    private static final int SECOND = 20;
    private static final int MINUTE = 60 * SECOND;

    /** Bowls in a pot, and servings of the feast made of a whole pot. */
    public static final int BOWLS = 4;
    public static final int FEAST = 8;

    // TIMES OF THE FIRE

    /** From then on it can be eaten. */
    public static final int TENDER = 28 * SECOND;
    /** From then on it is just right, for a short while. */
    public static final int PERFECT = 40 * SECOND;
    public static final int LATE = PERFECT + 12 * SECOND;
    public static final int BURNT = LATE + 30 * SECOND;

    // WHAT DISHES DO

    static final int[] LASTS = {6 * MINUTE, 10 * MINUTE, 15 * MINUTE, 20 * MINUTE};
    /** Percent of the reserve of Qi, each minute. */
    static final int[] QI = {2, 3, 4, 6};
    /** Percent more Qi from meditation. */
    static final int[] MEDITATION = {6, 10, 15, 20};
    /** Tenths of a point of toxicity washed away, each minute. */
    static final int[] CLEANSING = {4, 7, 11, 15};
    /** Hundredths of a health point, each second. */
    static final int[] MENDING = {4, 7, 11, 15};
    /** Percent more speed. */
    static final int[] SPEED = {5, 7, 9, 12};
    /** Levels of the effect: two hearts each, from the first one. */
    static final int[] LIFE = {0, 0, 1, 2};
    static final int[] DIGGING = {0, 0, 0, 1};

    // THE FEAST

    /** How much longer it lasts for each guest who already ate, up to {@link #MOST_GUESTS} of them. */
    static final float EACH_GUEST = 0.25f;
    static final int MOST_GUESTS = 4;
    /** Guests who ate and are still this near get the same good again. */
    static final double AROUND = 16;

    private CookingSettings() {
    }
}
