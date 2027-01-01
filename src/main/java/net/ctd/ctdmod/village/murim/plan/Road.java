package net.ctd.ctdmod.village.murim.plan;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** A street or a lane. t goes along it, s across it, to its right. It may drift to one side as it goes, but climbs slowly. */
final class Road {
    /** Rows between two steps. */
    private static final int LANDING = 3;
    /** How far from the ground it may pass. */
    private static final double OFF = 5;
    /** It climbs once it is this far. */
    private static final double LATE = 0.7;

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

    /** The height of the ground between these rows, about. */
    int level(Ground relief, int from, int to) {
        double sum = 0;
        for (int t = from; t <= to; t++) {
            sum += ground(relief, t);
        }
        return (int) Math.round(sum / (to - from + 1));
    }

    /**
     * Follows the ground, from a flat part.
     *
     * @param level    height of the flat part
     * @param from     its first row
     * @param to       its last one
     * @param shortest what it must be long of at least: it ends where it cannot stay close to the ground
     */
    boolean settle(Ground relief, int level, int from, int to, int driest, int shortest) {
        for (int t = from; t <= to; t++) {
            y[t] = Math.max(driest, level);
            if (isOff(relief, t)) {
                return false;
            }
        }
        length = climb(relief, to, 1, driest);
        return length >= shortest && climb(relief, from, -1, driest) < 0;
    }

    /** Makes these rows level, and follows the ground again from there. @return whether it could */
    boolean flatten(Ground relief, int from, int to, int driest) {
        for (int t = from; t <= to; t++) {
            y[t] = y[from];
        }
        length = climb(relief, to, 1, driest);
        return length > to;
    }

    void cut(int rows) {
        length = Math.min(length, rows);
    }

    /** @return the row where it had to stop */
    private int climb(Ground relief, int from, int way, int driest) {
        int last = from;
        int t = from + way;
        for (; t >= 0 && t < y.length; t += way) {
            double ground = ground(relief, t);
            y[t] = y[t - way];
            if (Math.abs(ground - y[t]) > LATE && Math.abs(t - last) >= LANDING) {
                // Low land is filled rather than left under water
                y[t] = Math.max(driest, y[t] + (ground > y[t] ? 1 : -1));
                last = t;
            }
            if (isOff(relief, t)) {
                break;
            }
        }
        return t;
    }

    private boolean isOff(Ground relief, int t) {
        return Math.abs(ground(relief, t) - y[t]) > OFF;
    }

    private double ground(Ground relief, int t) {
        BlockPos middle = at(t, drift[t]);
        return relief.height(middle.getX(), middle.getZ());
    }
}
