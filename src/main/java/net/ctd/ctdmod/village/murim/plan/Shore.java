package net.ctd.ctdmod.village.murim.plan;

import java.util.Optional;
import java.util.stream.IntStream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** The land of a harbour: it comes down gently to a quay, and then there is the sea. Rows are those of the main street, from what stands at its end. */
public final class Shore implements Ground {
    /** The shore is looked for this far behind a place and before it. */
    private static final int BEFORE = 24;
    private static final int BEYOND = 36;
    private static final int LOOK = 4;
    /** Where the land and the sea are looked at, on both sides of the street, and from the edge of the quay. */
    private static final int[] ASIDE = {-28, 0, 28};
    private static final int[] INLAND = {28, 44, 60, 80};
    private static final int[] OFFSHORE = {10, 22, 36};
    /** The sea is this deep there, or it is a pond. */
    private static final int DEEP = 3;
    /** Places that may not be. */
    private static final int SHOALS = 2;
    private static final int BAD = 1;
    /** The land may be this high: behind that there would be a cliff. */
    private static final int CLIFF = 22;
    /** The land goes up by one in so many rows, at most, from the quay. */
    private static final double SLOPE = 4;
    /** What is moored goes no further. */
    private static final int MOORINGS = 36;

    private final VillageSize size;
    private final VillageSize.Quay quay;
    private final Ground natural;
    private final Ground land;
    private final BlockPos origin;
    private final Direction along;
    private final int level;
    private final double effort;

    private Shore(VillageSize size, Ground natural, Ground land, BlockPos origin, Direction along, int level, double effort) {
        this.size = size;
        this.quay = size.quay().orElseThrow();
        this.natural = natural;
        this.land = land;
        this.origin = origin;
        this.along = along;
        this.level = level;
        this.effort = effort;
    }

    /** Around this place, if the sea is on that side of it. */
    public static Optional<Shore> fit(VillageSize size, Ground natural, BlockPos centre, Direction along, int driest) {
        return IntStream.iterate(-BEFORE, far -> far <= BEYOND, far -> far + LOOK).filter(far -> isWet(natural, centre.relative(along, far), along, driest)).boxed().findFirst().flatMap(far -> {
            int half = size.quay().orElseThrow().depth() / 2;
            Shore shore = new Shore(size, natural, natural, centre.relative(along, far + half - size.street() + 1).atY(0), along, driest, 0);
            return shore.effort(driest).map(effort -> new Shore(size, natural, natural, shore.origin, along, driest, effort));
        });
    }

    private static boolean isWet(Ground natural, BlockPos at, Direction along, int driest) {
        double sum = 0;
        for (int s : ASIDE) {
            BlockPos beside = at.relative(along.getClockWise(), s / 2);
            sum += natural.height(beside.getX(), beside.getZ());
        }
        return sum / ASIDE.length < driest - 1;
    }

    /** How much of the land has to be moved, or none if there is no sea there, or no land. */
    private Optional<Double> effort(int driest) {
        int shoals = 0;
        int bad = 0;
        double sum = 0;
        for (int s : ASIDE) {
            for (int row : OFFSHORE) {
                shoals += natural(last() + row, s) > driest - DEEP ? 1 : 0;
            }
            for (int row : INLAND) {
                double height = natural(last() - row, s);
                bad += height < driest - 1 || height > driest + CLIFF ? 1 : 0;
                sum += Math.abs(height - driest);
            }
        }
        return shoals > SHOALS || bad > BAD ? Optional.empty() : Optional.of(sum);
    }

    private double natural(int row, int aside) {
        BlockPos at = spot(row, aside);
        return natural.height(at.getX(), at.getZ());
    }

    /** The same, its land shaped for a village. */
    public Shore soften(Relief relief, int driest) {
        BlockPos middle = spot(last() / 2, 0);
        return new Shore(size, natural, relief.soften(middle, size.street() / 2, driest), origin, along, level, effort);
    }

    public double effort() {
        return effort;
    }

    /** All that such a village may touch. */
    public BoundingBox bounds() {
        return BoundingBox.fromCorners(spot(-size.behind(), -size.aside()), spot(last() + MOORINGS, size.aside()));
    }

    private BlockPos spot(int row, int aside) {
        return origin.relative(along, row).relative(along.getClockWise(), aside);
    }

    int first() {
        return last() - quay.depth() + 1;
    }

    /** The edge of the quay. */
    int last() {
        return size.street() - 1;
    }

    int half() {
        return quay.half();
    }

    int level() {
        return level;
    }

    Road street(int half, int[] drift) {
        return new Road(origin, along, half, drift);
    }

    private int row(int x, int z) {
        return (x - origin.getX()) * along.getStepX() + (z - origin.getZ()) * along.getStepZ();
    }

    @Override
    public double height(int x, int z) {
        int row = row(x, z);
        return row >= first() ? level : Mth.clamp(land.height(x, z), level, level + (first() - row) / SLOPE);
    }

    @Override
    public double floor(int x, int z) {
        return natural.height(x, z);
    }

    @Override
    public boolean isSea(int x, int z) {
        return row(x, z) > last();
    }
}
