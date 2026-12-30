package net.ctd.ctdmod.formation;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.ToDoubleFunction;
import java.util.stream.Stream;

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

    /**
     * The running formations of a kind that belong to the same player as another one, in any dimension. Those a skill
     * drew for a moment do not count.
     */
    public static Stream<ActiveFormation> sameOwner(ActiveFormation formation, Formation kind) {
        return ACTIVE.values().stream().flatMap(formations -> formations.all().stream())
                .filter(other -> other != formation && other.formation() == kind && other.owner() != null
                        && other.owner().equals(formation.owner())
                        && !(other instanceof FormationRunner runner && runner.isBrief()));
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

    /**
     * Whether a formation has the most power among those whose zone contains a position, so that zones that overlap do
     * not add up. Between equals, only the first one counts.
     *
     * @param power of a formation at this position, 0 if it does nothing there
     */
    public static boolean isStrongestAt(ActiveFormation formation, Vec3 position,
            ToDoubleFunction<ActiveFormation> power) {
        return strongestAt(formation.level(), position, power).filter(strongest -> strongest == formation).isPresent();
    }

    /** The formation with the most power at a position, see {@link #isStrongestAt}. Empty if none has any. */
    public static Optional<ActiveFormation> strongestAt(Level level, Vec3 position,
            ToDoubleFunction<ActiveFormation> power) {
        ActiveFormation strongest = null;
        double best = 0;
        for (ActiveFormation formation : onTheWay(level, position, position)) {
            double here = formation.shape().contains(position) ? power.applyAsDouble(formation) : 0;
            if (here > best) {
                strongest = formation;
                best = here;
            }
        }
        return Optional.ofNullable(strongest);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE.clear();
    }
}
