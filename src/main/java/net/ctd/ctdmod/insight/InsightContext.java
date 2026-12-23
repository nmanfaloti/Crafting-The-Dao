package net.ctd.ctdmod.insight;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Who looks at which block.
 *
 * @param hasInsight whether the viewer has the insight (see {@link InsightSources})
 * @param sneaking   whether the viewer is sneaking (details)
 */
public record InsightContext(Player player, Level level, BlockPos pos, boolean hasInsight, boolean sneaking) {
}
