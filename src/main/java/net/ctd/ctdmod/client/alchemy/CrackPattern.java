package net.ctd.ctdmod.client.alchemy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentMap;

import com.google.common.collect.MapMaker;

import net.ctd.ctdmod.alchemy.CauldronTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;

/**
 * Cracks drawn on the belly of a cauldron, pixel by pixel (16 to a block), one for each point of durability it can lose.
 * They are all on the side the player sees when the repair starts, and follow the shape the cauldron collides
 * with, which is cut from its model.
 *
 * @param cracks the pixels of each crack
 */
public record CrackPattern(List<List<Pixel>> cracks) {
    /**
     * @param x     place of the pixel, in pixels from the corner of the core block
     * @param at    how far along the crack: 0 in its middle, 1 at its ends
     * @param rim   beside the crack itself, only darkened
     * @param faces the sides that are in the open
     */
    public record Pixel(int x, int y, int z, float at, boolean rim, List<Direction> faces) {
    }

    private static final int PIXELS = 16;
    /** Half the length of a crack, in pixels. */
    private static final int HALF_LENGTH = 5;
    /** Sides from which a pattern can be seen. */
    private static final int SIDES = 16;
    /** The cracks spread this far on both sides of the middle, in radians. */
    private static final float SPREAD = 1.15f;
    /** Each crack is this share of the width further than the last: they never line up. */
    private static final float GOLDEN = 0.618034f;
    /** How far up and down they spread, in pixels. */
    private static final int SCATTER = 4;
    /** Handles, spouts and feet stick out of the belly by more than this, in pixels: no crack goes on them. */
    private static final int RELIEF = 2;
    private static final int DIRECTIONS = 64;
    /** The shape of a cauldron that is a single block. */
    private static final List<AABB> PLAIN = List.of(new AABB(1 / 16.0, 0, 1 / 16.0, 15 / 16.0, 14 / 16.0, 15 / 16.0));

    /** The body of a tier, cut once, and the patterns drawn on it so far. */
    private record Known(Shape shape, CrackPattern[] sides) {
        static Known of(CauldronTier tier) {
            return new Known(new Shape(tier.collision().body().isEmpty() ? PLAIN : tier.collision().body()), new CrackPattern[SIDES]);
        }
    }

    private static final ConcurrentMap<CauldronTier, Known> KNOWN = new MapMaker().weakKeys().makeMap();

    /** @param towards angle of the player around the cauldron, in radians */
    public static CrackPattern of(CauldronTier tier, float towards) {
        Known known = KNOWN.computeIfAbsent(tier, Known::of);
        CrackPattern[] sides = known.sides;
        int side = Math.floorMod(Math.round(towards / Mth.TWO_PI * SIDES), SIDES);
        if (sides[side] == null) {
            sides[side] = draw(known.shape, tier.durability(), Mth.TWO_PI * side / SIDES);
        }
        return sides[side];
    }

    private static CrackPattern draw(Shape shape, int count, float towards) {
        List<List<Pixel>> cracks = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cracks.add(crack(shape, i, towards));
        }
        return new CrackPattern(cracks);
    }

    /** A jagged line down the belly. */
    private static List<Pixel> crack(Shape shape, int number, float towards) {
        RandomSource random = RandomSource.create(number * 7919L + 31);
        Map<BlockPos, Float> line = new LinkedHashMap<>();
        float middle = shape.belly + random.nextInt(2 * SCATTER + 1) - SCATTER;
        float angle = towards + SPREAD * (2 * Mth.frac(0.35f + number * GOLDEN) - 1);
        Map<BlockPos, Float> rim = new LinkedHashMap<>();
        for (int way : new int[] {1, -1}) {
            walk(shape, random, line, rim, angle, middle, way);
        }
        rim.keySet().removeAll(line.keySet());
        List<Pixel> pixels = new ArrayList<>();
        rim.forEach((at, along) -> pixels.add(new Pixel(at.getX(), at.getY(), at.getZ(), along, true, shape.openFaces(at))));
        line.forEach((at, along) -> pixels.add(new Pixel(at.getX(), at.getY(), at.getZ(), along, false, shape.openFaces(at))));
        return pixels;
    }

    /**
     * Follows the crack from its middle to one end, in zigzags of a few pixels.
     *
     * @param way up or down
     */
    private static void walk(Shape shape, RandomSource random, Map<BlockPos, Float> line, Map<BlockPos, Float> rim, float angle, float from, int way) {
        int side = 0;
        int lean = random.nextBoolean() ? 1 : -1;
        int straight = 1 + random.nextInt(3);
        for (int step = 0; step <= HALF_LENGTH; step++) {
            int y = Math.round(from) + way * step;
            int next = side;
            if (straight-- == 0) {
                next += lean;
                straight = 1 + random.nextInt(2);
                if (random.nextInt(3) == 0) {
                    lean = -lean;
                }
            }
            float along = (float) step / HALF_LENGTH;
            float radius = Math.max(1, shape.radius(y));
            // from one step to the next without a gap, not even a corner
            int first = Math.min(side, next);
            int last = Math.max(side, next);
            for (int at = first - 1; at <= last + 1; at++) {
                BlockPos hit = shape.hit(angle + at / radius, y);
                if (hit != null) {
                    (at < first || at > last ? rim : line).putIfAbsent(hit, along);
                }
            }
            side = next;
        }
    }

    /** The body of a cauldron, cut in pixels. */
    private static final class Shape {
        private static final float CENTER = PIXELS / 2f;
        private final Set<BlockPos> filled = new HashSet<>();
        private final Map<Integer, Integer> radii = new LinkedHashMap<>();
        private final int reach;
        /** Height of its widest part, over the bottom of the core block. */
        final int belly;

        Shape(List<AABB> boxes) {
            for (AABB box : boxes) {
                BlockPos.betweenClosed(low(box.minX), low(box.minY), low(box.minZ), low(box.maxX) - 1, low(box.maxY) - 1, low(box.maxZ) - 1)
                        .forEach(pos -> filled.add(pos.immutable()));
            }
            reach = filled.stream().mapToInt(pos -> Math.max(Math.abs(pos.getX() - PIXELS / 2), Math.abs(pos.getZ() - PIXELS / 2)))
                    .max().orElse(0) + 2;
            int top = filled.stream().mapToInt(BlockPos::getY).max().orElse(0);
            for (int y = 0; y <= top; y++) {
                radii.put(y, usualRadius(y));
            }
            int widest = radii.values().stream().mapToInt(Integer::intValue).max().orElse(0);
            belly = (int) Math.round(radii.entrySet().stream().filter(row -> row.getValue() >= widest - 1)
                    .mapToInt(Map.Entry::getKey).average().orElse(PIXELS / 2.0));
        }

        private static int low(double blocks) {
            return (int) Math.round(blocks * PIXELS);
        }

        float radius(int y) {
            return radii.getOrDefault(y, 0);
        }

        /** Radius of the belly at this height, in most directions: what sticks out here and there does not count. */
        private int usualRadius(int y) {
            int[] found = new int[DIRECTIONS];
            for (int i = 0; i < DIRECTIONS; i++) {
                found[i] = Math.max(0, outermost(Mth.TWO_PI * i / DIRECTIONS, y, reach));
            }
            Arrays.sort(found);
            return found[DIRECTIONS / 2];
        }

        private int outermost(float angle, int y, int from) {
            for (int r = from; r >= 0; r--) {
                if (filled.contains(at(angle, y, r))) {
                    return r;
                }
            }
            return -1;
        }

        private static BlockPos at(float angle, int y, float r) {
            return new BlockPos(Mth.floor(CENTER + r * Mth.cos(angle)), y, Mth.floor(CENTER + r * Mth.sin(angle)));
        }

        /** The pixel of the belly in this direction, or {@code null} where there is none in the open. */
        BlockPos hit(float angle, int y) {
            int usual = Math.round(radius(y));
            int out = outermost(angle, y, reach);
            return usual == 0 || out < 0 || Math.abs(out - usual) > RELIEF ? null : at(angle, y, out);
        }

        List<Direction> openFaces(BlockPos pos) {
            return Arrays.stream(Direction.values()).filter(side -> !filled.contains(pos.relative(side))).toList();
        }
    }
}
