package net.ctd.ctdmod.village.murim.plan;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import com.google.common.collect.Iterables;
import net.ctd.ctdmod.village.murim.plan.VillagePlan.Fitting;
import net.ctd.ctdmod.village.murim.plan.VillagePlan.Fixture;
import net.ctd.ctdmod.village.murim.plan.VillagePlan.Footing;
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
    /** What a lane is worth making for. */
    private static final int SHORTEST = 10;
    /** The main street may end where the land does not let it go on, once this part of it is done. */
    private static final float CUT = 0.75f;
    /** The end of the main street is not paved. */
    private static final float PAVED = 0.85f;
    private static final int LEAST_DRIFT = 2;
    private static final int MOST_DRIFT = 4;
    private static final double BEND = 14;
    /** The ground may be this much higher or lower under a building than where it is built. */
    private static final double UNEVEN = 5;
    /** And the street before it. */
    private static final int THRESHOLD = 2;
    /** Water up to this depth is filled to build on it. */
    private static final int SHALLOW = 2;
    /** What must be there does not always find its place at once. */
    private static final int DRAFTS = 3;
    private static final int VARIANTS = 3;
    /** Between two lights, and the furthest that anyone may be from one. */
    private static final int LIT = 8;
    private static final int DARK = 10;
    private static final int LINE = 4;
    private static final int GARDEN_TRIES = 12;
    /** A gate is this far from the first house of the main street, or a little more. */
    private static final int GATE_TRIES = 12;
    /** A hill may be this much higher or lower than the top of its stairs, and than the stairs themselves. */
    private static final double TOP = 2;
    private static final double SLOPE = 6;
    /** Around what stands on a terrace, and around that again, half as high. */
    private static final int UPPER = 3;
    private static final int LOWER = 3;
    /** The same where the ground is dug or filled for what a town cannot do without. */
    private static final double DUG = 8;
    /** The main street is level this far before a gate and after it. */
    private static final int APPROACH = 8;
    /** Rows of the main street that are as wide as what stands at its end, and the ways around it. */
    private static final int FORECOURT = 4;
    /** The wall can be closer or further on each side of this row. */
    private static final int FOLD = -12;
    /** The fields out of the wall are along a lane this far from it. */
    private static final int FIELDS = 21;
    /** The ground under a wall is looked at each so many rows, and one that is a little worse can be chosen. */
    private static final int LOOK = 8;
    private static final int LUCK = 4;
    /** Between two lights on the wall, and between two of its stairs. */
    private static final int WATCH = 10;
    private static final int RAMPS = 60;
    /** One merlon in so many has no cap. */
    private static final int CAPS = 3;
    /** From a pair of lights to the next, along the stairs. */
    private static final int FLIGHT = 6;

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

    /** Tries each way the main street can go. @param onHill whether what stands over the village needs a hill; there is no such village if nothing does */
    public Optional<VillagePlan> plan(BlockPos centre, boolean onHill) {
        if (onHill && size.mount().isEmpty()) {
            return Optional.empty();
        }
        for (Direction along : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
            for (int i = 0; i < DRAFTS; i++) {
                Optional<VillagePlan> plan = new Draft(centre, along, onHill).draw();
                if (plan.isPresent()) {
                    return plan;
                }
            }
        }
        return Optional.empty();
    }

    /** One try. */
    private final class Draft {
        private final BlockPos centre;
        private final Direction along;
        private final boolean onHill;
        private final List<Placed> placed = new ArrayList<>();
        private final Map<Long, Way> ways = new LinkedHashMap<>();
        /** Where nothing may stand: the streets, and the way to the doors. */
        private final Set<Long> kept = new HashSet<>();
        private final Set<Long> square = new HashSet<>();
        private final List<Fixture> fixtures = new ArrayList<>();
        private final List<BlockPos> lights = new ArrayList<>();
        private final Map<String, List<ResourceLocation>> bags = new HashMap<>();
        private final List<Road> lanes = new ArrayList<>();
        /** Behind the end of the main street, on both sides of it: the first one goes out of the town. */
        private final List<Road> alleys = new ArrayList<>();
        private final List<Road> fields = new ArrayList<>();
        private Road street;
        /** The row of the square. */
        private int middle;
        private BlockPos heart;
        private int people;

        private Draft(BlockPos centre, Direction along, boolean onHill) {
            this.centre = centre;
            this.along = along;
            this.onHill = onHill;
        }

        private Optional<VillagePlan> draw() {
            people = size.people().sample(random);
            // What stands at the end of the street is the hardest to place: the rest waits for it
            if (!trace() || !build(wanted -> wanted.spot() == VillageSize.Spot.END) || !size.town().map(this::enclose).orElse(true) || !branch() || !build(wanted -> wanted.spot() != VillageSize.Spot.END)) {
                return Optional.empty();
            }
            light();
            return Optional.of(new VillagePlan(List.copyOf(placed), ways, List.copyOf(fixtures), street.at(street.length() - 1, street.drift[street.length() - 1]), heart));
        }

        /** @return whether all that is needed among these is there */
        private boolean build(Predicate<Wanted> which) {
            for (Wanted wanted : size.wanted()) {
                if (!which.test(wanted) || random.nextFloat() >= wanted.chance()) {
                    continue;
                }
                String kind = Util.getRandom(wanted.kinds(), random);
                for (int left = wanted.count().sample(random); left > 0; left--) {
                    if (!build(kind, wanted.spot()) && wanted.needed()) {
                        return false;
                    }
                }
            }
            return true;
        }

        // THE STREETS

        private boolean trace() {
            int half = size.square().half();
            middle = row(size.lanes().getFirst());
            street = new Road(centre.relative(along, size.shift() - size.street() / 2), along, STREET, drift(size.street()));
            size.town().ifPresent(town -> Arrays.fill(street.drift, town.front() - APPROACH, street.drift.length, street.drift[town.front() - APPROACH]));
            int shortest = size.town().map(town -> town.front() + FIELDS + SHORTEST / 2).orElse((int) (street.length() * CUT));
            if (!street.settle(relief, street.level(relief, middle - half, middle + half), middle - half, middle + half, driest, Math.max(middle + half, shortest))
                    || !size.town().map(town -> street.flatten(relief, town.front() - APPROACH, town.front() + APPROACH, driest) && street.length() >= shortest).orElse(true)) {
                return false;
            }
            int paved = size.town().map(town -> town.front() + APPROACH).orElse((int) (street.length() * PAVED));
            for (int t = 0; t < street.length(); t++) {
                for (int s = -STREET; s <= STREET; s++) {
                    way(street.at(t, street.drift[t] + s), t < paved ? Surface.PAVED : Surface.PATH, true);
                }
            }
            return true;
        }

        private boolean branch() {
            boolean right = random.nextBoolean();
            for (int i = 0; i < size.lanes().size(); i++, right = !right) {
                VillageSize.Lane wanted = size.lanes().get(i);
                int t = i == 0 ? middle : row(wanted);
                if (t >= street.length()) {
                    continue;
                }
                if (!lane(street, t, right, i == 0) && i == 0) {
                    return false;
                }
                if (wanted.isBoth()) {
                    lane(street, t, !right, false);
                }
            }
            size.town().ifPresent(this::spread);
            heart = lanes.getFirst().at(size.square().depth() / 2, 0);
            return true;
        }

        private int row(VillageSize.Lane lane) {
            return Mth.randomBetweenInclusive(random, (int) (size.street() * lane.from()), (int) (size.street() * lane.to()));
        }

        private int[] drift(int length) {
            double most = Mth.randomBetweenInclusive(random, LEAST_DRIFT, MOST_DRIFT) * (random.nextBoolean() ? 1 : -1);
            int[] drift = new int[length];
            for (int t = 0; t < length; t++) {
                drift[t] = (int) Math.round(most * Math.sin(t / BEND));
            }
            return drift;
        }

        /** Leaves a road, until it comes to another. */
        private boolean lane(Road from, int t, boolean right, boolean hasSquare) {
            int half = size.square().half();
            int depth = hasSquare ? size.square().depth() : 0;
            Direction out = right ? from.right : from.right.getOpposite();
            BlockPos start = from.at(t, from.drift[t]).relative(out, from.half + 1);
            Road lane = new Road(start, out, LANE, new int[size.lane()]);
            if (!lane.settle(relief, start.getY(), 0, depth, driest, depth + SHORTEST)) {
                return false;
            }
            lane.cut(free(lane));
            if (lane.length() < depth + SHORTEST) {
                return false;
            }
            if (hasSquare) {
                for (int a = 0; a < depth; a++) {
                    for (int b = -half; b <= half; b++) {
                        BlockPos at = lane.at(a, b);
                        way(at, Surface.PAVED, false);
                        square.add(VillagePlan.column(at.getX(), at.getZ()));
                    }
                }
                // The street may drift away from it
                for (int b = -half; b <= half; b++) {
                    for (int a = -MOST_DRIFT; a < 0; a++) {
                        way(lane.at(a, b), Surface.PAVED, false);
                    }
                }
            }
            for (int a = 0; a < lane.length(); a++) {
                for (int b = -LANE; b <= LANE; b++) {
                    way(lane.at(a, b), a < depth ? Surface.PAVED : Surface.PATH, true);
                }
            }
            lanes.add(lane);
            return true;
        }

        /** Rows of a lane before another road, or before the wall. */
        private int free(Road lane) {
            // The first ones may touch the road it leaves
            for (int t = LANE + 1; t < lane.length(); t++) {
                for (int s = -LANE; s <= LANE; s++) {
                    if (ways.containsKey(column(lane.at(t, s)))) {
                        return t;
                    }
                    Way next = ways.get(column(lane.at(t, s).relative(lane.along, LANE + 1)));
                    if (next != null && next.surface() == Surface.WALL) {
                        return t;
                    }
                }
            }
            return lane.length();
        }

        private void way(BlockPos at, Surface surface, boolean keep) {
            long column = VillagePlan.column(at.getX(), at.getZ());
            ways.putIfAbsent(column, new Way(at.getY(), surface));
            if (keep) {
                kept.add(column);
            }
        }

        // THE TOWN

        /** The ways around the end of the street, the gates, and the wall. */
        private boolean enclose(VillageSize.Town town) {
            BoundingBox end = placed.getFirst().box();
            BlockPos middle = street.at(0, street.drift[0]);
            int aside = LANE + 2 + (street.right.getAxis() == Direction.Axis.X ? Math.max(end.maxX() - middle.getX(), middle.getX() - end.minX()) : Math.max(end.maxZ() - middle.getZ(), middle.getZ() - end.minZ()));
            for (int t = 0; t < FORECOURT; t++) {
                for (int s = -aside - LANE; s <= aside + LANE; s++) {
                    way(street.at(t, street.drift[0] + s), Surface.PAVED, true);
                }
            }
            int side = random.nextBoolean() ? 1 : -1;
            if (!alley(town, side * aside, true) && !alley(town, (side = -side) * aside, true) || !alley(town, -side * aside, false)) {
                return false;
            }
            Road way = alleys.getFirst();
            Optional<Rampart.Gate> gate = gate(town, town.gate(), street, town.front());
            Optional<Rampart.Gate> postern = gate(town, town.postern(), way, town.back() - 1);
            if (gate.isEmpty() || postern.isEmpty()) {
                return false;
            }
            alleys.forEach(alley -> alley.cut(town.back() - APPROACH));
            Rampart wall = new Rampart(relief, corners(town), town.height(), driest, List.of(gate.get(), postern.get()));
            if (!wall.settle()) {
                return false;
            }
            raise(town, wall);
            return true;
        }

        /** Goes along what stands at the end of the street, and then to the wall or through it. */
        private boolean alley(VillageSize.Town town, int side, boolean isOut) {
            int wall = town.back() - 1;
            Road alley = new Road(street.at(-1, street.drift[0] + side), along.getOpposite(), LANE, new int[isOut ? wall + VillageSize.Town.OUT : wall - Rampart.HALF - LANE]);
            if (!alley.settle(relief, street.y[0], 0, 0, driest, isOut ? alley.length() : SHORTEST) || isOut && (!alley.flatten(relief, wall - APPROACH, wall + APPROACH - 2, driest) || alley.length() < wall + APPROACH - 1)) {
                return false;
            }
            for (int t = 0; t < alley.length(); t++) {
                for (int s = -LANE; s <= LANE; s++) {
                    way(alley.at(t, s), t < FORECOURT ? Surface.PAVED : Surface.PATH, true);
                }
            }
            alleys.add(alley);
            return true;
        }

        /** Over a road, where it comes to the wall. */
        private Optional<Rampart.Gate> gate(VillageSize.Town town, String kind, Road road, int row) {
            ResourceLocation id = next(kind);
            VillageBuilding building = buildings.apply(id);
            Vec3i volume = sizes.apply(building.template());
            BlockPos door = road.at(row, road.drift[row]).relative(road.along, building.wall());
            BoundingBox box = box(corner(building, volume, door, road.along), road.along, volume, 0);
            if (!isWithin(box, road.y[row] - DUG, road.y[row] + DUG)) {
                return Optional.empty();
            }
            put(id, building, volume, door, road.along, road.y[row], road.y[row], Footing.THROUGH);
            return Optional.of(new Rampart.Gate(box, road.y[row] + town.height()));
        }

        /** Of the wall, clockwise. It is as far on each side as the land likes it to be. */
        private List<BlockPos> corners(VillageSize.Town town) {
            int[] right = {best(town, 1, FOLD, town.front()), best(town, 1, -town.back(), FOLD)};
            int[] left = {best(town, -1, FOLD, town.front()), best(town, -1, -town.back(), FOLD)};
            List<BlockPos> corners = new ArrayList<>(List.of(spot(town.front(), -left[0]), spot(town.front(), right[0])));
            if (right[0] != right[1]) {
                corners.addAll(List.of(spot(FOLD, right[0]), spot(FOLD, right[1])));
            }
            corners.addAll(List.of(spot(-town.back(), right[1]), spot(-town.back(), -left[1])));
            if (left[0] != left[1]) {
                corners.addAll(List.of(spot(FOLD, -left[1]), spot(FOLD, -left[0])));
            }
            return corners;
        }

        private int best(VillageSize.Town town, int side, int from, int to) {
            int best = 0;
            double least = Double.MAX_VALUE;
            for (int far : town.sides()) {
                double low = Double.MAX_VALUE;
                double high = -Double.MAX_VALUE;
                int wet = random.nextInt(LUCK);
                for (int t = from; t <= to; t += LOOK) {
                    BlockPos at = spot(t, side * far);
                    double height = relief.height(at.getX(), at.getZ());
                    low = Math.min(low, height);
                    high = Math.max(high, height);
                    wet += height < driest ? 1 : 0;
                }
                if (high - low + wet < least) {
                    least = high - low + wet;
                    best = far;
                }
            }
            return best;
        }

        /** From the main street, as if it were straight. */
        private BlockPos spot(int t, int s) {
            return street.origin.relative(along, t).relative(street.right, s).atY(0);
        }

        /** The wall, its towers, its lights and its stairs. */
        private void raise(VillageSize.Town town, Rampart wall) {
            for (Rampart.Tower tower : wall.towers()) {
                ResourceLocation id = next(town.tower());
                VillageBuilding building = buildings.apply(id);
                // Its doors are at its back and on its left
                Direction front = Direction.Plane.HORIZONTAL.stream().filter(way -> Set.of(way.getOpposite(), way.getClockWise()).equals(Set.of(tower.one(), tower.other()))).findFirst().orElseThrow();
                int ground = tower.at().getY() - town.height();
                put(id, building, sizes.apply(building.template()), tower.at().relative(front, building.wall()), front, ground, ground, Footing.TOWER);
                BlockPos.betweenClosed(tower.at().offset(-Rampart.BODY, 0, -Rampart.BODY), tower.at().offset(Rampart.BODY, 0, Rampart.BODY)).forEach(at -> way(at.immutable(), Surface.WALL, true));
            }
            Set<Integer> open = new HashSet<>();
            for (int next = RAMPS / 2; next < wall.rows(); next++) {
                Optional<Rampart.Ramp> ramp = wall.ramp(next).filter(found -> found.steps().stream().noneMatch(at -> ways.containsKey(column(at)) || isBuilt(at)));
                if (ramp.isPresent()) {
                    ramp.get().steps().forEach(at -> way(at, Surface.WALL, true));
                    open.addAll(List.of(ramp.get().first(), ramp.get().last()));
                    next += RAMPS;
                }
            }
            for (int row = 0; row < wall.rows(); row++) {
                if (wall.isGate(row) || wall.isTower(row)) {
                    continue;
                }
                for (int across = -Rampart.HALF; across <= Rampart.HALF; across++) {
                    way(wall.at(row, across), Surface.WALL, true);
                }
                BlockPos out = wall.at(row, -Rampart.HALF).above();
                fixtures.add(new Fixture(out, Fitting.MERLON));
                if (row % CAPS != 0) {
                    fixtures.add(new Fixture(out.above(), Fitting.CAP));
                }
                if (!open.contains(row)) {
                    boolean isLight = row % WATCH == 0;
                    fixtures.add(new Fixture(wall.at(row, Rampart.HALF).above(), isLight ? Fitting.LAMP : Fitting.PARAPET));
                    if (isLight) {
                        lights.add(wall.at(row, Rampart.HALF));
                    }
                }
            }
        }

        /** The lanes at the back of the town, and those of its fields. */
        private void spread(VillageSize.Town town) {
            lanes.addAll(alleys);
            for (VillageSize.Lane wanted : town.lanes()) {
                for (Road alley : alleys) {
                    int t = Mth.randomBetweenInclusive(random, (int) (town.back() * wanted.from()), (int) (town.back() * wanted.to()));
                    // The ways out of the town look back at it: their right is its left
                    boolean isOnRight = alley.origin.get(street.right.getAxis()) * street.right.getAxisDirection().getStep() > street.at(0, street.drift[0]).get(street.right.getAxis()) * street.right.getAxisDirection().getStep();
                    if (t < alley.length()) {
                        lane(alley, t, isOnRight, false);
                        if (wanted.isBoth()) {
                            lane(alley, t, !isOnRight, false);
                        }
                    }
                }
            }
            int inside = lanes.size();
            lane(street, town.front() + FIELDS, true, false);
            lane(street, town.front() + FIELDS, false, false);
            List<Road> out = lanes.subList(inside, lanes.size());
            fields.addAll(out);
            out.clear();
        }

        // THE BUILDINGS

        private boolean build(String kind, VillageSize.Spot spot) {
            for (int i = 0; i < VARIANTS; i++) {
                ResourceLocation id = next(kind);
                VillageBuilding building = buildings.apply(id);
                Vec3i volume = sizes.apply(building.template());
                boolean done = switch (spot) {
                    case END -> size.mount().map(mount -> onHill ? climb(id, building, volume, mount) : raise(id, building, volume, mount.terrace()))
                            .orElseGet(() -> stand(id, building, volume, street.at(-1, street.drift[0]), along, street.y[0], false, size.town().isPresent() ? DUG : UNEVEN));
                    case GATE -> gate(id, building, volume);
                    case SQUARE -> front(id, building, volume, lanes.getFirst(), 0, size.square().depth() - 1, true);
                    case LANE_END -> lanes.stream().anyMatch(lane -> stand(id, building, volume, lane.at(lane.length(), 0), lane.along.getOpposite(), lane.y[lane.length() - 1])) || along(id, building, volume);
                    case STREET -> front(id, building, volume, street, 1, size.town().map(town -> town.front() - APPROACH).orElse(street.length() - 1), false) || along(id, building, volume);
                    case LANE -> along(id, building, volume);
                    case OUTSIDE -> shuffled(fields).stream().anyMatch(lane -> front(id, building, volume, lane, 0, lane.length() - 1, false));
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
            return stand(id, building, volume, door, front, road, onSquare, UNEVEN);
        }

        private boolean stand(ResourceLocation id, VillageBuilding building, Vec3i volume, BlockPos door, Direction front, int road, boolean onSquare, double uneven) {
            BoundingBox box = box(corner(building, volume, door, front), front, volume, 0);
            BlockPos middle = box.getCenter();
            int ground = road + Mth.clamp((int) Math.round(relief.height(middle.getX(), middle.getZ()) - road), -1, 1);
            ground = onSquare ? road : Math.max(driest, ground);
            if (!isFree(box, onSquare) || !isWithin(box, ground - uneven, ground + uneven)) {
                return false;
            }
            put(id, building, volume, door, front, road, ground, Footing.FLAT);
            return true;
        }

        private static BlockPos corner(VillageBuilding building, Vec3i volume, BlockPos door, Direction front) {
            return door.relative(front.getCounterClockWise(), -building.door()).relative(front, 1 - volume.getZ());
        }

        private void put(ResourceLocation id, VillageBuilding building, Vec3i volume, BlockPos door, Direction front, int road, int ground, Footing footing) {
            boolean isHome = building.homes() > 0 && people > 0;
            if (isHome) {
                people -= building.homes();
            }
            BlockPos corner = corner(building, volume, door, front).atY(ground + 1 - building.sunk());
            placed.add(new Placed(id, building, corner, front, box(corner, front, volume, corner.getY()), ground, door.relative(front).atY(road), isHome, footing));
        }

        /** As far from the houses as the main street goes. */
        private boolean gate(ResourceLocation id, VillageBuilding building, Vec3i volume) {
            for (int t = street.length() - 2; t >= volume.getZ() && t > street.length() - 2 - GATE_TRIES; t--) {
                BlockPos door = street.at(t, street.drift[t]);
                BoundingBox box = box(corner(building, volume, door, along), along, volume, 0);
                if (!isLevel(t - volume.getZ(), t + 1) || !isEven(box, street.y[t]) || placed.stream().anyMatch(other -> other.box().intersects(box.minX(), box.minZ(), box.maxX(), box.maxZ()))) {
                    continue;
                }
                put(id, building, volume, door, along, street.y[t], street.y[t], Footing.OVER);
                BlockPos.betweenClosed(box.minX(), street.y[t], box.minZ(), box.maxX(), street.y[t], box.maxZ()).forEach(at -> way(at.immutable(), Surface.VERGE, true));
                return true;
            }
            return false;
        }

        /** Whether the main street goes flat there, and almost straight. */
        private boolean isLevel(int from, int to) {
            for (int t = from; t <= to; t++) {
                if (street.y[t] != street.y[to] || Math.abs(street.drift[t] - street.drift[to]) > 1) {
                    return false;
                }
            }
            return true;
        }

        // OVER THE VILLAGE

        /** At the top of the hill behind the end of the street, if it has the right height. */
        private boolean climb(ResourceLocation id, VillageBuilding building, Vec3i volume, VillageSize.Mount mount) {
            int best = 0;
            double least = TOP;
            for (int rise = mount.highest(); rise >= mount.lowest(); rise--) {
                BlockPos middle = above(mount.run(rise) + volume.getZ() / 2);
                double off = Math.abs(relief.height(middle.getX(), middle.getZ()) - street.y[0] - rise);
                if (off < least) {
                    least = off;
                    best = rise;
                }
            }
            if (best == 0) {
                return false;
            }
            int run = mount.run(best);
            for (int k = 1; k < run; k++) {
                BlockPos at = above(k);
                if (Math.abs(relief.height(at.getX(), at.getZ()) - street.y[0] - k / 2.0) > SLOPE) {
                    return false;
                }
            }
            BlockPos door = above(run);
            int top = street.y[0] + best;
            BoundingBox box = box(corner(building, volume, door, along), along, volume, 0);
            if (!isEven(box, top)) {
                return false;
            }
            put(id, building, volume, door, along, top, top, Footing.FLAT);
            for (int k = 1; k < run; k++) {
                stair(k, street.y[0] + (k + 1) / 2, Surface.STAIRS);
            }
            flank(run);
            return true;
        }

        /** On a terrace of stone, in two tiers, when the land is flat. */
        private boolean raise(ResourceLocation id, VillageBuilding building, Vec3i volume, int rise) {
            BlockPos door = above(rise + UPPER);
            BoundingBox box = box(corner(building, volume, door, along), along, volume, 0);
            int low = street.y[0];
            BoundingBox lower = box.inflatedBy(UPPER + LOWER);
            if (!isWithin(lower, low - UNEVEN, low + rise)) {
                return false;
            }
            put(id, building, volume, door, along, low + rise, low + rise, Footing.RAISED);
            for (int k = 1; k < rise + UPPER; k++) {
                stair(k, low + Math.min(k, rise), Surface.TERRACE);
            }
            BoundingBox upper = box.inflatedBy(UPPER);
            for (int x = lower.minX(); x <= lower.maxX(); x++) {
                for (int z = lower.minZ(); z <= lower.maxZ(); z++) {
                    boolean isUpper = isIn(upper, x, z);
                    BoundingBox tier = isUpper ? upper : lower;
                    BlockPos at = new BlockPos(x, isUpper ? low + rise : low + rise / 2, z);
                    if (isIn(box, x, z) || ways.containsKey(column(at))) {
                        continue;
                    }
                    boolean isEdge = x == tier.minX() || x == tier.maxX() || z == tier.minZ() || z == tier.maxZ();
                    way(at, Surface.TERRACE, isEdge);
                    if (isEdge) {
                        fixtures.add(new Fixture(at.above(), Fitting.PARAPET));
                    }
                }
            }
            flank(rise);
            return true;
        }

        private static boolean isIn(BoundingBox box, int x, int z) {
            return x >= box.minX() && x <= box.maxX() && z >= box.minZ() && z <= box.maxZ();
        }

        /** Behind the end of the street, this far. */
        private BlockPos above(int k) {
            return street.at(0, street.drift[0]).relative(along, -k);
        }

        private void stair(int k, int y, Surface surface) {
            for (int s = -STREET; s <= STREET; s++) {
                way(above(k).relative(street.right, s).atY(y), surface, true);
            }
        }

        /** Lights on both sides of the stairs. */
        private void flank(int run) {
            for (int k = 1; k < run; k += FLIGHT) {
                int y = ways.get(column(above(k))).y();
                for (int s : new int[] {-STREET - 1, STREET + 1}) {
                    BlockPos side = above(k).relative(street.right, s);
                    lamp(ways.containsKey(column(side)) ? side.atY(ways.get(column(side)).y()) : side.atY(y));
                }
            }
        }

        private boolean garden(ResourceLocation id, VillageBuilding building, Vec3i volume) {
            int behind = size.town().map(VillageSize.Town::back).orElse(0);
            for (int i = 0; i < GARDEN_TRIES; i++) {
                BlockPos corner = street.at(random.nextInt(street.length() + behind) - behind, Mth.randomBetweenInclusive(random, -size.lane(), size.lane()));
                BoundingBox box = box(corner, Direction.SOUTH, volume, 0);
                double height = relief.height(corner.getX(), corner.getZ());
                if (height >= driest && isFree(box.inflatedBy(1), false)) {
                    BlockPos at = corner.atY((int) Math.round(height) + 1 - building.sunk());
                    placed.add(new Placed(id, building, at, Direction.SOUTH, box(at, Direction.SOUTH, volume, at.getY()), at.getY() - 1, at, false, Footing.WILD));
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
            return isWithin(box, ground - UNEVEN, ground + UNEVEN);
        }

        private boolean isWithin(BoundingBox box, double low, double high) {
            for (int x : new int[] {box.minX(), (box.minX() + box.maxX()) / 2, box.maxX()}) {
                for (int z : new int[] {box.minZ(), (box.minZ() + box.maxZ()) / 2, box.maxZ()}) {
                    double height = relief.height(x, z);
                    if (height < driest - SHALLOW || height < low || height > high) {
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
            for (Road lane : Iterables.concat(lanes, fields)) {
                for (int t = LIT; t < lane.length(); t += LIT) {
                    lamp(lane.at(t, LANE + 1), lane.at(t, -LANE - 1));
                }
            }
            // What is still dark
            for (Map.Entry<Long, Way> way : List.copyOf(ways.entrySet())) {
                BlockPos at = BlockPos.of(way.getKey()).atY(way.getValue().y());
                if (way.getValue().surface() != Surface.WALL && !isBuilt(at) && lights.stream().noneMatch(light -> light.distManhattan(at) <= DARK)) {
                    nearest(at).ifPresentOrElse(this::lamp, () -> narrow(at).ifPresent(this::lantern));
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
                    lantern(at);
                    return;
                }
            }
        }

        private void lantern(BlockPos at) {
            fixtures.add(new Fixture(at.above(), Fitting.LAMP));
            lights.add(at);
        }

        /** Between two houses, against one of them: there is still room to walk. */
        private Optional<BlockPos> narrow(BlockPos dark) {
            return BlockPos.findClosestMatch(dark, DARK / 2 + 1, 0, at -> ways.containsKey(column(at)) && !isBuilt(at) && Direction.Plane.HORIZONTAL.stream().filter(side -> isBuilt(at.relative(side))).count() == 1
                    && placed.stream().noneMatch(house -> house.door().atY(at.getY()).distManhattan(at) <= 1)).map(at -> at.atY(ways.get(column(at)).y()));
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
