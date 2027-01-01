package net.ctd.ctdmod.village.murim.plan;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/** The floor of a village on stilts: nearly level, over the water and the mud, and a little higher where the land comes up to it. */
public final class Deck implements Ground {
    private static final int STEP = 12;
    /** Over the lowest dry ground: some air is left between the water and the planks. */
    private static final int OVER = 1;

    /** Most of the land is under it, not half: the hills would come through. */
    private static final double MOST = 0.6;
    /** The land is seen as the mean of this many steps around, and the floor comes that much closer to its level. */
    private static final int SOFT = 2;
    private static final double KEPT = 0.5;
    private static final double FURTHEST = 5;
    /** A hill that comes this far through it is cut half way. */
    private static final double HIGHEST = 6;

    private final Ground natural;
    private final int level;
    /** Over all the land, that it follows from afar. */
    private final Relief floor;
    private final int deepest;

    /** @param reach how far around this place the land is looked at @param driest lowest ground that is not under water */
    public Deck(Ground natural, BlockPos centre, int reach, VillageSize.Stilts stilts, int driest) {
        this.natural = natural;
        this.deepest = stilts.deepest();
        List<Double> heights = new ArrayList<>();
        for (int x = -reach; x <= reach; x += STEP) {
            for (int z = -reach; z <= reach; z += STEP) {
                heights.add(natural.height(centre.getX() + x, centre.getZ() + z));
            }
        }
        heights.sort(null);
        this.level = Math.max(driest + OVER, (int) Math.round(heights.get((int) (heights.size() * MOST))) + stilts.rise());
        this.floor = new Relief((x, z) -> {
            double sum = 0;
            for (int i = -SOFT; i <= SOFT; i++) {
                for (int j = -SOFT; j <= SOFT; j++) {
                    sum += natural.height(x + i * STEP, z + j * STEP);
                }
            }
            double off = sum / Mth.square(2 * SOFT + 1) + stilts.rise() - level;
            return (int) Math.max(driest + OVER, Math.round(level + Mth.clamp(off * KEPT, -FURTHEST, FURTHEST)));
        });
    }

    /** Where the stilts would be too long, or the hill too high, there is nothing to stand on. */
    @Override
    public double height(int x, int z) {
        double land = natural.height(x, z);
        double over = floor.height(x, z);
        double bump = Math.max(0, land + 1 - over);
        return land < over - deepest || bump > HIGHEST ? land : over + bump * KEPT;
    }

    @Override
    public double floor(int x, int z) {
        return natural.height(x, z);
    }
}
