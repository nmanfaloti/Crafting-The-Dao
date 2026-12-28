package net.ctd.ctdmod.insight;

import net.minecraft.network.chat.Component;

/**
 * Implemented by a block entity, or a block without one, that shows information to players looking at it (like Create's
 * goggle information). Called on the client every frame while looked at: read only synced data.
 */
public interface InsightProvider {
    /** Adds every line about the block; the viewer only sees the ones their kind allows. */
    void addInsight(InsightTooltip tooltip, InsightContext context);

    /** The title of the tooltip: by default the name of the block at the context's position. */
    default Component insightTitle(InsightContext context) {
        return context.level().getBlockState(context.pos()).getBlock().getName();
    }
}
