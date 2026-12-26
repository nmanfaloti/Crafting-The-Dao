package net.ctd.ctdmod.formation.fusion;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.ZoneBlocks;
import net.ctd.ctdmod.formation.effect.HastenedMachine;
import net.ctd.ctdmod.formation.effect.TimeRiverEffect;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Summer: the furnaces and the brewing stands work faster, on top of what a river of time does. */
final class SummerHeat implements FusionTicker {
    /**
     * @param added     share of its normal speed that summer adds
     * @param savedFuel share of the fuel the river gives back
     */
    private record Machine(HastenedMachine body, float added, float savedFuel) {
    }

    private final Fusion fusion;
    private final FourSeasonsPower power;
    private List<Machine> machines = List.of();

    SummerHeat(Fusion fusion, FourSeasonsPower power) {
        this.fusion = fusion;
        this.power = power;
    }

    @Override
    public void tick(ServerLevel level) {
        if (fusion.isLookTime(level.getGameTime())) {
            search(level);
        }
        for (Machine machine : machines) {
            if (machine.body.works(level)) {
                int ticks = machine.body.hasten(level, machine.added);
                machine.body.giveFuel(machine.savedFuel * ticks);
            }
        }
    }

    private void search(ServerLevel level) {
        Map<BlockEntity, HastenedMachine> known = machines.stream().map(Machine::body)
                .collect(Collectors.toMap(HastenedMachine::block, Function.identity()));
        MergedZones zones = fusion.zones();
        machines = Stream.of(zones.first(), zones.second()).flatMap(zone -> in(level, zone)).distinct()
                .map(block -> machineOf(level, known.getOrDefault(block, new HastenedMachine(block)))).toList();
    }

    private Stream<BlockEntity> in(ServerLevel level, FormationShape zone) {
        return ZoneBlocks.find(level, zone, block -> block.getBlockState().is(FourSeasonsPower.MACHINES)).stream()
                .limit(power.maxMachines());
    }

    private Machine machineOf(ServerLevel level, HastenedMachine body) {
        Optional<ActiveFormation> river = TimeRiverEffect.riverOver(level, body.block());
        float speed = river.map(one -> TimeRiverEffect.speedOf(one, body.block())).orElse(1f);
        return new Machine(body, speed * (power.machineSpeed() - 1), river.map(TimeRiverEffect::savedFuel).orElse(0f));
    }
}
