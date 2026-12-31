package net.ctd.ctdmod.village.murim.plan;

import java.util.function.IntBinaryOperator;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.util.Mth;

/** The height of the ground: known every few blocks, smooth between. */
public final class Relief {
    private static final int STEP = 12;

    private final IntBinaryOperator source;
    private final Long2IntOpenHashMap known = new Long2IntOpenHashMap();

    /** @param source tells the highest block of ground at x and z */
    public Relief(IntBinaryOperator source) {
        this.source = source;
    }

    double height(int x, int z) {
        int column = Mth.floorDiv(x, STEP);
        int row = Mth.floorDiv(z, STEP);
        return Mth.lerp2((double) Mth.positiveModulo(x, STEP) / STEP, (double) Mth.positiveModulo(z, STEP) / STEP,
                corner(column, row), corner(column + 1, row), corner(column, row + 1), corner(column + 1, row + 1));
    }

    private int corner(int column, int row) {
        return known.computeIfAbsent(VillagePlan.column(column, row), key -> source.applyAsInt(column * STEP, row * STEP));
    }
}
