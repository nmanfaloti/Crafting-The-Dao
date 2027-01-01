package net.ctd.ctdmod.village.murim.plan;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;

/** The lights of a village, kept by squares: whether one is near is asked for each stone of the streets. */
final class Lights {
    private final int reach;
    private final Map<Long, List<BlockPos>> squares = new HashMap<>();

    /** @param reach how far one of them is seen */
    Lights(int reach) {
        this.reach = reach;
    }

    void add(BlockPos light) {
        squares.computeIfAbsent(square(light, 0, 0), key -> new ArrayList<>()).add(light);
    }

    boolean reach(BlockPos at) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                for (BlockPos light : squares.getOrDefault(square(at, x, z), List.of())) {
                    if (light.distManhattan(at) <= reach) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private long square(BlockPos at, int x, int z) {
        return VillagePlan.column(Math.floorDiv(at.getX(), reach) + x, Math.floorDiv(at.getZ(), reach) + z);
    }
}
