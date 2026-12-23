package net.ctd.ctdmod.formation;

import java.util.Collection;
import java.util.HashMap;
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
    private static final Map<ResourceKey<Level>, FormationIndex> ACTIVE = new HashMap<>();

    private FormationManager() {
    }

    public static void add(Level level, ActiveFormation formation) {
        ACTIVE.computeIfAbsent(level.dimension(), dimension -> new FormationIndex()).add(formation);
    }

    public static void remove(Level level, ActiveFormation formation) {
        FormationIndex formations = ACTIVE.get(level.dimension());
        if (formations != null) {
            formations.remove(formation);
        }
    }

    /** The running formations of a dimension. */
    public static Collection<ActiveFormation> in(Level level) {
        FormationIndex formations = ACTIVE.get(level.dimension());
        return formations == null ? Set.of() : formations.all();
    }

    /** The running formations whose dome may be met on the way, without looking at those far from it. */
    public static Collection<ActiveFormation> onTheWay(Level level, Vec3 from, Vec3 to) {
        FormationIndex formations = ACTIVE.get(level.dimension());
        return formations == null ? Set.of() : formations.onTheWay(from, to);
    }

    /** The running formations whose zone contains the position. */
    public static List<ActiveFormation> at(Level level, Vec3 position) {
        return onTheWay(level, position, position).stream()
                .filter(formation -> formation.shape().contains(position))
                .toList();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE.clear();
    }
}
