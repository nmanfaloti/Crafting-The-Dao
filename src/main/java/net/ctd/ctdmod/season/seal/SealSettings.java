package net.ctd.ctdmod.season.seal;

import net.ctd.ctdmod.season.beast.DivineKind;

/** Numbers of the Seal of the Four Seasons; lengths are in blocks and times in ticks. */
public final class SealSettings {
    // HOW IT IS MADE
    /** The four essences come together from this far, and this long. */
    static final double GATHERS = 3;
    public static final int FORGES = 160;
    static final double FLOATS = 1.7;

    // HOW IT IS USED
    /** Let go before this it calls the beast, held for this long it turns the season. */
    public static final int TAP = 12;
    public static final int TURNS = 60;
    /** How much sooner a beast comes back in its own season. */
    static final int OWN_SEASON = 2;

    // THE DRAGON
    static final int DRAGON_LASTS = 200;
    public static final double DRAGON_RADIUS = 8;
    static final int HEALS_EVERY = 20;
    static final float HEALS = 1.5f;
    static final int ROOTS = 30;
    static final int GROWS_EVERY = 40;
    static final int GROWS_HIGH = 3;

    // THE BIRD
    static final int BIRD_LASTS = 100;
    static final double BIRD_SPEED = 0.95;
    static final double BIRD_TURNS = 0.18;
    static final int BIRD_BURNS_EVERY = 10;
    static final double BIRD_WIDE = 3.5;
    static final double BIRD_DEEP = 14;
    static final float BIRD_DAMAGE = 5;
    static final int BIRD_BURNS = 4;
    static final int LANDS_SOFTLY = 120;

    // THE TIGER
    static final int TIGER_LASTS = 20;
    static final double TIGER_SPEED = 1;
    static final double TIGER_RADIUS = 2.6;
    static final float TIGER_DAMAGE = 14;
    /** Or this many times what its caller strikes with, if it is more. */
    static final float TIGER_STRIKES = 2;
    static final int BLADES_EVERY = 5;

    // THE TORTOISE
    static final int TORTOISE_LASTS = 160;
    public static final double DOME = 5;
    static final float THROUGH = 0.4f;
    static final double PUSHES = 0.55;

    private SealSettings() {
    }

    static int rests(DivineKind kind) {
        return 20 * switch (kind) {
            case AZURE_DRAGON -> 60;
            case VERMILION_BIRD -> 40;
            case WHITE_TIGER -> 25;
            case BLACK_TORTOISE -> 60;
        };
    }

    public static int lasts(DivineKind kind) {
        return switch (kind) {
            case AZURE_DRAGON -> DRAGON_LASTS;
            case VERMILION_BIRD -> BIRD_LASTS;
            case WHITE_TIGER -> TIGER_LASTS;
            case BLACK_TORTOISE -> TORTOISE_LASTS;
        };
    }

    public static int color(DivineKind kind) {
        return switch (kind) {
            case AZURE_DRAGON -> 0x3CC79C;
            case VERMILION_BIRD -> 0xFF8F1F;
            case WHITE_TIGER -> 0xE4EBF4;
            case BLACK_TORTOISE -> 0x7FBCEC;
        };
    }
}
