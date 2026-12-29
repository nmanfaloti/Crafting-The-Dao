package net.ctd.ctdmod.season.beast;

import net.minecraft.world.level.Level;

/** Numbers of the Azure Dragon; lengths are in blocks and times in ticks. */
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

    // ITS VISIT
    /** Part of the spring at which it comes, drawn between these. */
    static final float SOONEST = 0.15f;
    static final float LATEST = 0.7f;
    static final int STAYS = Level.TICKS_PER_DAY;
    /** How far from a player it comes. */
    static final int NEAR = 80;
    static final int FAR = 130;
    /** How high over the ground it comes from and goes back to, and how high it flies. */
    static final int HEAVEN = 90;
    static final int CLOUDS = 34;
    static final double ROAMS = 28;
    /** A flower grows under it once in so many ticks. */
    static final int FLOWER_EVERY = 40;

    // ITS GUESTS
    /** From how far it comes down to someone, and beyond what it forgets them. */
    static final double NOTICES = 40;
    static final double FORGETS = 64;
    static final double CIRCLES = 13;
    static final double BOWS_AT = 5.4;
    static final int BLESSING_TICKS = 3 * Level.TICKS_PER_DAY;
    /** Between the blessing, or its defeat, and its departure. */
    static final int PARTING = 90;

    // THE FIGHT
    static final float HEALTH = 450;
    static final float EACH_PLAYER_MORE = 0.5f;
    static final double ARENA = 56;
    static final int ALONE = 200;
    /** Parts of its health at which it plants its lotuses. */
    static final float[] LOTUSES_AT = {0.66f, 0.33f};
    /** It does nothing from farther than this, and turns around who it fights for this long before each art. */
    static final double CLOSES_IN = 20;
    static final int WANDERS = 40;
    static final int RESTS = 55;

    static final int DIVE_WARNS = 28;
    static final double DIVE_BEYOND = 12;
    static final double DIVE_SPEED = 1.5;
    static final float DIVE_DAMAGE = 14;
    public static final double DIVE_WIDTH = 2.8;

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

    // WHAT IT LEAVES
    static final int WON_ESSENCES = 2;
    static final int WON_CRYSTALS = 6;
    static final int WON_EXPERIENCE = 300;

    private DragonSettings() {
    }
}
