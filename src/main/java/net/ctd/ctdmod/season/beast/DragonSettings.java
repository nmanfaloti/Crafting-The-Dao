package net.ctd.ctdmod.season.beast;

/** Numbers of the Azure Dragon alone, see {@link BeastSettings}; lengths are in blocks and times in ticks. */
public final class DragonSettings {
    // ITS BODY
    /** Size of a pixel of its models, in pixels of the game. */
    public static final float SCALE = 2;
    /** Links of its body, and from one to the next. */
    public static final int RINGS = 30;
    public static final float RING = 1.38f;
    /** From the middle of its head to its first link. */
    public static final float NECK = 1.6f;
    public static final float HEAD_WIDTH = 5.6f;
    public static final float HEAD_HEIGHT = 3.6f;

    // THE FIGHT
    /** Parts of its health at which it plants its lotuses. */
    static final float[] LOTUSES_AT = {0.66f, 0.33f};
    static final int ROOTS_WARN = 24;
    static final int ROOTS_EVERY = 16;
    static final int ROOTS_WAVES = 3;
    static final float ROOTS_DAMAGE = 9;
    public static final double ROOTS_RADIUS = 2.2;
    static final double ROOTS_HEIGHT = 2.5;
    static final int ROOTS_STUN = 20;

    static final int BREATH_WARNS = 30;
    static final int BREATH_LASTS = 44;
    static final int BREATH_EVERY = 8;
    static final double BREATH_FROM = 10;
    public static final double BREATH_REACH = 17;
    /** Half of its angle, in radians. */
    public static final double BREATH_WIDE = 0.42;
    static final float BREATH_DAMAGE = 4;

    static final int BUDS = 3;
    static final double BUDS_AWAY = 9;
    static final float BUD_HEALTH = 14;
    static final int BUD_LASTS = 400;
    /** Part of its health that each lotus gives back in a second. */
    static final float BUD_HEALS = 0.008f;

    private DragonSettings() {
    }
}
