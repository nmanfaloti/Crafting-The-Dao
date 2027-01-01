package net.ctd.ctdmod.village.murim.plan;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/**
 * The land of a village on a slope: level tiers across its main street, the highest first, that stairs join. Each one stops at once, over
 * the next. Rows are those of the main street, from what stands at its end.
 */
public final class Tiers implements Ground {
    /** Where the land is looked at: this far on both sides of the street, and behind its end. */
    private static final int[] ASIDE = {-40, -14, 14, 40};
    private static final int BEHIND = 20;
    /** A slope is worth this much more than flat land, for each block it goes down. */
    private static final double SLOPE = 0.15;
    /** A place in the water counts as much as this many blocks. */
    private static final double WET = 4;

    /** @param first its first row @param last its last one, over the next tier @param lane the row of its lane */
    public record Tier(int first, int last, int level, int lane, boolean hasSquare) {
    }

    private final BlockPos origin;
    private final Direction along;
    private final List<Tier> tiers;
    private final double effort;

    private Tiers(BlockPos origin, Direction along, List<Tier> tiers, double effort) {
        this.origin = origin;
        this.along = along;
        this.tiers = List.copyOf(tiers);
        this.effort = effort;
    }

    /** As close to the land as they can be there. @param along the way down @param driest lowest level */
    public static Tiers fit(VillageSize size, List<VillageSize.Tier> wanted, Ground natural, BlockPos centre, Direction along, int driest) {
        int length = wanted.stream().mapToInt(VillageSize.Tier::depth).sum();
        BlockPos origin = centre.relative(along, size.shift() - length / 2);
        VillageSize.Tiers limits = size.tiers().orElseThrow();
        double[] means = new double[wanted.size()];
        // Over the last one
        int[] rises = new int[wanted.size()];
        int first = 0;
        for (int i = 0; i < means.length; i++) {
            int last = first + wanted.get(i).depth() - 1;
            means[i] = rows(i, first, last).stream().mapToDouble(row -> mean(natural, origin, along, row)).average().orElseThrow();
            first = last + 1;
        }
        for (int i = means.length - 2; i >= 0; i--) {
            rises[i] = rises[i + 1] + Mth.clamp((int) Math.round(means[i] - means[i + 1]), limits.lowest(), limits.highest());
        }
        double base = 0;
        for (int i = 0; i < means.length; i++) {
            base += (means[i] - rises[i]) / means.length;
        }
        int lowest = Math.max(driest, (int) Math.round(base));
        List<Tier> tiers = new ArrayList<>();
        double effort = -SLOPE * rises[0];
        first = 0;
        for (int i = 0; i < means.length; i++) {
            VillageSize.Tier tier = wanted.get(i);
            int last = first + tier.depth() - 1;
            tiers.add(new Tier(first, last, lowest + rises[i], first + tier.lane(), tier.hasSquare()));
            effort += effort(natural, origin, along, rows(i, first, last), lowest + rises[i], driest) / means.length;
            first = last + 1;
        }
        return new Tiers(origin, along, tiers, effort);
    }

    private static List<Integer> rows(int tier, int first, int last) {
        return tier == 0 ? List.of(-BEHIND, last) : List.of(first, (first + last) / 2, last);
    }

    private static double mean(Ground natural, BlockPos origin, Direction along, int row) {
        double sum = 0;
        for (int s : ASIDE) {
            sum += natural.height(x(origin, along, row, s), z(origin, along, row, s));
        }
        return sum / ASIDE.length;
    }

    private static double effort(Ground natural, BlockPos origin, Direction along, List<Integer> rows, int level, int driest) {
        double sum = 0;
        for (int row : rows) {
            for (int s : ASIDE) {
                double height = natural.height(x(origin, along, row, s), z(origin, along, row, s));
                sum += Math.abs(height - level) + (height < driest ? WET : 0);
            }
        }
        return sum / rows.size() / ASIDE.length;
    }

    private static int x(BlockPos origin, Direction along, int row, int aside) {
        return origin.getX() + along.getStepX() * row + along.getClockWise().getStepX() * aside;
    }

    private static int z(BlockPos origin, Direction along, int row, int aside) {
        return origin.getZ() + along.getStepZ() * row + along.getClockWise().getStepZ() * aside;
    }

    /** How much of the land has to be moved: the less, the better. */
    public double effort() {
        return effort;
    }

    public List<Tier> all() {
        return tiers;
    }

    Tier square() {
        return tiers.stream().filter(Tier::hasSquare).findFirst().orElseThrow();
    }

    /** The main street, with its stairs. */
    Road street(int half) {
        Road street = new Road(origin, along, half, new int[tiers.getLast().last() + 1]);
        for (int t = 0; t < street.y.length; t++) {
            Tier tier = at(t);
            street.y[t] = tier.level() + flight(t);
        }
        return street;
    }

    /** How high the stairs still are over the tier they come down to, at this row of the street. */
    private int flight(int row) {
        Tier tier = at(row);
        return tier.first() == 0 ? 0 : Math.max(0, tiers.get(tiers.indexOf(tier) - 1).level() - tier.level() - 1 - (row - tier.first()));
    }

    /** Whether there are stairs at this row of the street: the last step lies on the tier. */
    boolean isFlight(int row) {
        return flight(row) > 0 || row > 0 && flight(row - 1) > 0;
    }

    private Tier at(int row) {
        return tiers.stream().filter(tier -> row <= tier.last()).findFirst().orElse(tiers.getLast());
    }

    @Override
    public double height(int x, int z) {
        return at((x - origin.getX()) * along.getStepX() + (z - origin.getZ()) * along.getStepZ()).level();
    }
}
