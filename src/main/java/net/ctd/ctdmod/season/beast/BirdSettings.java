package net.ctd.ctdmod.season.beast;

/** Numbers of the Vermilion Bird alone, see {@link BeastSettings}; lengths are in blocks and times in ticks. */
public final class BirdSettings {
    // ITS BODY
    /** Size of a pixel of its models, in pixels of the game. */
    public static final float SCALE = 2.5f;
    public static final float WIDTH = 5.6f;
    public static final float HEIGHT = 4.4f;

    /** How far from who holds an offering it bows. */
    static final double BOWS_AT = 11;

    // THE FIGHT
    /** Short: the flames over their eyes would hide the signs on the ground. */
    static final float BURNS = 1.2f;
    static final int FEATHERS_WARN = 26;
    static final int FEATHERS_EVERY = 12;
    static final int FEATHERS_WAVES = 5;
    /** Feathers that fall around each player, besides the one meant for them. */
    static final int FEATHERS_AROUND = 3;
    static final float FEATHER_DAMAGE = 8;
    public static final double FEATHER_RADIUS = 1.7;

    static final int WAVES_WARN = 26;
    public static final int WAVES_EVERY = 18;
    static final int WAVES = 3;
    static final double WAVES_FROM = 8;
    /** How fast the rings of fire grow, and how far. */
    public static final float WAVE_SPEED = 0.55f;
    public static final float WAVE_REACH = 18;
    /** Who has their feet higher than this over the ground jumps over them. */
    static final double WAVE_HEIGHT = 0.7;
    static final float WAVE_DAMAGE = 8;

    /** The ground it swept burns. */
    static final int TRAIL_LASTS = 80;
    static final float TRAIL_DAMAGE = 3;
    public static final double TRAIL_WIDTH = 1.7;

    // ITS EGG
    /** Part of its health the egg has, and how long it takes to be born again. */
    static final float EGG_HEALTH = 0.16f;
    static final int EGG_LASTS = 260;
    static final int EGG_WAVES_EVERY = 55;
    /** Part of its health it comes back with, each time less. */
    static final float[] REBORN = {0.5f, 0.35f, 0.2f};
    public static final double REBIRTH_RADIUS = 7;
    static final float REBIRTH_DAMAGE = 14;

    private BirdSettings() {
    }
}
