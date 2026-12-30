package net.ctd.ctdmod.formation;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Which formations a player knows. Works on both sides, for the player of the client. */
public final class FormationKnowledge {
    /** Told to those who try to use a formation they do not know. */
    public static final String UNKNOWN = "message.ctdmod.formation.not_known";

    private FormationKnowledge() {
    }

    public static boolean knows(Player player, ResourceKey<Formation> formation) {
        return DiscoveryRules.of(player.registryAccess()).knownAtStart().contains(formation)
                || player.getExistingData(CTDAttachments.FORMATIONS)
                        .filter(discovered -> discovered.has(formation)).isPresent();
    }

    /** Whether a player can lay it: in creative, they do not have to know it. */
    public static boolean canUse(Player player, ResourceKey<Formation> formation) {
        return player.hasInfiniteMaterials() || knows(player, formation);
    }

    /** Whether they also have its level. */
    public static boolean masters(Player player, ResourceKey<Formation> key) {
        Formation formation = player.registryAccess().registryOrThrow(CTDRegistries.FORMATION).get(key);
        return formation != null && canUse(player, key)
                && FormationProgress.levelOf(player).compareTo(formation.minLevel()) >= 0;
    }

    /** All those a player knows, with the ones that everyone does. */
    public static Discoveries<Formation> of(Player player) {
        Set<ResourceKey<Formation>> known =
                new HashSet<>(DiscoveryRules.of(player.registryAccess()).knownAtStart());
        player.getExistingData(CTDAttachments.FORMATIONS).ifPresent(discovered -> known.addAll(discovered.found()));
        return new Discoveries<>(Set.copyOf(known));
    }

    /** Teaches a formation and tells the player, unless they know it. */
    public static void learn(ServerPlayer player, ResourceKey<Formation> formation) {
        if (knows(player, formation)
                || !player.registryAccess().registryOrThrow(CTDRegistries.FORMATION).containsKey(formation)) {
            return;
        }
        player.setData(CTDAttachments.FORMATIONS, of(player)); // Those of the start count too
        Discoveries.find(player, CTDAttachments.FORMATIONS.get(), formation, Formation.displayName(formation),
                "message.ctdmod.formation.learned");
    }

    /** Sets everything that was discovered, without a word. */
    public static void set(ServerPlayer player, Collection<ResourceKey<Formation>> formations) {
        player.setData(CTDAttachments.FORMATIONS, new Discoveries<>(Set.copyOf(formations)));
    }
}
