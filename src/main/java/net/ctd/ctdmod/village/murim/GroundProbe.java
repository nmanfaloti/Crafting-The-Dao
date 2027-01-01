package net.ctd.ctdmod.village.murim;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * The height of the ground before it exists, read from what the terrain is drawn from. The game prepares its whole machine again for each
 * column; here it is prepared once, and only looks where the ground should be.
 */
final class GroundProbe {
    /** How far over the guess the ground may be. */
    private static final int ABOVE = 24;

    private final DensityFunction density;
    /** The terrain is drawn at the corners of cells of this size, and smooth between them. */
    private final int width;
    private final int height;
    private final int lowest;
    private final int highest;

    GroundProbe(RandomState noise, NoiseSettings settings) {
        Map<DensityFunction, DensityFunction> known = new HashMap<>();
        this.density = noise.router().finalDensity().mapAll(function -> known.computeIfAbsent(function, GroundProbe::remember));
        this.width = settings.getCellWidth();
        this.height = settings.getCellHeight();
        this.lowest = settings.minY();
        this.highest = lowest + settings.height();
    }

    private static DensityFunction remember(DensityFunction function) {
        if (function instanceof DensityFunctions.MarkerOrMarked marked) {
            StringRepresentable type = marked.type();
            return switch (type.getSerializedName()) {
                case "flat_cache", "cache_2d" -> new Column(marked.wrapped());
                default -> marked.wrapped();
            };
        }
        return function;
    }

    /** The highest block of ground near this place. @param guess about how high it is */
    int height(int x, int z, int guess) {
        int column = Mth.floorDiv(x, width) * width;
        int row = Mth.floorDiv(z, width) * width;
        int y = Math.min(highest, Mth.floorDiv(guess + ABOVE, height) * height);
        double over = density(column, y, row);
        while (over > 0 && y < highest) {
            y += height;
            over = density(column, y, row);
        }
        while (y > lowest) {
            double under = density(column, y - height, row);
            if (under > 0) {
                return y - height + Mth.ceil(height * under / (under - over)) - 1;
            }
            over = under;
            y -= height;
        }
        return lowest;
    }

    private double density(int x, int y, int z) {
        return density.compute(new DensityFunction.SinglePointContext(x, y, z));
    }

    /** What does not change with the height is only worked out once for each column. */
    private static final class Column implements DensityFunction.SimpleFunction {
        private final DensityFunction source;
        private boolean isKnown;
        private int x;
        private int z;
        private double value;

        private Column(DensityFunction source) {
            this.source = source;
        }

        @Override
        public double compute(FunctionContext at) {
            if (!isKnown || at.blockX() != x || at.blockZ() != z) {
                x = at.blockX();
                z = at.blockZ();
                value = source.compute(new SinglePointContext(x, 0, z));
                isKnown = true;
            }
            return value;
        }

        @Override
        public double minValue() {
            return source.minValue();
        }

        @Override
        public double maxValue() {
            return source.maxValue();
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            throw new UnsupportedOperationException("Never saved");
        }
    }
}
