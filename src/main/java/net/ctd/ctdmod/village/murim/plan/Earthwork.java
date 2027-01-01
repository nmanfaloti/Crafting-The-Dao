package net.ctd.ctdmod.village.murim.plan;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.IntPredicate;
import java.util.stream.Stream;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * How the land is shaped for a village that found no place: its ground first, then what joins it to the land around, a gentle slope where
 * they are close and walls with a ledge over each of them where they are not. Places nothing.
 */
public final class Earthwork {
    /** The land is shaped this far from the ground of the village, at most. */
    static final int BAND = 25;
    /** What is left between two houses is filled when it is no wider than twice this. */
    private static final int GAP = 20;
    /** Distances are known for squares of this side. */
    private static final int CELL = 2;
    private static final int NONE = -1;
    private static final byte FREE = Byte.MAX_VALUE;
    private static final byte GENTLE = 1;
    private static final byte STEEP = 2;
    private static final byte WATER = 3;

    /**
     * What becomes of a column.
     *
     * @param level of the village near there
     * @param slack how far from it the land may stay
     */
    public record Cell(int level, int slack) {
        public boolean isVillage() {
            return slack == 0;
        }

        /** @param natural the land as it was */
        public int height(int natural) {
            return slack == FREE ? natural : Mth.clamp(natural, level - slack, level + slack);
        }
    }

    private final VillageStyle.Earth shape;
    private final Ground natural;
    private final Ground shaped;
    private final int driest;
    private final BoundingBox bounds;
    private final short[] levels;
    private final byte[] slacks;
    /** The squares, a little further than what is shaped. */
    private final int west;
    private final int north;
    private final int columns;
    private final int rows;

    /**
     * @param natural the land as it is @param shaped as the village sees it
     * @param driest  lowest ground that is not under water
     * @param limit   no further than this
     */
    public Earthwork(VillagePlan plan, VillageStyle.Earth shape, Ground natural, Ground shaped, int driest, BoundingBox limit) {
        this.shape = shape;
        this.natural = natural;
        this.shaped = shaped;
        this.driest = driest;
        BoundingBox village = BoundingBox.encapsulatingPositions(plan.ways().keySet().stream().map(BlockPos::of).toList()).orElseThrow();
        for (VillagePlan.Placed placed : plan.buildings()) {
            if (placed.footing() != VillagePlan.Footing.WILD) {
                village.encapsulate(placed.box());
            }
        }
        BoundingBox around = village.inflatedBy(shape.margin() + BAND + CELL);
        west = around.minX();
        north = around.minZ();
        columns = around.getXSpan() / CELL + 1;
        rows = around.getZSpan() / CELL + 1;
        bounds = new BoundingBox(Math.max(west, limit.minX()), 0, Math.max(north, limit.minZ()), Math.min(around.maxX(), limit.maxX()), 0, Math.min(around.maxZ(), limit.maxZ()));
        levels = new short[bounds.getXSpan() * bounds.getZSpan()];
        slacks = new byte[levels.length];
        shape(ground(plan));
    }

    /** What of it is shaped, if any. */
    public Optional<Cell> cell(int x, int z) {
        if (x < bounds.minX() || x > bounds.maxX() || z < bounds.minZ() || z > bounds.maxZ()) {
            return Optional.empty();
        }
        int i = index(x, z);
        return slacks[i] == NONE ? Optional.empty() : Optional.of(new Cell(levels[i], slacks[i]));
    }

    /** The same village, its trees on the new ground. Those further would not know how high they are. */
    public VillagePlan settle(VillagePlan plan) {
        return new VillagePlan(plan.buildings().stream().flatMap(placed -> placed.footing() == VillagePlan.Footing.WILD ? settle(placed).stream() : Stream.of(placed)).toList(),
                plan.ways(), plan.fixtures(), plan.entrance(), plan.square());
    }

    private Optional<VillagePlan.Placed> settle(VillagePlan.Placed tree) {
        BlockPos trunk = tree.box().getCenter();
        return cell(trunk.getX(), trunk.getZ()).filter(Cell::isVillage).map(cell -> {
            int up = cell.level() + 1 - tree.corner().getY();
            return new VillagePlan.Placed(tree.id(), tree.building(), tree.corner().above(up), tree.front(), tree.box().moved(0, up, 0), cell.level(), tree.door().above(up), false, VillagePlan.Footing.OVER);
        });
    }

    /** All that it may touch. */
    public BoundingBox bounds() {
        return bounds;
    }

    private int index(int x, int z) {
        return (x - bounds.minX()) * bounds.getZSpan() + z - bounds.minZ();
    }

    /** The squares that become the ground of the village: around all of it, and what is left in between. */
    private boolean[] ground(VillagePlan plan) {
        boolean[] built = new boolean[columns * rows];
        plan.ways().keySet().forEach(column -> built[square(BlockPos.getX(column), BlockPos.getZ(column))] = true);
        for (VillagePlan.Placed placed : plan.buildings()) {
            if (placed.footing() != VillagePlan.Footing.WILD) {
                for (int x = placed.box().minX(); x <= placed.box().maxX(); x++) {
                    for (int z = placed.box().minZ(); z <= placed.box().maxZ(); z++) {
                        built[square(x, z)] = true;
                    }
                }
            }
        }
        int[] house = nearest(i -> built[i]);
        int[] out = nearest(i -> distance(i, house[i]) * CELL > GAP);
        boolean[] ground = new boolean[built.length];
        for (int i = 0; i < ground.length; i++) {
            ground[i] = distance(i, house[i]) * CELL <= shape.margin() || out[i] == NONE || distance(i, out[i]) * CELL > GAP - shape.margin();
        }
        return ground;
    }

    private void shape(boolean[] ground) {
        int[] nearest = nearest(i -> ground[i]);
        byte[] slopes = new byte[ground.length];
        for (int i = 0; i < ground.length; i++) {
            slopes[i] = ground[i] ? 0 : slope(i, nearest[i]);
        }
        for (int x = bounds.minX(); x <= bounds.maxX(); x++) {
            for (int z = bounds.minZ(); z <= bounds.maxZ(); z++) {
                int i = index(x, z);
                int square = square(x, z);
                if (shaped.isSea(x, z)) {
                    slacks[i] = NONE;
                    continue;
                }
                if (ground[square]) {
                    levels[i] = (short) Math.round(shaped.height(x, z));
                    continue;
                }
                int edgeX = west + nearest[square] / rows * CELL;
                int edgeZ = north + nearest[square] % rows * CELL;
                double far = Math.max(1, Math.sqrt(Mth.square(x - edgeX) + Mth.square(z - edgeZ)) - 1);
                levels[i] = (short) Math.round(shaped.height(edgeX, edgeZ));
                slacks[i] = far > BAND ? NONE : switch (slopes[square]) {
                    case GENTLE -> (byte) Math.round(far);
                    case STEEP -> (byte) (shape.step() * Mth.ceil(far / shape.ledge()));
                    default -> FREE;
                };
            }
        }
    }

    /** What joins the ground of the village to this square. @param edge the nearest square of that ground */
    private byte slope(int square, int edge) {
        double far = distance(square, edge);
        int edgeX = west + edge / rows * CELL;
        int edgeZ = north + edge % rows * CELL;
        // Where a slope that starts there would have to meet the land
        double land = natural.height(edgeX + (int) Math.round((square / rows - edge / rows) / far * shape.step()), edgeZ + (int) Math.round((square % rows - edge % rows) / far * shape.step()));
        if (land < driest - 1) {
            // A quay: the water stays
            return WATER;
        }
        return Math.abs(land - shaped.height(edgeX, edgeZ)) > shape.step() ? STEEP : GENTLE;
    }

    private int square(int x, int z) {
        return (x - west) / CELL * rows + (z - north) / CELL;
    }

    private double distance(int one, int other) {
        return other == NONE ? Double.MAX_VALUE : Math.sqrt(Mth.square(one / rows - other / rows) + Mth.square(one % rows - other % rows));
    }

    /** For each square, the nearest of these, or about. */
    private int[] nearest(IntPredicate among) {
        int[] nearest = new int[columns * rows];
        Arrays.setAll(nearest, i -> among.test(i) ? i : NONE);
        for (int x = 0; x < columns; x++) {
            for (int z = 0; z < rows; z++) {
                learn(nearest, x, z, -1, 0);
                learn(nearest, x, z, 0, -1);
                learn(nearest, x, z, -1, -1);
                learn(nearest, x, z, -1, 1);
            }
        }
        for (int x = columns - 1; x >= 0; x--) {
            for (int z = rows - 1; z >= 0; z--) {
                learn(nearest, x, z, 1, 0);
                learn(nearest, x, z, 0, 1);
                learn(nearest, x, z, 1, 1);
                learn(nearest, x, z, 1, -1);
            }
        }
        return nearest;
    }

    /** From the square on this side. */
    private void learn(int[] nearest, int x, int z, int sideX, int sideZ) {
        int otherX = x + sideX;
        int otherZ = z + sideZ;
        if (otherX < 0 || otherZ < 0 || otherX >= columns || otherZ >= rows) {
            return;
        }
        int known = nearest[otherX * rows + otherZ];
        int here = x * rows + z;
        if (known != NONE && distance(here, known) < distance(here, nearest[here])) {
            nearest[here] = known;
        }
    }
}
