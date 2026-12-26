package net.ctd.ctdmod.client.render.formation.fusion;

import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.fusion.MergedZones;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.Optional;

/**
 * Two merged formations, as the client knows them.
 *
 * @param zones kept, as a formation that stops has none any more
 */
public record FusionPair(FormationRunner first, FormationRunner second, MergedZones zones) {
    static Optional<FusionPair> at(Level level, BlockPos core) {
        return FormationCenter.runnerAt(level, core).flatMap(first -> first.fusion().other()
                .map(second -> new FusionPair(first, second, MergedZones.of(first, second))));
    }
}
