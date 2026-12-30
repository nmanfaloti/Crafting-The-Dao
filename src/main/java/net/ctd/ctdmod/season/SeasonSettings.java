package net.ctd.ctdmod.season;

import net.minecraft.world.level.Level;

/** Numbers of the seasons and of the sky. */
public final class SeasonSettings {
    public static final int DAYS = 8;
    /** Of a season, in ticks. */
    static final long LENGTH = DAYS * (long) Level.TICKS_PER_DAY;
    /** The colours go to those of the next season during the last part of each one, in so many steps. */
    static final float TURNS_FROM = 0.75f;
    public static final int STEPS = 4;

    /** How fast herbs grow in the season of their element, and the others in winter. */
    static final float OWN_SEASON = 1.5f;
    static final float WINTER = 0.6f;

    // RAIN OF STARS
    /** Chance that a clear night has one, and the time of the day when it is drawn. */
    static final float STAR_NIGHT = 1 / 8f;
    static final int DUSK = 13_800;
    static final int DAWN = 23_000;
    static final int STAR_TICKS = 6_000;
    /** Ticks between two stars that fall near a player, on average. */
    static final int STAR_EVERY = 1_000;
    static final int STAR_NEAR = 12;
    static final int STAR_FAR = 36;
    /** Ticks a star takes to reach the ground. */
    public static final int STAR_FALLS = 26;
    /** How much faster Qi comes to those who meditate under it. */
    static final float STAR_QI = 2;

    private SeasonSettings() {
    }
}
