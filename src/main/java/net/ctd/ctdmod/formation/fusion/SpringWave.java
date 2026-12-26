package net.ctd.ctdmod.formation.fusion;

import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.effect.PlantGrowth;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.Queue;

/** Spring: waves leave both centres and make the plants they meet one stage larger. */
final class SpringWave implements FusionTicker {
    /** @param reach of the wave when it meets it */
    private record Plant(BlockPos pos, double reach) {
    }

    private final Fusion fusion;
    private final FourSeasonsPower power;
    private final long since;
    /** The plants of the next wave, the first it meets first. */
    private final Queue<Plant> plants = new PriorityQueue<>(Comparator.comparingDouble(Plant::reach));
    /** Where to look for them, or {@code null} when it is not time to. */
    @Nullable
    private ZoneSections sections;

    SpringWave(Fusion fusion, FourSeasonsPower power, long since) {
        this.fusion = fusion;
        this.power = power;
        this.since = since;
    }

    @Override
    public void tick(ServerLevel level) {
        float age = power.waveAge(level.getGameTime() - since);
        float untilNext = age < 0 ? -age : power.waveSeconds() * SharedConstants.TICKS_PER_SECOND - age;
        if (untilNext <= FourSeasonsPower.GATHER_TICKS) {
            gather(level, (int) untilNext);
        } else {
            sections = null;
            grow(level, FourSeasonsPower.waveReach(age));
        }
    }

    /** Searches as late as possible, one section per tick if there is time for it. */
    private void gather(ServerLevel level, int ticksLeft) {
        if (sections == null) {
            sections = new ZoneSections(fusion.zones());
            plants.clear();
        }
        if (sections.left() < ticksLeft) {
            return;
        }
        MergedZones zones = fusion.zones();
        for (int count = Mth.positiveCeilDiv(sections.left(), ticksLeft); count > 0; count--) {
            sections.search(level, PlantGrowth::canGrow, pos -> plants.add(new Plant(pos, reachOf(zones, pos))));
        }
    }

    private static double reachOf(MergedZones zones, BlockPos pos) {
        return Math.min(reachIn(zones.first(), pos), reachIn(zones.second(), pos));
    }

    private static double reachIn(FormationShape zone, BlockPos pos) {
        return zone.distanceFromCore(pos.getX() + 0.5, pos.getZ() + 0.5) / zone.reach();
    }

    private void grow(ServerLevel level, float reach) {
        while (!plants.isEmpty() && plants.peek().reach() <= reach) {
            BlockPos pos = plants.remove().pos();
            if (level.isLoaded(pos) && PlantGrowth.canGrow(level.getBlockState(pos))) {
                PlantGrowth.growOneStage(level, pos);
            }
        }
    }
}
