package net.ctd.ctdmod.village.murim.plan;

import java.util.function.IntBinaryOperator;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.util.Mth;

/** The height of the ground. It is guessed every few blocks, and the guess is set right by some measures, far apart: each one is dear. */
public final class Relief {
    private static final int GUESSED = 8;
    private static final int MEASURED = 32;

    private final Grid guesses;
    private final Grid errors;

    /** Both tell the highest block of ground at x and z. */
    public Relief(IntBinaryOperator guess, IntBinaryOperator measure) {
        guesses = new Grid(GUESSED, guess);
        errors = new Grid(MEASURED, (x, z) -> measure.applyAsInt(x, z) - guess.applyAsInt(x, z));
    }

    double height(int x, int z) {
        return guesses.at(x, z) + errors.at(x, z);
    }

    /** Known at each step, smooth between. */
    private record Grid(int step, IntBinaryOperator source, Long2IntOpenHashMap known) {
        private Grid(int step, IntBinaryOperator source) {
            this(step, source, new Long2IntOpenHashMap());
        }

        private double at(int x, int z) {
            int column = Mth.floorDiv(x, step);
            int row = Mth.floorDiv(z, step);
            return Mth.lerp2((double) Mth.positiveModulo(x, step) / step, (double) Mth.positiveModulo(z, step) / step,
                    corner(column, row), corner(column + 1, row), corner(column, row + 1), corner(column + 1, row + 1));
        }

        private int corner(int column, int row) {
            return known.computeIfAbsent(VillagePlan.column(column, row), key -> source.applyAsInt(column * step, row * step));
        }
    }
}
