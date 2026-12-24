package net.ctd.ctdmod.formation.effect;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

/** The formations a player left a moment ago, which still help them until a time of the game. */
public final class Lingering {
    private final Map<BlockPos, Long> ends = new HashMap<>();

    /** Called again and again while the player is in the zone. */
    public static void keep(ActiveFormation formation, Player player, int ticks) {
        long time = player.level().getGameTime();
        Map<BlockPos, Long> ends = player.getData(CTDAttachments.LINGERING).ends;
        ends.values().removeIf(end -> time >= end);
        ends.put(formation.shape().core(), time + ticks);
    }

    /** Those of the place, and those that still help the player if they run. */
    static List<ActiveFormation> formationsOver(Player player) {
        List<ActiveFormation> here = FormationManager.at(player.level(), player.position());
        long time = player.level().getGameTime();
        List<ActiveFormation> left = player.getExistingData(CTDAttachments.LINGERING).stream()
                .flatMap(lingering -> lingering.ends.entrySet().stream())
                .filter(entry -> time < entry.getValue())
                .flatMap(entry -> FormationCenter.runnerAt(player.level(), entry.getKey()).stream())
                .filter(runner -> runner.isActive() && runner.formation() != null)
                .map(ActiveFormation.class::cast).filter(formation -> !here.contains(formation)).toList();
        return left.isEmpty() ? here : Stream.concat(here.stream(), left.stream()).toList();
    }
}
