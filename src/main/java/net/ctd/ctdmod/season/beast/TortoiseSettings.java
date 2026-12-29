package net.ctd.ctdmod.season.beast;

/** Numbers of the Black Tortoise alone, see {@link BeastSettings}; lengths are in blocks and times in ticks. */
public final class TortoiseSettings {
    // ITS BODY
    /** Size of a pixel of its models, in pixels of the game. */
    public static final float SCALE = 2;
    public static final float WIDTH = 9;
    public static final float HEIGHT = 7;
    static final double BOWS_AT = 17;
    /** Its shell is a dome in round steps, the first of a block and the others of a half: how far each goes from its middle, from the lowest. */
    public static final double[] STEPS = {7, 6.65, 6.2, 5.7, 5.15, 4.5, 3.6};
    static final double FIRST_STEP = 1;
    static final double NEXT_STEPS = 0.5;
    static final double PEAK_WIDTH = 2;
    static final double PEAK_HEIGHT = 3.6;
    static final float SERPENT_WIDTH = 3.4f;
    static final float SERPENT_HEIGHT = 4.6f;
    /** How high it stands on its legs, and how fast it lies down and gets up. */
    public static final float STANDS = 1.6f;
    static final float FALLS = 0.17f;
    static final float RISES = 0.035f;

    // WHAT GOES THROUGH
    static final float SHELL = 0.1f;
    static final float HEAD = 0.35f;
    /** The serpent, for who strikes it from the ground. */
    static final float FROM_AFAR = 0.35f;

    // IT STRIKES THE GROUND, THEN LIES THERE
    static final int STOMP_WARNS = 36;
    /** Three rings, one after the other. */
    public static final float[] RINGS = {0, 10, 15, 20};
    public static final int RINGS_EVERY = 13;
    static final float STOMP_DAMAGE = 11;
    static final int LIES = 130;

    // ITS SERPENT BREATHES FROST
    static final int SWEEP_WARNS = 28;
    public static final int SWEEP_LASTS = 40;
    /** On each side of who it is meant for, in radians. */
    public static final float SWEEP_ANGLE = 1.05f;
    public static final float SWEEP_REACH = 23;
    /** One can jump over it. */
    static final double SWEEP_HIGH = 0.5;
    static final double SWEEP_WIDTH = 0.55;
    static final float SWEEP_DAMAGE = 9;
    static final int CHILLS = 80;

    // ITS TIDE
    static final int TIDE_WARNS = 34;
    public static final float TIDE_FROM = 7;
    public static final float TIDE_REACH = 28;
    public static final float TIDE_SPEED = 0.48f;
    public static final int TIDE_LASTS = 44;
    /** Between two waves, and how far the way through the second one is from that of the first. */
    public static final int TIDE_AGAIN = 30;
    public static final float TIDE_TURNS = 0.8f;
    /** Half of the way through it, in radians: there are two, on both sides. */
    public static final float TIDE_GAP = 0.36f;
    static final double TIDE_WIDTH = 1.1;
    static final double TIDE_HIGH = 3;
    static final float TIDE_DAMAGE = 11;

    // WHEN SOMEONE IS ON ITS BACK
    static final int SNAPS_EVERY = 46;
    static final int SNAP_WARNS = 19;
    static final int SNAP_LASTS = 8;
    public static final double SNAP_RADIUS = 1.4;
    static final float SNAP_DAMAGE = 7;
    static final int BEARS = 190;
    static final int SHAKE_WARNS = 32;
    static final float SHAKE_DAMAGE = 4;

    static final float FURIOUS = 0.5f;

    private TortoiseSettings() {
    }
}
