package net.ctd.ctdmod.village.murim.plan;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** The wall of a town, row by row all around it. Its walk follows the ground, level in the towers and at the gates. */
final class Rampart {
    /** It goes this far on both sides of its middle: a parapet, the walk, and what looks at the enemy. */
    static final int HALF = 2;
    /** The same for the foot of a tower. */
    static final int BODY = 5;
    /** The ground may not come closer to the walk, nor be further under it. */
    private static final int LEAST = 3;
    private static final int MOST = 20;
    /** No more than one row in so many may be in the water. */
    private static final int DRY = 4;
    /** Times the towers and the walk are made to agree. */
    private static final int ROUNDS = 8;
    private static final int STEEPEST_RAMP = 10;

    /** @param walk height of the wall there */
    record Gate(BoundingBox box, int walk) {
    }

    /** @param at its middle, at the height of the walk @param one way to the next tower @param other to the one before */
    record Tower(BlockPos at, Direction one, Direction other) {
    }

    /** @param steps from the ground to the walk @param first row of the wall it opens on @param last one */
    record Ramp(List<BlockPos> steps, int first, int last) {
    }

    private final Ground relief;
    private final int height;
    private final int driest;
    private final List<Gate> gates;
    private final boolean isOpen;
    private final List<BlockPos> path = new ArrayList<>();
    private final List<Direction> inside = new ArrayList<>();
    private final List<Integer> corners = new ArrayList<>();
    private final int[] top;

    /** @param corners clockwise @param isOpen whether there is no wall between the first two */
    Rampart(Ground relief, List<BlockPos> corners, int height, int driest, List<Gate> gates, boolean isOpen) {
        this.relief = relief;
        this.height = height;
        this.driest = driest;
        this.gates = gates;
        this.isOpen = isOpen;
        for (int i = 0; i < corners.size(); i++) {
            BlockPos from = corners.get(i);
            BlockPos to = corners.get((i + 1) % corners.size());
            Direction way = Direction.fromDelta(Mth.sign(to.getX() - from.getX()), 0, Mth.sign(to.getZ() - from.getZ()));
            this.corners.add(path.size());
            for (int k = 0; k < from.distManhattan(to); k++) {
                path.add(from.relative(way, k));
                inside.add(way.getClockWise());
            }
        }
        top = new int[path.size()];
    }

    int rows() {
        return path.size();
    }

    /** At the height of the walk. @param across towards the town */
    BlockPos at(int row, int across) {
        return path.get(row).relative(inside.get(row), across).atY(top[row]);
    }

    boolean isGate(int row) {
        return gates.stream().anyMatch(gate -> gate.box().isInside(path.get(row).atY(gate.box().minY())));
    }

    /** Whether there is no wall there. */
    boolean isGap(int row) {
        return isOpen && row < corners.get(1) && !isTower(row);
    }

    boolean isTower(int row) {
        return corners.stream().anyMatch(corner -> distance(corner, row) <= BODY);
    }

    List<Tower> towers() {
        return corners.stream().map(corner -> new Tower(at(corner, 0), inside.get(corner).getCounterClockWise(), inside.get(Math.floorMod(corner - 1, rows())).getClockWise())).toList();
    }

    private int distance(int one, int other) {
        int far = Math.abs(one - other);
        return Math.min(far, rows() - far);
    }

    /** Finds the height of the walk. @return whether there is one */
    boolean settle() {
        int[] low = new int[rows()];
        int[] high = new int[rows()];
        int wet = 0;
        int[] walk = new int[rows()];
        for (int row = 0; row < rows(); row++) {
            low[row] = Integer.MAX_VALUE;
            high[row] = Integer.MIN_VALUE;
            int width = isTower(row) ? BODY : HALF;
            for (int across = -width; across <= width; across++) {
                BlockPos at = at(row, across);
                double ground = relief.height(at.getX(), at.getZ());
                low[row] = Math.min(low[row], Mth.floor(ground));
                high[row] = Math.max(high[row], Mth.ceil(ground));
            }
            wet += high[row] < driest && !isGap(row) ? 1 : 0;
            walk[row] = Math.max(high[row], driest) + height;
        }
        if (wet * DRY > rows()) {
            return false;
        }
        for (Gate gate : gates) {
            meet(walk, gate);
        }
        if (!level(walk)) {
            return false;
        }
        for (int row = 0; row < rows(); row++) {
            top[row] = walk[row];
            if (!isGate(row) && !isGap(row) && (top[row] - high[row] < LEAST || top[row] - low[row] > MOST)) {
                return false;
            }
        }
        return gates.stream().allMatch(this::isMet);
    }

    /** The walk comes down, or up, to a gate. */
    private void meet(int[] walk, Gate gate) {
        int[] far = new int[rows()];
        for (int row = 0; row < rows(); row++) {
            far[row] = gate.box().isInside(path.get(row).atY(gate.box().minY())) ? 0 : rows();
        }
        for (int i = 1; i < 2 * rows(); i++) {
            far[i % rows()] = Math.min(far[i % rows()], far[(i - 1) % rows()] + 1);
            int back = Math.floorMod(-i, rows());
            far[back] = Math.min(far[back], far[(back + 1) % rows()] + 1);
        }
        for (int row = 0; row < rows(); row++) {
            // The row next to the gate is at its height too
            int most = gate.walk() + Math.max(0, far[row] - 1);
            walk[row] = far[row] <= 1 ? most : Math.min(walk[row], most);
        }
    }

    private boolean isMet(Gate gate) {
        for (int row = 0; row < rows(); row++) {
            if (gate.box().isInside(path.get(row).atY(gate.box().minY())) && (top[row] != gate.walk() || top[(row + 1) % rows()] != gate.walk() || top[Math.floorMod(row - 1, rows())] != gate.walk())) {
                return false;
            }
        }
        return true;
    }

    /** Raises what is too low to be walked to, and makes the towers flat. */
    private boolean level(int[] walk) {
        for (int round = 0; round < ROUNDS; round++) {
            for (int i = 1; i < 2 * rows(); i++) {
                walk[i % rows()] = Math.max(walk[i % rows()], walk[(i - 1) % rows()] - 1);
                int back = Math.floorMod(-i, rows());
                walk[back] = Math.max(walk[back], walk[(back + 1) % rows()] - 1);
            }
            boolean isDone = true;
            for (int corner : corners) {
                int[] around = new int[2 * BODY + 3];
                Arrays.setAll(around, i -> Math.floorMod(corner - BODY - 1 + i, rows()));
                int most = Arrays.stream(around).map(row -> walk[row]).max().orElseThrow();
                for (int row : around) {
                    isDone &= walk[row] == most;
                    walk[row] = most;
                }
            }
            if (isDone) {
                return true;
            }
        }
        return false;
    }

    /** Stairs along the wall, from the ground of the town, that start at this row. */
    Optional<Ramp> ramp(int row) {
        BlockPos foot = at(row, HALF + 2);
        int ground = Math.max(driest, (int) Math.round(relief.height(foot.getX(), foot.getZ())));
        int rise = top[row] - ground;
        if (rise < 2 || rise > STEEPEST_RAMP || row + rise + 1 >= rows()) {
            return Optional.empty();
        }
        for (int i = row; i <= row + rise + 1; i++) {
            if (isGate(i) || isGap(i) || isTower(i) || top[i] != top[row] || inside.get(i) != inside.get(row)) {
                return Optional.empty();
            }
        }
        List<BlockPos> steps = new ArrayList<>();
        for (int i = 0; i <= rise; i++) {
            for (int across = 1; across <= 2; across++) {
                steps.add(at(row + i, HALF + across).atY(Math.min(ground + 1 + i, top[row])));
            }
        }
        return Optional.of(new Ramp(steps, row + rise - 1, row + rise));
    }
}
