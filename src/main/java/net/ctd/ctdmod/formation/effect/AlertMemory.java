package net.ctd.ctdmod.formation.effect;

import java.util.HashMap;
import java.util.Map;

/** The visitors told about a moment ago, not to tell the same thing again and again. */
public final class AlertMemory {
    private static final int SILENCE_TICKS = 1200;

    /** Time of the game of the last alert about each visitor. */
    private final Map<String, Long> lastAlerts = new HashMap<>();

    /** Whether there was no alert about this visitor for a while. It then counts as one. */
    boolean startAlert(String visitor, long time) {
        lastAlerts.values().removeIf(last -> time - last >= SILENCE_TICKS);
        return lastAlerts.putIfAbsent(visitor, time) == null;
    }
}
