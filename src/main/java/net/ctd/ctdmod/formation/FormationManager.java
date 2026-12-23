package net.ctd.ctdmod.formation;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** The running formations of each dimension, on the server. Cores add and remove themselves. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class FormationManager {
    private static final Map<ResourceKey<Level>, Set<ActiveFormation>> ACTIVE = new HashMap<>();

    private FormationManager() {
    }

    public static void add(Level level, ActiveFormation formation) {
        ACTIVE.computeIfAbsent(level.dimension(), dimension -> new LinkedHashSet<>()).add(formation);
    }

    public static void remove(Level level, ActiveFormation formation) {
        Set<ActiveFormation> formations = ACTIVE.get(level.dimension());
        if (formations != null) {
            formations.remove(formation);
        }
    }

    /** The running formations of a dimension. */
    public static Collection<ActiveFormation> in(Level level) {
        return ACTIVE.getOrDefault(level.dimension(), Set.of());
    }

    /** The running formations whose zone contains the position. */
    public static List<ActiveFormation> at(Level level, Vec3 position) {
        return in(level).stream()
                .filter(formation -> formation.shape().contains(position))
                .toList();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE.clear();
    }
}
