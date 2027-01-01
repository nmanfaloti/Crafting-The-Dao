package net.ctd.ctdmod.village.murim.plan;

import java.util.Optional;
import java.util.stream.IntStream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** The land of a harbour: it comes down gently to a quay, and then there is the sea, or a river. Rows are those of the main street, from what stands at its end. */
public final class Shore implements Ground {
    /** The shore is looked for this far behind a place and before it. */
    private static final int BEFORE = 24;
    private static final int BEYOND = 36;
    private static final int LOOK = 4;
    /** Where the land is looked at, on both sides of the street, and from the edge of the quay. */
    private static final int[] ASIDE = {-28, 0, 28};
    private static final int[] INLAND = {28, 44, 60, 80};
    /** The sea is this deep there, or it is a pond. */
    private static final int DEEP = 3;
    /** One place in so many may not be, no more. */
    private static final int SHOALS = 4;
    private static final int BAD = 1;
    /** The land may be this high: behind that there would be a cliff. */
    private static final int CLIFF = 22;
    /** The land goes up by one in so many rows, at most, from the quay. */
    private static final double SLOPE = 4;
    /** The same along a canal: a square opens on its street. */
    private static final double GENTLE = 8;
    /** What is level on both sides of the streets along a canal: what stands at its end is wider. */
    private static final int MARGIN = 4;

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
        return IntStream.iterate(-BEFORE, far -> far <= BEYOND, far -> far + LOOK).filter(far -> isWet(natural, centre.relative(along, far), along, size.quay().orElseThrow().aside() / 2, driest)).boxed().findFirst().flatMap(far -> {
            Shore shore = new Shore(size, natural, natural, centre.relative(along, far + size.quay().orElseThrow().beyond() - size.street()).atY(0), along, driest, 0);
            return shore.effort(driest).map(effort -> new Shore(size, natural, natural, shore.origin, along, driest, effort));
        });
    }

    private static boolean isWet(Ground natural, BlockPos at, Direction along, int aside, int driest) {
        double sum = 0;
        for (int side = -1; side <= 1; side++) {
            BlockPos beside = at.relative(along.getClockWise(), side * aside);
            sum += natural.height(beside.getX(), beside.getZ());
        }
        return sum / 3 < driest - 1;
    }

    /** How much of the land has to be moved, or none if there is no sea there, or no land. */
    private Optional<Double> effort(int driest) {
        int shoals = 0;
        int bad = 0;
        double sum = 0;
        for (int side = -1; side <= 1; side++) {
            for (int row : quay.offshore()) {
                shoals += natural(last() + row, side * quay.aside()) > driest - DEEP ? 1 : 0;
            }
        }
        for (int s : ASIDE) {
            for (int row : INLAND) {
                double height = natural(last() - row, s);
                bad += height < driest - 1 || height > driest + CLIFF ? 1 : 0;
                sum += Math.abs(height - driest);
            }
        }
        return shoals * SHOALS > 3 * quay.offshore().size() || bad > BAD ? Optional.empty() : Optional.of(sum);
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
        return BoundingBox.fromCorners(spot(-size.behind(), -size.aside()), spot(last() + quay.offshore().stream().mapToInt(Integer::intValue).max().orElseThrow(), size.aside()));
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

    private int aside(int x, int z) {
        return (x - origin.getX()) * along.getClockWise().getStepX() + (z - origin.getZ()) * along.getClockWise().getStepZ();
    }

    /** How far it is from what must be level: the quay, and all that is along a canal. */
    private int past(int row, int aside) {
        int inland = first() - row;
        return size.canal().map(canal -> Math.min(inland, Math.max(-row - size.behind(), Math.abs(aside) - canal.widest() - MARGIN))).orElse(inland);
    }

    @Override
    public double height(int x, int z) {
        int past = past(row(x, z), aside(x, z));
        return past <= 0 ? level : Mth.clamp(land.height(x, z), level, level + past / (size.canal().isPresent() ? GENTLE : SLOPE));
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
