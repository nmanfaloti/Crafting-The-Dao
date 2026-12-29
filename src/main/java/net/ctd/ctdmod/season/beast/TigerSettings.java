package net.ctd.ctdmod.season.beast;

/** Numbers of the White Tiger alone, see {@link BeastSettings}; lengths are in blocks and times in ticks. */
public final class TigerSettings {
    // ITS BODY
    /** Size of a pixel of its models, in pixels of the game. */
    public static final float SCALE = 2.5f;
    public static final float WIDTH = 5.6f;
    public static final float HEIGHT = 6.8f;
    static final double BOWS_AT = 12.5;

    // ITS ARMOUR
    /** Part of a blow that goes through it. */
    static final float THROUGH = 0.25f;
    /** How long it lies without it, and until it has it again. */
    static final int STUNNED = 100;
    static final int BARE = 280;

    // ITS POUNCE
    /** It follows them with its eyes, then the place is set and seen, then it leaps. */
    static final int FOLLOWS = 16;
    static final int POUNCE_WARNS = 22;
    static final int LEAP_LASTS = 12;
    static final double LEAP_HEIGHT = 4.5;
    static final double LEAP_FAR = 26;
    static final float POUNCE_DAMAGE = 13;
    public static final double POUNCE_RADIUS = 3.2;
    /** A blade this close to its way stops it. */
    public static final double BLADE_STOPS = 1.8;

    // ITS CLAWS
    static final int CLAWS_WARN = 22;
    static final double CLAWS_FROM = 7;
    public static final float CLAWS_REACH = 17;
    /** Between two of the three gashes, in radians. */
    public static final float CLAWS_APART = 0.42f;
    public static final float CLAWS_SPEED = 1.3f;
    public static final double CLAWS_WIDTH = 1;
    static final float CLAWS_DAMAGE = 9;
    /** Under this part of its health it strikes again, between the first gashes. */
    static final float FURIOUS = 0.5f;
    static final int AGAIN = 16;

    // ITS BLADES
    static final int BLADES_WARN = 28;
    static final int BLADES_EVERY = 16;
    static final int BLADES_WAVES = 3;
    static final int BLADES_AROUND = 1;
    static final float BLADE_DAMAGE = 9;
    public static final double BLADE_RADIUS = 1.7;
    static final int BLADE_LASTS = 700;
    static final int MOST_BLADES = 8;

    private TigerSettings() {
    }
}
