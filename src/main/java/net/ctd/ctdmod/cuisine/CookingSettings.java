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

    /** Until then, what is in can still be taken back. */
    static final int REGRET = 3 * SECOND;

    // THE HAND OF THE COOK

    /** Of a fire nobody tends, then the most: see {@link Heat}. */
    public static final float HEAT_LEAST = 0.5f;
    public static final float HEAT_MOST = 2.9f;
    /** It loses a level in that long. */
    static final float COOLING = 1f / (15 * SECOND);
    static final float WAVE = 0.35f;
    static final float WOOD = 1;
    /** How long before it sticks to the bottom, for each {@link Heat}. */
    static final int[] STICKS = {35 * SECOND, 22 * SECOND, 13 * SECOND};
    /** From this part of it on, one can see it coming. */
    public static final float WARNING = 0.65f;
    /** Part of the cooking to spend over the right fire. */
    static final float TENDED = 0.6f;
    static final int FAN_COOLDOWN = 8;
    /** How long the ladle turns. */
    public static final int STIR = SECOND;

    /** How many things that do not go together make a dubious stew. */
    static final int DUBIOUS = 3;

    // SEASONINGS

    static final float HONEY_LONGER = 1.3f;
    static final float DEW_TOXICITY = 3;
    /** Percent of the reserve. */
    static final float TEA_QI = 10;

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
    /** Percent less damage, for the ginger soup: 0 for none. */
    static final int[] GINGER_GUARD = {0, 0, 4, 8};
    /** Of the legendary ones: percent more damage, percent less damage, percent of the reserve each minute. */
    static final int[] MIGHT = {6, 10, 15, 20};
    static final int[] FROST_GUARD = {5, 8, 12, 16};
    static final int[] QILIN_QI = {5, 8, 11, 15};
    static final int[] LION_LIFE = {0, 1, 1, 2};
    /** What does not grow with the body by itself is that much stronger for each realm after the first one. */
    static final float EACH_REALM = 0.1f;
    /** Realms for one more level of life. */
    static final int REALMS_FOR_LIFE = 5;
    /** Of a dubious stew. */
    static final int WHIM = 45 * SECOND;

    // THE FEAST

    /** How much longer it lasts for each guest who already ate, up to {@link #MOST_GUESTS} of them. */
    static final float EACH_GUEST = 0.25f;
    static final int MOST_GUESTS = 4;
    /** Guests who ate and are still this near get the same good again. */
    static final double AROUND = 16;

    private CookingSettings() {
    }
}
