package net.ctd.ctdmod.season.beast;

import net.minecraft.world.level.Level;

/** Numbers all the divine beasts share; lengths are in blocks and times in ticks. */
public final class BeastSettings {
    // THEIR VISIT
    /** Part of its season at which one comes, drawn between these. */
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
    /** Something happens under it once in so many ticks. */
    static final int PASSES_EVERY = 40;

    // THEIR GUESTS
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
    /** It does nothing from farther than this, and turns around who it fights for this long before each art. */
    static final double CLOSES_IN = 20;
    static final int WANDERS = 40;
    static final int RESTS = 55;

    static final int DIVE_WARNS = 28;
    static final double DIVE_BEYOND = 12;
    static final double DIVE_SPEED = 1.5;
    static final float DIVE_DAMAGE = 14;
    public static final double DIVE_WIDTH = 2.8;

    // WHAT THEY LEAVE
    static final int WON_ESSENCES = 2;
    static final int WON_CRYSTALS = 6;
    static final int WON_EXPERIENCE = 300;

    private BeastSettings() {
    }
}
