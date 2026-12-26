package net.ctd.ctdmod.formation.effect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.FormationShape;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * The machines reached by a running {@link TimeRiverEffect}: they live more ticks than the others. Overlapping zones do
 * not add up: the fastest one counts.
 */
final class TimeRiver implements FormationTicker {
    private static final TagKey<Block> MACHINES = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "hastened_by_time"));

    /** Ticks between two searches of the machines. */
    private static final int SEARCH_INTERVAL = 20;

    private record Machine(HastenedMachine body, MachineKind kind) {
        Machine(BlockEntity block) {
            this(new HastenedMachine(block), MachineKind.of(block));
        }
    }

    private final ActiveFormation formation;
    private final TimeRiverEffect effect;
    private List<Machine> machines = List.of();
    private int ticksToSearch;

    TimeRiver(ActiveFormation formation, TimeRiverEffect effect) {
        this.formation = formation;
        this.effect = effect;
    }

    @Override
    public void tick(ServerLevel level) {
        if (--ticksToSearch <= 0) {
            ticksToSearch = SEARCH_INTERVAL;
            search(level);
        }
        if (machines.isEmpty()) {
            return;
        }
        Map<MachineKind, Float> speeds = new EnumMap<>(MachineKind.class);
        float savedFuel = TimeRiverEffect.savedFuel(formation);
        for (Machine machine : machines) {
            if (machine.body.works(level)) {
                int ticks = machine.body.hasten(level,
                        speeds.computeIfAbsent(machine.kind, kind -> effect.speedOf(formation, kind)) - 1);
                machine.body.giveFuel(savedFuel * (1 + ticks)); // The game also gave it a tick
            }
        }
    }

    // SEARCH

    /** Keeps the closest machines to the centre. */
    private void search(ServerLevel level) {
        Map<BlockEntity, Machine> known = machines.stream()
                .collect(Collectors.toMap(machine -> machine.body.block(), Function.identity()));
        machines = blocksIn(level, formation.shape()).stream()
                .sorted(Comparator.comparingDouble(block -> block.getBlockPos().distSqr(formation.shape().core())))
                .limit(effect.machinesOf(formation))
                .filter(this::isFastestFor)
                .map(block -> known.containsKey(block) ? known.get(block) : new Machine(block))
                .toList();
    }

    private static List<BlockEntity> blocksIn(ServerLevel level, FormationShape shape) {
        List<BlockEntity> found = new ArrayList<>();
        int radius = shape.blockReach();
        for (int x = SectionPos.blockToSectionCoord(shape.core().getX() - radius);
                x <= SectionPos.blockToSectionCoord(shape.core().getX() + radius); x++) {
            for (int z = SectionPos.blockToSectionCoord(shape.core().getZ() - radius);
                    z <= SectionPos.blockToSectionCoord(shape.core().getZ() + radius); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk != null) {
                    chunk.getBlockEntities().values().stream()
                            .filter(block -> block.getBlockState().is(MACHINES)
                                    && shape.contains(block.getBlockPos().getCenter()))
                            .forEach(found::add);
                }
            }
        }
        return found;
    }

    private boolean isFastestFor(BlockEntity block) {
        return FormationManager.isStrongestAt(formation, block.getBlockPos().getCenter(),
                one -> TimeRiverEffect.speedOf(one, block));
    }
}
