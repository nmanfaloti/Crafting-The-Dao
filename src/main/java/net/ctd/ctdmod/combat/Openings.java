package net.ctd.ctdmod.combat;

import java.util.EnumMap;
import java.util.Map;

/** The {@link Opening}s someone has now, and how long each still lasts. */
public final class Openings {
    private final Map<Opening, Integer> left = new EnumMap<>(Opening.class);

    /** @param late ticks the connection takes, which the player cannot help */
    public void grant(Opening opening, int late) {
        left.put(opening, opening.ticks + late);
    }

    public boolean has(Opening opening) {
        return left.containsKey(opening);
    }

    /** Uses it. Tells whether it was there. */
    public boolean take(Opening opening) {
        return left.remove(opening) != null;
    }

    void tick() {
        if (!left.isEmpty()) {
            left.replaceAll((opening, ticks) -> ticks - 1);
            left.values().removeIf(ticks -> ticks <= 0);
        }
    }
}
