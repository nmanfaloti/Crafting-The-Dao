package net.ctd.ctdmod.client.render.formation.fusion;

import net.ctd.ctdmod.formation.ZoneBlocks;
import net.ctd.ctdmod.formation.fusion.FourSeasonsPower;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** The machines in the zones of the seasons, for snow or heat to be drawn on them. It only looks from time to time. */
final class SeasonMachines {
    private static final int SEARCH_TICKS = 2 * SharedConstants.TICKS_PER_SECOND;

    private record Found(List<BlockPos> places, Level level, long time) {
        boolean isRecent(Level now) {
            return level == now && Math.abs(now.getGameTime() - time) < SEARCH_TICKS;
        }
    }

    /** By the centre of one of both formations. */
    private final Map<BlockPos, Found> known = new HashMap<>();

    /** @param most in each zone */
    List<BlockPos> in(FusionPair pair, int most) {
        Level level = pair.first().level();
        Found found = known.get(pair.first().core());
        if (found == null || !found.isRecent(level)) {
            known.values().removeIf(old -> !old.isRecent(level));
            found = new Found(Stream.of(pair.zones().first(), pair.zones().second())
                    .flatMap(zone -> ZoneBlocks.find(level, zone,
                            block -> block.getBlockState().is(FourSeasonsPower.MACHINES)).stream().limit(most))
                    .map(BlockEntity::getBlockPos).distinct().toList(), level, level.getGameTime());
            known.put(pair.first().core(), found);
        }
        return found.places();
    }
}
