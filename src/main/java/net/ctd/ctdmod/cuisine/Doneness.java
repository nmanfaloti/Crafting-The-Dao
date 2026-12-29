package net.ctd.ctdmod.cuisine;

import java.util.Locale;

/** What the fire has done so far. */
public enum Doneness {
    RAW,
    TENDER,
    PERFECT,
    LATE,
    BURNT;

    static Doneness of(int ticks) {
        return ticks >= CookingSettings.BURNT ? BURNT : ticks >= CookingSettings.LATE ? LATE : ticks >= CookingSettings.PERFECT ? PERFECT
                : ticks >= CookingSettings.TENDER ? TENDER : RAW;
    }

    String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
