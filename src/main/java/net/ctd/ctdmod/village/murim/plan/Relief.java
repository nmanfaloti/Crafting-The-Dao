package net.ctd.ctdmod.village.murim.plan;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntBinaryOperator;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/** The height of the ground: known every few blocks, smooth between. */
public final class Relief implements Ground {
    private static final int STEP = 12;
    /** To soften it, the ground is seen as the mean of this many steps around, and comes that much closer to its level. */
    private static final int SOFT = 2;
    private static final double KEPT = 0.4;
    private static final double MOST = 4;

    private final IntBinaryOperator source;
    private final Long2IntOpenHashMap known = new Long2IntOpenHashMap();

    /** @param source tells the highest block of ground at x and z */
    public Relief(IntBinaryOperator source) {
        this.source = source;
    }

    /**
     * A land like this one, but where a village can go anywhere: nearly level, and dry.
     *
     * @param reach how far around this place its level is looked for
     */
    public Relief soften(BlockPos centre, int reach, int driest) {
        List<Double> heights = new ArrayList<>();
        for (int x = -reach; x <= reach; x += STEP) {
            for (int z = -reach; z <= reach; z += STEP) {
                heights.add(Math.max(driest, height(centre.getX() + x, centre.getZ() + z)));
            }
        }
        heights.sort(null);
        double level = heights.get(heights.size() / 2);
        return new Relief((x, z) -> {
            double sum = 0;
            for (int i = -SOFT; i <= SOFT; i++) {
                for (int j = -SOFT; j <= SOFT; j++) {
                    sum += Math.max(driest, height(x + i * STEP, z + j * STEP));
                }
            }
            double mean = sum / Mth.square(2 * SOFT + 1);
            return (int) Math.max(driest, Math.round(level + Mth.clamp((mean - level) * KEPT, -MOST, MOST)));
        });
    }

    @Override
    public double height(int x, int z) {
        int column = Mth.floorDiv(x, STEP);
        int row = Mth.floorDiv(z, STEP);
        return Mth.lerp2((double) Mth.positiveModulo(x, STEP) / STEP, (double) Mth.positiveModulo(z, STEP) / STEP,
                corner(column, row), corner(column + 1, row), corner(column, row + 1), corner(column + 1, row + 1));
    }

    private int corner(int column, int row) {
        return known.computeIfAbsent(VillagePlan.column(column, row), key -> source.applyAsInt(column * STEP, row * STEP));
    }
}
