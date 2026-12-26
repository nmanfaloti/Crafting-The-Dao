package net.ctd.ctdmod.formation.effect;

import javax.annotation.Nullable;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * What a running formation does by itself, and what it remembers meanwhile. A new one is made each time the formation
 * starts or its chunk is loaded.
 */
@FunctionalInterface
public interface FormationTicker {
    FormationTicker NONE = level -> { };

    /** Called at each tick while the formation runs, on the server. */
    void tick(ServerLevel level);

    /**
     * The items that hoppers and pipes can use from a side of the centre while the formation runs, or {@code null} if
     * there are none.
     */
    @Nullable
    default IItemHandler items(@Nullable Direction side) {
        return null;
    }

    /**
     * Called when the formation is breached. Returns whether it only waits, with what it has in the world, to go on
     * afterwards. Else it stops, and a new one is made then.
     */
    default boolean freeze() {
        stop();
        return false;
    }

    /** Called when the formation stops or its chunk is unloaded, to give back what it holds in the world. */
    default void stop() {
    }
}
