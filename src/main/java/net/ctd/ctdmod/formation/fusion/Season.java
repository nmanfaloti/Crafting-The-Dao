package net.ctd.ctdmod.formation.fusion;

import java.util.Locale;

/** The seasons of a {@link FourSeasonsPower}, one after the other. What each one does is in {@link FourSeasons}. */
public enum Season {
    SPRING, SUMMER, AUTUMN, WINTER;

    Season next() {
        return values()[(ordinal() + 1) % values().length];
    }

    /** For the texts and the pictures. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
