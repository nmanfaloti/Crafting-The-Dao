package net.ctd.ctdmod.village.murim.plan;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** A street or a lane. t goes along it, s across it, to its right. It may drift to one side as it goes, but climbs slowly. */
final class Road {
    /** Rows between two steps. */
    private static final int LANDING = 3;
    /** How far from the ground it may pass. */
    private static final double OFF = 4;

    final BlockPos origin;
    final Direction along;
    final Direction right;
    final int half;
    final int[] drift;
    final int[] y;
    private int length;

    /** @param drift of its middle, row by row */
    Road(BlockPos origin, Direction along, int half, int[] drift) {
        this.origin = origin;
        this.along = along;
        this.right = along.getClockWise();
        this.half = half;
        this.drift = drift;
        this.y = new int[drift.length];
        this.length = drift.length;
    }

    int length() {
        return length;
    }

    /** At the height of the road. */
    BlockPos at(int t, int s) {
        return origin.relative(along, t).relative(right, s).atY(y[Math.clamp(t, 0, y.length - 1)]);
    }

    /**
     * Follows the ground.
     *
     * @param start height of its first row
     * @param from  no step from this row
     * @param to    to this one
     * @param shortest what it must be long of at least: it ends where it cannot stay close to the ground, above the water
     */
    boolean settle(Relief relief, int start, int from, int to, int driest, int shortest) {
        int last = -LANDING;
        y[0] = start;
        for (int t = 0; t < y.length; t++) {
            BlockPos middle = at(t, drift[t]);
            double ground = relief.height(middle.getX(), middle.getZ());
            if (t > 0) {
                y[t] = y[t - 1];
                if (Math.abs(ground - y[t]) > 0.7 && t - last >= LANDING && (t < from || t > to)) {
                    y[t] += ground > y[t] ? 1 : -1;
                    last = t;
                }
            }
            if (Math.abs(ground - y[t]) > OFF || y[t] < driest) {
                length = t;
                return t >= shortest;
            }
        }
        return true;
    }
}
