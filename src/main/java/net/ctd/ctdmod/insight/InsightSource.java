package net.ctd.ctdmod.insight;

import net.minecraft.world.entity.player.Player;

/**
 * A way for a player to get the insight: seeing the full tooltip of the block they look at.
 * <p>
 * Register new ways in {@link InsightSources}. Planned examples (not implemented yet):
 * <ul>
 * <li>an inlaid formation: {@code player -> FormationUtil.hasInsightFormation(player)};</li>
 * <li>a high enough cultivation: {@code player -> player.getData(CTDAttachments.CULTIVATION).level() >= N}.</li>
 * </ul>
 */
@FunctionalInterface
public interface InsightSource {
    boolean grantsInsight(Player player);
}
