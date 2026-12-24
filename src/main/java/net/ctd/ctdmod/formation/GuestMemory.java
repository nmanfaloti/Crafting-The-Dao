package net.ctd.ctdmod.formation;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** When a player last carried the passes of each owner, so that losing one leaves them a little time to go away. */
public final class GuestMemory {
    private static final int GRACE_TICKS = 100;

    /** Time of the game when each pass was last seen. */
    private final Map<UUID, Long> lastSeen = new HashMap<>();
    /** When the player was last told that a pass is missing. */
    private final Map<UUID, Long> lastWarning = new HashMap<>();

    void see(UUID owner, long time) {
        lastSeen.put(owner, time);
    }

    /** Whether the player had this pass a moment ago. */
    boolean remembers(UUID owner, long time) {
        return lastSeen.containsKey(owner) && time - lastSeen.get(owner) <= GRACE_TICKS;
    }

    /** Whether the player should be told that this pass is missing. Only true once each time it is lost. */
    boolean startWarning(UUID owner, long time) {
        Long warned = lastWarning.get(owner);
        if (warned != null && warned >= lastSeen.get(owner)) {
            return false;
        }
        lastWarning.put(owner, time);
        return true;
    }

    static int graceSeconds() {
        return GRACE_TICKS / 20;
    }
}
