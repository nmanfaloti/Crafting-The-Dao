package net.ctd.ctdmod.insight;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.world.entity.player.Player;

/**
 * The registered {@link InsightSource}s. A player has the insight if any source grants it.
 */
public final class InsightSources {
    private static final List<InsightSource> SOURCES = new CopyOnWriteArrayList<>();

    private InsightSources() {
    }

    public static void register(InsightSource source) {
        SOURCES.add(source);
    }

    /** Registers the sources of the mod. Called once during common setup. */
    public static void registerDefaults() {
        register(new EquippedItemSource(EquippedItemSource.GRANTS_INSIGHT));
    }

    public static boolean hasInsight(Player player) {
        for (InsightSource source : SOURCES) {
            if (source.grantsInsight(player)) {
                return true;
            }
        }
        return false;
    }
}
