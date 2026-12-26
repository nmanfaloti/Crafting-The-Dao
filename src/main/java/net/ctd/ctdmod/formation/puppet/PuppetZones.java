package net.ctd.ctdmod.formation.puppet;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.effect.ProtectorEffect;
import net.minecraft.core.BlockPos;

/** What an army defends: its own zone, and those of the formations linked to the same protection. */
final class PuppetZones {
    private PuppetZones() {
    }

    static Optional<FormationRunner> protectionOf(ActiveFormation formation) {
        return formation instanceof FormationRunner runner ? runner.protector().active() : Optional.empty();
    }

    /**
     * The zones to defend, the one of the formation first.
     *
     * @param range how far the others may be, in blocks between the centres
     */
    static List<FormationShape> of(ActiveFormation formation, int range) {
        BlockPos core = formation.shape().core();
        Stream<FormationShape> linked = protectionOf(formation).stream()
                .flatMap(protection -> Stream.concat(Stream.of(protection), ProtectorEffect.helpedBy(protection)))
                .filter(other -> other != formation).map(FormationRunner::shape)
                .filter(zone -> zone.core().distSqr(core) <= (double) range * range);
        return Stream.concat(Stream.of(formation.shape()), linked).toList();
    }
}
