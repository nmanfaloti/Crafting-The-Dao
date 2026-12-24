package net.ctd.ctdmod.formation;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;

/**
 * How far someone sees because of the formations around them. Where several of them act, the shortest sight counts.
 * Used on the client for its player, and on the server for the monsters.
 */
public final class SightLimits {
    private record Limit(float sight, long end) {
    }

    /** By centre of the formation. */
    private final Map<BlockPos, Limit> limits = new HashMap<>();

    /**
     * Follows what a formation does now.
     *
     * @param core  centre of the formation
     * @param sight in blocks
     * @param end   time of the game until which it lasts
     */
    public void set(BlockPos core, float sight, long end) {
        limits.put(core, new Limit(sight, end));
    }

    /** The shortest sight at a time of the game, or an infinite one if nothing hides what is far. */
    public float at(long time) {
        limits.values().removeIf(limit -> time >= limit.end());
        return (float) limits.values().stream().mapToDouble(Limit::sight).min().orElse(Double.POSITIVE_INFINITY);
    }

    public void clear() {
        limits.clear();
    }
}
