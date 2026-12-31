package net.ctd.ctdmod.village.murim.plan;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

import net.ctd.ctdmod.village.murim.plan.VillagePlan.Fitting;
import net.ctd.ctdmod.village.murim.plan.VillagePlan.Fixture;
import net.ctd.ctdmod.village.murim.plan.VillagePlan.Placed;
import net.ctd.ctdmod.village.murim.plan.VillagePlan.Surface;
import net.ctd.ctdmod.village.murim.plan.VillagePlan.Way;
import net.ctd.ctdmod.village.murim.plan.VillageSize.Wanted;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Chooses where everything goes in a village, and builds nothing. A main street comes from the dojo, lanes leave it, and each building
 * takes the first free place along them.
 */
public final class VillagePlanner {
    /** Half the width of the main street and of a lane, their middle row aside. */
    private static final int STREET = 3;
    private static final int LANE = 1;
    /** The square lies on both sides of the first lane, this far and this deep. */
    private static final int SQUARE = 8;
    private static final int SQUARE_DEPTH = 14;
    /** What a lane is worth making for. */
    private static final int SHORTEST = 10;
    /** The end of the main street is not paved. */
    private static final float PAVED = 0.85f;
    private static final int LEAST_DRIFT = 2;
    private static final int MOST_DRIFT = 4;
    private static final double BEND = 14;
    /** The ground may be this much higher or lower under a building than where it is built. */
    private static final double UNEVEN = 5;
    /** And the street before it. */
    private static final int THRESHOLD = 2;
    private static final int VARIANTS = 3;
    /** Between two lights, and the furthest that anyone may be from one. */
    private static final int LIT = 8;
    private static final int DARK = 10;
    private static final int LINE = 4;
    private static final int GARDEN_TRIES = 12;

    private final VillageStyle style;
    private final VillageSize size;
    private final Function<ResourceLocation, VillageBuilding> buildings;
    private final Function<ResourceLocation, Vec3i> sizes;
    private final Relief relief;
    private final int driest;
    private final RandomSource random;

    /** @param sizes of the templates @param driest lowest ground to build on */
    public VillagePlanner(VillageStyle style, VillageSize size, Function<ResourceLocation, VillageBuilding> buildings, Function<ResourceLocation, Vec3i> sizes, Relief relief, int driest, RandomSource random) {
        this.style = style;
        this.size = size;
        this.buildings = buildings;
        this.sizes = sizes;
        this.relief = relief;
        this.driest = driest;
        this.random = random;
    }

    /** Tries each way the main street can go. */
    public Optional<VillagePlan> plan(BlockPos centre) {
        for (Direction along : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
            Optional<VillagePlan> plan = new Draft(centre, along).draw();
            if (plan.isPresent()) {
                return plan;
            }
        }
        return Optional.empty();
    }

    /** One try. */
    private final class Draft {
        private final BlockPos centre;
        private final Direction along;
        private final List<Placed> placed = new ArrayList<>();
        private final Map<Long, Way> ways = new LinkedHashMap<>();
        /** Where nothing may stand: the streets, and the way to the doors. */
        private final Set<Long> kept = new HashSet<>();
        private final Set<Long> square = new HashSet<>();
        private final List<Fixture> fixtures = new ArrayList<>();
        private final List<BlockPos> lights = new ArrayList<>();
        private final Map<String, List<ResourceLocation>> bags = new HashMap<>();
        private final List<Road> lanes = new ArrayList<>();
        private Road street;
        private BlockPos heart;
        private int people;

        private Draft(BlockPos centre, Direction along) {
            this.centre = centre;
            this.along = along;
        }

        private Optional<VillagePlan> draw() {
            people = size.people().sample(random);
            if (!trace()) {
                return Optional.empty();
            }
            for (Wanted wanted : size.wanted()) {
                if (random.nextFloat() >= wanted.chance()) {
                    continue;
                }
                String kind = Util.getRandom(wanted.kinds(), random);
                for (int left = wanted.count().sample(random); left > 0; left--) {
                    if (!build(kind, wanted.spot()) && wanted.needed()) {
                        return Optional.empty();
                    }
                }
            }
            light();
            return Optional.of(new VillagePlan(List.copyOf(placed), ways, List.copyOf(fixtures), street.at(street.length() - 1, street.drift[street.length() - 1]), heart));
        }

        // THE STREETS

        private boolean trace() {
            int middle = Mth.randomBetweenInclusive(random, size.street() * 2 / 5, size.street() / 2);
            street = new Road(centre.relative(along, -size.street() / 2), along, STREET, drift(size.street()));
            BlockPos start = street.at(0, 0);
            if (!street.settle(relief, (int) Math.round(relief.height(start.getX(), start.getZ())), middle - SQUARE, middle + SQUARE, driest, street.length())) {
                return false;
            }
            int paved = (int) (street.length() * PAVED);
            for (int t = 0; t < street.length(); t++) {
                for (int s = -STREET; s <= STREET; s++) {
                    way(street.at(t, street.drift[t] + s), t < paved ? Surface.PAVED : Surface.PATH, true);
                }
            }
            boolean right = random.nextBoolean();
            for (int i = 0; i < size.lanes(); i++, right = !right) {
                // The first at the square, the others share what is left of the street
                int t = i == 0 ? middle : middle + SQUARE + (street.length() - middle - SQUARE) * i / size.lanes();
                if (!lane(t, right, i == 0) && i == 0) {
                    return false;
                }
            }
            heart = lanes.getFirst().at(SQUARE_DEPTH / 2, 0);
            return true;
        }

        private int[] drift(int length) {
            double most = Mth.randomBetweenInclusive(random, LEAST_DRIFT, MOST_DRIFT) * (random.nextBoolean() ? 1 : -1);
            int[] drift = new int[length];
            for (int t = 0; t < length; t++) {
                drift[t] = (int) Math.round(most * Math.sin(t / BEND));
            }
            return drift;
        }

        private boolean lane(int t, boolean right, boolean hasSquare) {
            Direction out = right ? street.right : street.right.getOpposite();
            BlockPos start = street.at(t, street.drift[t]).relative(out, STREET + 1);
            Road lane = new Road(start, out, LANE, new int[size.lane()]);
            if (!lane.settle(relief, start.getY(), 0, hasSquare ? SQUARE_DEPTH : 0, driest, hasSquare ? SQUARE_DEPTH + SHORTEST : SHORTEST)) {
                return false;
            }
            if (hasSquare) {
                for (int a = 0; a < SQUARE_DEPTH; a++) {
                    for (int b = -SQUARE; b <= SQUARE; b++) {
                        BlockPos at = lane.at(a, b);
                        way(at, Surface.PAVED, false);
                        square.add(VillagePlan.column(at.getX(), at.getZ()));
                    }
                }
                // The street may drift away from it
                for (int b = -SQUARE; b <= SQUARE; b++) {
                    for (int a = -MOST_DRIFT; a < 0; a++) {
                        way(lane.at(a, b), Surface.PAVED, false);
                    }
                }
            }
            for (int a = 0; a < lane.length(); a++) {
                for (int b = -LANE; b <= LANE; b++) {
                    way(lane.at(a, b), hasSquare && a < SQUARE_DEPTH ? Surface.PAVED : Surface.PATH, true);
                }
            }
            lanes.add(lane);
            return true;
        }

        private void way(BlockPos at, Surface surface, boolean keep) {
            long column = VillagePlan.column(at.getX(), at.getZ());
            ways.putIfAbsent(column, new Way(at.getY(), surface));
            if (keep) {
                kept.add(column);
            }
        }

        // THE BUILDINGS

        private boolean build(String kind, VillageSize.Spot spot) {
            for (int i = 0; i < VARIANTS; i++) {
                ResourceLocation id = next(kind);
                VillageBuilding building = buildings.apply(id);
                Vec3i volume = sizes.apply(building.template());
                boolean done = switch (spot) {
                    case END -> stand(id, building, volume, street.at(-1, street.drift[0]), along, street.y[0]);
                    case SQUARE -> front(id, building, volume, lanes.getFirst(), 0, SQUARE_DEPTH - 1, true);
                    case LANE_END -> lanes.stream().anyMatch(lane -> stand(id, building, volume, lane.at(lane.length(), 0), lane.along.getOpposite(), lane.y[lane.length() - 1])) || along(id, building, volume);
                    case STREET -> front(id, building, volume, street, 1, street.length() - 1, false) || along(id, building, volume);
                    case LANE -> along(id, building, volume);
                    case GARDEN -> garden(id, building, volume);
                };
                if (done) {
                    return true;
                }
            }
            return false;
        }

        /** All are drawn before the same comes back. */
        private ResourceLocation next(String kind) {
            List<ResourceLocation> bag = bags.computeIfAbsent(kind, key -> new ArrayList<>());
            if (bag.isEmpty()) {
                bag.addAll(shuffled(style.buildings().getOrDefault(kind, List.of())));
            }
            if (bag.isEmpty()) {
                throw new IllegalStateException("This kind of village has no " + kind);
            }
            return bag.removeLast();
        }

        private <T> List<T> shuffled(List<T> all) {
            List<T> copy = new ArrayList<>(all);
            Util.shuffle(copy, random);
            return copy;
        }

        private boolean along(ResourceLocation id, VillageBuilding building, Vec3i volume) {
            return shuffled(lanes).stream().anyMatch(lane -> front(id, building, volume, lane, 0, lane.length() - 1, false));
        }

        /** The first free place on either side of a road, between these rows. */
        private boolean front(ResourceLocation id, VillageBuilding building, Vec3i volume, Road road, int from, int to, boolean onSquare) {
            boolean first = random.nextBoolean();
            for (int door = from; door <= to; door++) {
                for (int side : first ? new int[] {1, -1} : new int[] {-1, 1}) {
                    // Seen from the road, its left is on the right
                    boolean grows = side < 0;
                    int low = grows ? door - building.door() : door + building.door() - volume.getX() + 1;
                    int high = low + volume.getX() - 1;
                    if (low < from || high > to) {
                        continue;
                    }
                    int edge = 0;
                    boolean isLevel = true;
                    for (int t = low; t <= high; t++) {
                        edge = t == low ? road.drift[t] * side : Math.max(edge, road.drift[t] * side);
                        isLevel &= Math.abs(road.y[t] - road.y[door]) <= THRESHOLD - 1;
                    }
                    edge += road.half + 1;
                    Direction front = side > 0 ? road.right.getOpposite() : road.right;
                    if (isLevel && stand(id, building, volume, road.at(door, side * (edge + 1)), front, road.y[door], onSquare)) {
                        verge(road, low, high, door, side, edge);
                        return true;
                    }
                }
            }
            return false;
        }

        /** Between the road and the houses. */
        private void verge(Road road, int low, int high, int door, int side, int edge) {
            boolean paved = ways.get(column(road.at(door, road.drift[door]))).surface() == Surface.PAVED;
            for (int t = low; t <= high; t++) {
                boolean isWay = Math.abs(t - door) <= 1;
                for (int s = road.drift[t] * side + road.half + 1; s <= edge; s++) {
                    way(road.at(t, s * side), paved ? Surface.PAVED : isWay ? Surface.PATH : Surface.VERGE, isWay);
                }
            }
        }

        private boolean stand(ResourceLocation id, VillageBuilding building, Vec3i volume, BlockPos door, Direction front, int road) {
            return stand(id, building, volume, door, front, road, false);
        }

        /** @param door the middle of its front row @param road the height of the ground before it */
        private boolean stand(ResourceLocation id, VillageBuilding building, Vec3i volume, BlockPos door, Direction front, int road, boolean onSquare) {
            BlockPos corner = door.relative(front.getCounterClockWise(), -building.door()).relative(front, 1 - volume.getZ());
            BoundingBox box = box(corner, front, volume, 0);
            BlockPos middle = box.getCenter();
            int ground = road + Mth.clamp((int) Math.round(relief.height(middle.getX(), middle.getZ()) - road), -1, 1);
            if (onSquare) {
                ground = road;
            }
            if (!isFree(box, onSquare) || !isEven(box, ground)) {
                return false;
            }
            boolean isHome = building.homes() > 0 && people > 0;
            if (isHome) {
                people -= building.homes();
            }
            corner = corner.atY(ground + 1 - building.sunk());
            placed.add(new Placed(id, building, corner, front, box(corner, front, volume, corner.getY()), ground, door.relative(front).atY(road), isHome, false));
            return true;
        }

        private boolean garden(ResourceLocation id, VillageBuilding building, Vec3i volume) {
            for (int i = 0; i < GARDEN_TRIES; i++) {
                BlockPos corner = street.at(random.nextInt(street.length()), Mth.randomBetweenInclusive(random, -size.lane(), size.lane()));
                BoundingBox box = box(corner, Direction.SOUTH, volume, 0);
                double height = relief.height(corner.getX(), corner.getZ());
                if (height >= driest && isFree(box.inflatedBy(1), false)) {
                    BlockPos at = corner.atY((int) Math.round(height) + 1 - building.sunk());
                    placed.add(new Placed(id, building, at, Direction.SOUTH, box(at, Direction.SOUTH, volume, at.getY()), at.getY() - 1, at, false, true));
                    return true;
                }
            }
            return false;
        }

        private static BoundingBox box(BlockPos corner, Direction front, Vec3i volume, int y) {
            BlockPos other = corner.relative(front.getCounterClockWise(), volume.getX() - 1).relative(front, volume.getZ() - 1);
            return BoundingBox.fromCorners(corner.atY(y), other.atY(y + volume.getY() - 1));
        }

        /** An alley is left on each side. */
        private boolean isFree(BoundingBox box, boolean onSquare) {
            for (Placed other : placed) {
                if (box.minX() - 1 <= other.box().maxX() && box.maxX() + 1 >= other.box().minX() && box.minZ() - 1 <= other.box().maxZ() && box.maxZ() + 1 >= other.box().minZ()) {
                    return false;
                }
            }
            for (int x = box.minX(); x <= box.maxX(); x++) {
                for (int z = box.minZ(); z <= box.maxZ(); z++) {
                    long column = VillagePlan.column(x, z);
                    if (kept.contains(column) || (onSquare ? !square.contains(column) : ways.containsKey(column))) {
                        return false;
                    }
                }
            }
            return true;
        }

        private boolean isEven(BoundingBox box, int ground) {
            for (int x : new int[] {box.minX(), (box.minX() + box.maxX()) / 2, box.maxX()}) {
                for (int z : new int[] {box.minZ(), (box.minZ() + box.maxZ()) / 2, box.maxZ()}) {
                    double height = relief.height(x, z);
                    if (height < driest || Math.abs(height - ground) > UNEVEN) {
                        return false;
                    }
                }
            }
            return true;
        }

        // THE LIGHTS

        private void light() {
            for (int t = LIT / 2; t < street.length(); t += LIT) {
                BlockPos left = street.at(t, street.drift[t] - STREET - 1);
                BlockPos right = street.at(t, street.drift[t] + STREET + 1);
                if (isBare(left) && isBare(right)) {
                    hang(t);
                }
            }
            for (Road lane : lanes) {
                for (int t = LIT; t < lane.length(); t += LIT) {
                    lamp(lane.at(t, LANE + 1), lane.at(t, -LANE - 1));
                }
            }
            // What is still dark
            for (Map.Entry<Long, Way> way : List.copyOf(ways.entrySet())) {
                BlockPos at = BlockPos.of(way.getKey()).atY(way.getValue().y());
                if (!isBuilt(at) && lights.stream().noneMatch(light -> light.distManhattan(at) <= DARK)) {
                    nearest(at).ifPresent(this::lamp);
                }
            }
        }

        /** A line of lanterns over the street. */
        private void hang(int t) {
            for (int s = -STREET - 1; s <= STREET + 1; s++) {
                BlockPos at = street.at(t, street.drift[t] + s);
                if (Math.abs(s) > STREET) {
                    way(at, Surface.VERGE, false);
                    kept.add(column(at));
                    for (int h = 1; h <= LINE; h++) {
                        fixtures.add(new Fixture(at.above(h), Fitting.POST));
                    }
                } else {
                    fixtures.add(new Fixture(at.above(LINE), street.right.getAxis() == Direction.Axis.X ? Fitting.LINE_X : Fitting.LINE_Z));
                }
            }
            lights.add(street.at(t, street.drift[t]).above(LINE));
        }

        /** At the first of these places that is free. */
        private void lamp(BlockPos... places) {
            for (BlockPos at : places) {
                if (isBare(at)) {
                    way(at, Surface.VERGE, true);
                    fixtures.add(new Fixture(at.above(), Fitting.LAMP));
                    lights.add(at);
                    return;
                }
            }
        }

        private Optional<BlockPos> nearest(BlockPos dark) {
            return BlockPos.findClosestMatch(dark, DARK / 2 + 1, 0, at -> {
                Way way = ways.get(column(at));
                return isBare(at) && (way != null || Direction.Plane.HORIZONTAL.stream().anyMatch(side -> ways.containsKey(column(at.relative(side)))));
            }).map(at -> {
                Way way = ways.get(column(at));
                return way == null ? at : at.atY(way.y());
            });
        }

        /** Whether something can be put there without being in the way. */
        private boolean isBare(BlockPos at) {
            return !kept.contains(column(at)) && !isBuilt(at);
        }

        private boolean isBuilt(BlockPos at) {
            return placed.stream().anyMatch(other -> at.getX() >= other.box().minX() && at.getX() <= other.box().maxX() && at.getZ() >= other.box().minZ() && at.getZ() <= other.box().maxZ());
        }

        private static long column(BlockPos at) {
            return VillagePlan.column(at.getX(), at.getZ());
        }
    }
}
