package net.ctd.ctdmod.insight;

/**
 * Implemented by a block entity that shows information to players looking at it (like Create's
 * goggle information). Called on the client every frame while looked at: read only synced data.
 */
public interface InsightProvider {
    /** Adds every line about the block; the viewer only sees the ones their kind allows. */
    void addInsight(InsightTooltip tooltip, InsightContext context);
}
