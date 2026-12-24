package net.ctd.ctdmod.formation.effect;

import net.minecraft.server.level.ServerLevel;

/**
 * What a running formation does by itself, and what it remembers meanwhile. A new one is made each time the formation
 * starts or its chunk is loaded.
 */
@FunctionalInterface
public interface FormationTicker {
    FormationTicker NONE = level -> { };

    /** Called at each tick while the formation runs, on the server. */
    void tick(ServerLevel level);

    /** Called when the formation stops or its chunk is unloaded, to give back what it holds in the world. */
    default void stop() {
    }
}
