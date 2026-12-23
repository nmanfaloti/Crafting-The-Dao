package net.ctd.ctdmod.formation;

import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** The bond between a formation and its owner: the formation weakens when the owner is far away. */
public final class MentalLink {
    /** Up to this distance, in blocks, the formation keeps its full power. */
    private static final double FULL_POWER_DISTANCE = 48;
    /** From this distance on, in blocks, only {@link #MIN_EFFICIENCY} is left. */
    private static final double WEAKEST_DISTANCE = 128;
    private static final float MIN_EFFICIENCY = 0.25f;

    private MentalLink() {
    }

    /** Share of the formation's power that is left, from {@link #MIN_EFFICIENCY} to 1. */
    public static float efficiency(Level level, BlockPos core, @Nullable UUID owner, FormationLevel ownerLevel) {
        if (ownerLevel == FormationLevel.GRANDMASTER) {
            return 1f;
        }
        // Null when the owner is offline or in another dimension
        Player player = owner == null ? null : level.getPlayerByUUID(owner);
        return player == null ? MIN_EFFICIENCY : atDistance(Math.sqrt(player.distanceToSqr(core.getCenter())));
    }

    static float atDistance(double distance) {
        return (float) Mth.clampedMap(distance, FULL_POWER_DISTANCE, WEAKEST_DISTANCE, 1, MIN_EFFICIENCY);
    }
}
