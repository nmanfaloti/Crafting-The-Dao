package net.ctd.ctdmod.garden;

/** Numbers of the living garden. */
public final class GardenSettings {
    // SPIRIT SOIL
    /** How much Qi a soil holds. */
    public static final int FULL = 3;
    /** How fast herbs grow in it, by the Qi it holds. */
    static final float[] SOIL_SPEED = {1, 1.3f, 1.6f, 2};
    /** Chance that a century of growth takes a point of its Qi. */
    static final float DRAIN = 0.5f;
    /** Chance, at each random tick, that a spirit vein gives a point back. */
    static final float VEIN = 0.25f;

    // NEIGHBOURS
    static final float HELP = 0.2f;
    static final float HARM = 0.25f;
    /** Beyond this many of either kind, more change nothing. */
    static final int COUNTED = 2;

    // CROSSINGS
    /** Chance that pollen brought to the right herb gives a sprout. */
    static final float CROSSING = 0.35f;
    /** How far a bee carries pollen, and how far from the herb the sprout comes up. */
    static final int REACH = 8;
    static final int SPREAD = 2;

    // HONEY
    static final int DRINK_TICKS = 40;
    /** Share of the reserve of Qi it gives back. */
    static final float HONEY_QI = 0.25f;
    static final int HONEY_TOXICITY = 5;

    private GardenSettings() {
    }
}
