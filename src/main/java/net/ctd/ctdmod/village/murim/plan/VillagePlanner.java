package net.ctd.ctdmod.village.murim.plan;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;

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
    /** The cloths over a street: how many rows each one covers, and how high it is. */
    private static final int CLOTH = 4;
    private static final int SHADE = 7;
    /** Between the main gate and what watches over it. */
    private static final int GUARD = 4;
    private static final int ASIDE = 12;
    /** Rows kept free at the end of a lane, for the other way out of a palisade, and how far that way goes. */
    private static final int EXIT = 40;
    private static final int BEYOND = 5;
    /** A stake covers the foot of those this far from it. */
    private static final int OVERLAP = 2;
    /** No more than one stake in so many may be in the water. */
    private static final int DRY = 4;
    /** From a pair of lights to the next, along the stairs. */
    private static final int FLIGHT = 6;
    /** The same, between two tiers. */
    private static final int RAIL = 3;

    /** Between two lights at the edge of a quay, and between a pier and one of them. */
    private static final int MOORING = 10;
    /** Where a pier may be, from the end of a quay, and what is left between two of them for the boats. */
    private static final int BERTH = 8;
    private static final int WATERS = 5;
    /** The sea is this deep at the end of a pier, and where a ship is moored. */
    private static final int DEEP = 2;
    private static final int DEEPER = 3;
    /** From the middle of a pier to its corners, where one goes aboard. */
    private static final int[] GANGWAYS = {3, -3};
    /** A way down to the land is looked for this far; without one, the street goes on a little over the water. */
    private static final int LANDFALL = 28;
    private static final int JETTY = 5;
    private static final double BUMP = 3;
    /** Between two ladders. */
    private static final int LADDERS = 26;

    /** What is dug past the edge of the quay for a canal to come to the river, at most. */
    private static final int MOUTH = 10;
    /** Between two bridges at least, and around what floats. */
    private static final int SPAN = 8;
    private static final int OARS = 2;
    /** Water under what floats, at least. */
    private static final int AFLOAT = 2;
    /** Between two ways down to a canal, how wide they are, and between two lights at its edge. */
    private static final int LANDINGS = 16;
    private static final int FLIGHTS = 3;
    private static final int BANKS = 7;
    /** Between two seats, and between a seat and a light. */
    private static final int SEATS = 16;
    private static final int NEAR = 2;
    private static final float PLANTS = 0.12F;

    /** One has nothing to do there: these have their own lights, or none. */
    private static final Set<Surface> UNWALKED = Set.of(Surface.WALL, Surface.STAKE, Surface.RAIL, Surface.CANAL);
    /** What is built before the lanes are drawn. */
    private static final Set<VillageSize.Spot> EARLY = Set.of(VillageSize.Spot.END, VillageSize.Spot.WATCH, VillageSize.Spot.BRIDGE, VillageSize.Spot.BANK, VillageSize.Spot.CANAL);
    /** One after the other: what floats goes where there is water left. */
    private static final List<VillageSize.Spot> WATERSIDE = List.of(VillageSize.Spot.BRIDGE, VillageSize.Spot.BANK, VillageSize.Spot.CANAL);

    private final VillageStyle style;
    private final VillageSize size;
    private final Function<ResourceLocation, VillageBuilding> buildings;
    private final Function<ResourceLocation, Vec3i> sizes;
    private final Ground relief;
    private final int driest;
    private final RandomSource random;

    /** @param sizes of the templates @param driest lowest ground to build on */
    public VillagePlanner(VillageStyle style, VillageSize size, Function<ResourceLocation, VillageBuilding> buildings, Function<ResourceLocation, Vec3i> sizes, Ground relief, int driest, RandomSource random) {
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

    /** On these tiers, which are its land too. */
    public Optional<VillagePlan> plan(Tiers tiers) {
        return Stream.generate(() -> new Draft(tiers).draw()).limit(DRAFTS).flatMap(Optional::stream).findFirst();
    }

    /** By this sea. */
    public Optional<VillagePlan> plan(Shore shore) {
        return Stream.generate(() -> new Draft(shore).draw()).limit(DRAFTS).flatMap(Optional::stream).findFirst();
    }

    /** One try. */
    private final class Draft {
        private final BlockPos centre;
        private final Direction along;
        private final boolean onHill;
        private final Optional<Tiers> tiers;
        private final Optional<Shore> shore;
        /** On both sides of the main street, where it comes to the quay. */
        private final List<Road> quays = new ArrayList<>();
        /** On both sides of the basin of a canal. */
        private final List<Road> banks = new ArrayList<>();
        /** Where one goes down to a canal. */
        private final Set<Long> landings = new HashSet<>();
        /** Where a deck ends on the land, without a rail. */
        private final Set<Long> landing = new HashSet<>();
        private final List<Placed> placed = new ArrayList<>();
        private final Map<Long, Way> ways = new LinkedHashMap<>();
        /** Where nothing may stand: the streets, and the way to the doors. */
        private final Set<Long> kept = new HashSet<>();
        private final Set<Long> square = new HashSet<>();
        private final List<Fixture> fixtures = new ArrayList<>();
        private final Lights lights = new Lights(DARK);
        private final Map<String, List<ResourceLocation>> bags = new HashMap<>();
        private final List<Road> lanes = new ArrayList<>();
        /** Behind the end of the main street, on both sides of it: the first one goes out of the town. */
        private final List<Road> alleys = new ArrayList<>();
        private final List<Road> fields = new ArrayList<>();
        /** From a lane to the postern of a palisade. */
        private Optional<Road> exit = Optional.empty();
        private Road street;
        /** The row of the square. */
        private int middle;
        private BlockPos heart;
        private int people;

        private Draft(BlockPos centre, Direction along, boolean onHill) {
            this.centre = centre;
            this.along = along;
            this.onHill = onHill;
            this.tiers = Optional.empty();
            this.shore = Optional.empty();
        }

        private Draft(Tiers tiers) {
            this.street = tiers.street(STREET);
            this.centre = street.origin;
            this.along = street.along;
            this.onHill = false;
            this.tiers = Optional.of(tiers);
            this.shore = Optional.empty();
        }

        private Draft(Shore shore) {
            int[] drift = drift(size.street());
            int straight = shore.first() - APPROACH;
            Arrays.fill(drift, straight, drift.length, drift[straight]);
            // Water goes straight
            this.street = size.canal().map(canal -> shore.street(canal.wide(), new int[size.street()])).orElseGet(() -> shore.street(STREET, drift));
            this.centre = street.origin;
            this.along = street.along;
            this.onHill = false;
            this.tiers = Optional.empty();
            this.shore = Optional.of(shore);
        }

        private Optional<VillagePlan> draw() {
            people = size.people().sample(random);
            // What stands at the end of the street is the hardest to place: the rest waits for it
            if (!tiers.map(this::descend).or(() -> shore.map(this::dock)).orElseGet(this::trace) || !build(wanted -> wanted.spot() == VillageSize.Spot.END) || !size.town().map(this::enclose).orElse(true) || !size.fence().map(this::open).orElse(true)
                    || !build(wanted -> wanted.spot() == VillageSize.Spot.WATCH) || !tiers.map(this::cross).orElseGet(this::branch) || !WATERSIDE.stream().allMatch(spot -> build(wanted -> wanted.spot() == spot)) || !size.canal().map(this::reach).orElse(true) || !build(wanted -> !EARLY.contains(wanted.spot()) && wanted.spot() != VillageSize.Spot.GARDEN)
                    || !size.fence().map(this::close).orElse(true) || !build(wanted -> wanted.spot() == VillageSize.Spot.GARDEN)) {
                return Optional.empty();
            }
            BlockPos entrance = street.at(street.length() - 1, street.drift[street.length() - 1]);
            if (size.stilts().isPresent()) {
                entrance = land(entrance);
            }
            entrance = entrance.relative(street.right, size.canal().map(VillageSize.Canal::wide).orElse(0));
            light();
            size.canal().ifPresent(this::adorn);
            if (size.stilts().isPresent()) {
                rail();
            }
            return Optional.of(new VillagePlan(List.copyOf(placed), ways, List.copyOf(fixtures), entrance, heart));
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
            size.front().ifPresent(front -> Arrays.fill(street.drift, front - APPROACH, street.drift.length, street.drift[front - APPROACH]));
            int shortest = size.town().map(town -> town.front() + FIELDS + SHORTEST / 2).or(() -> size.front().map(front -> front + APPROACH + 1)).orElse((int) (street.length() * CUT));
            if (!street.settle(relief, street.level(relief, middle - half, middle + half), middle - half, middle + half, driest, Math.max(middle + half, shortest))
                    || !size.front().map(front -> street.flatten(relief, front - APPROACH, front + APPROACH, driest) && street.length() >= shortest).orElse(true)) {
                return false;
            }
            int paved = size.front().map(front -> front + APPROACH).orElse((int) (street.length() * PAVED));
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
            size.fence().ifPresent(fence -> exit = leave());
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

        // THE TIERS

        /** The main street and its stairs, between two rails with lights. */
        private boolean descend(Tiers slope) {
            middle = slope.square().lane();
            for (int t = 0; t < street.length(); t++) {
                boolean isFlight = slope.isFlight(t);
                for (int s = -STREET; s <= STREET; s++) {
                    way(street.at(t, s), isFlight ? Surface.STAIRS : Surface.PAVED, true);
                }
                for (int s : isFlight ? new int[] {-STREET - 1, STREET + 1} : new int[0]) {
                    BlockPos rail = street.at(t, s).above();
                    way(rail, Surface.RAIL, true);
                    if (Math.floorMod(t, RAIL) == 0) {
                        lantern(rail);
                    }
                }
            }
            // Nothing stands on the edge of a tier, nor under it
            for (Tiers.Tier tier : slope.all().subList(0, slope.all().size() - 1)) {
                for (int s = -size.reach(); s <= size.reach(); s++) {
                    kept.add(column(street.at(tier.last(), s)));
                    kept.add(column(street.at(tier.last() + 1, s)));
                }
            }
            return true;
        }

        /** A lane on each tier, on both sides of the street. */
        private boolean cross(Tiers slope) {
            boolean right = random.nextBoolean();
            if (!lane(street, middle, right, true)) {
                return false;
            }
            lane(street, middle, !right, false);
            for (Tiers.Tier tier : slope.all()) {
                if (!tier.hasSquare()) {
                    lane(street, tier.lane(), right, false);
                    lane(street, tier.lane(), !right, false);
                }
            }
            heart = lanes.getFirst().at(size.square().depth() / 2, 0);
            return true;
        }

        // THE SEA

        /** The main street, down to the quay. */
        private boolean dock(Shore sea) {
            middle = row(size.lanes().getFirst());
            if (!street.settle(relief, sea.level(), size.canal().map(canal -> canal.basin().from()).orElse(sea.first()), sea.last(), driest, street.length())) {
                return false;
            }
            size.canal().ifPresent(canal -> dig(canal, sea));
            for (int t = 0; t < street.length(); t++) {
                boolean isQuay = t >= sea.first();
                int half = isQuay ? sea.half() : street.half;
                for (int s = -half; s <= half; s++) {
                    way(street.at(t, street.drift[t] + s), isQuay ? Surface.QUAY : Surface.PAVED, true);
                }
            }
            int row = sea.first() + LANE;
            for (Direction out : List.of(street.right, street.right.getOpposite())) {
                Road quay = new Road(street.at(row, street.drift[row]).relative(out, street.half + 1), out, LANE, new int[sea.half() - street.half - Math.abs(street.drift[row])]);
                Arrays.fill(quay.y, sea.level());
                quays.add(quay);
            }
            return true;
        }

        // THE CANAL

        /** From the basin to the river, with a street all around. */
        private void dig(VillageSize.Canal canal, Shore river) {
            for (int t = canal.basin().from(); t < street.length() + MOUTH; t++) {
                for (int s = -canal.widest(); s <= canal.widest(); s++) {
                    BlockPos at = street.at(t, s);
                    if (canal.isWater(t, s) && (t < street.length() || relief.floor(at.getX(), at.getZ()) >= river.level() - VillagePlan.DEPTH)) {
                        way(at, Surface.CANAL, true);
                    }
                }
            }
            for (int t = 0; t < street.length(); t++) {
                for (int s = -canal.widest(); s <= canal.widest(); s++) {
                    if (canal.isStreet(t, s)) {
                        int row = t;
                        int aside = s;
                        boolean isBank = BlockPos.betweenClosedStream(-1, 0, -1, 1, 0, 1).anyMatch(by -> canal.isWater(row + by.getX(), aside + by.getZ()));
                        way(street.at(t, s), isBank ? Surface.BANK : Surface.PAVED, true);
                    }
                }
            }
            for (int side : new int[] {-1, 1}) {
                Road bank = new Road(street.at(canal.basin().from(), side * (canal.widest() - LANE)), along, LANE, new int[canal.basin().depth()]);
                Arrays.fill(bank.y, river.level());
                banks.add(bank);
            }
        }

        /** Stairs from the street to the water, on both sides, all along. */
        private boolean reach(VillageSize.Canal canal) {
            for (int side : new int[] {-1, 1}) {
                int up = (side > 0 ? street.right : street.right.getOpposite()).get2DDataValue();
                int next = canal.basin().last() + 2;
                for (int t = next; t + FLIGHTS < street.length(); t++) {
                    if (t < next || !isFlight(canal, t, side)) {
                        continue;
                    }
                    for (int row = t; row < t + FLIGHTS; row++) {
                        BlockPos top = street.at(row, side * (canal.half() + 1));
                        BlockPos low = street.at(row, side * canal.half()).below();
                        fixtures.add(new Fixture(top, Fitting.STEP, up));
                        fixtures.add(new Fixture(low, Fitting.STEP, up));
                        landings.addAll(List.of(column(top), column(low)));
                    }
                    next = t + LANDINGS;
                }
            }
            return !landings.isEmpty();
        }

        private boolean isFlight(VillageSize.Canal canal, int from, int side) {
            for (int t = from; t < from + FLIGHTS; t++) {
                if (isBuilt(street.at(t, side * (canal.half() + 1))) || isBuilt(street.at(t, side * canal.half()))) {
                    return false;
                }
            }
            return true;
        }

        /** From one side of the canal to the other: at the end of a lane, or as far as can be from the other bridges. */
        private boolean span(ResourceLocation id, VillageBuilding building, Vec3i volume) {
            int first = size.canal().orElseThrow().basin().last() + 1;
            int last = shore.orElseThrow().last() - 1;
            List<Integer> bridges = placed.stream().filter(other -> other.footing() == Footing.OVER).map(other -> row(other.box().getCenter().getX(), other.box().getCenter().getZ())).toList();
            Stream<Integer> ends = lanes.stream().map(lane -> row(lane.origin.getX(), lane.origin.getZ())).distinct();
            Stream<Integer> others = Stream.iterate(first, row -> row <= last, row -> row + 1).sorted(Comparator.comparingInt(row -> -bridges.stream().mapToInt(bridge -> Math.abs(bridge - row)).min().orElse(0)));
            return Stream.concat(ends, others).anyMatch(row -> size.front().stream().allMatch(front -> Math.abs(front - row) >= SPAN + volume.getX() / 2) && row - volume.getX() / 2 >= first && row + volume.getX() / 2 <= last && bridges.stream().allMatch(bridge -> Math.abs(bridge - row) >= SPAN + volume.getX())
                    && put(id, building, volume, street.at(row, 0), street.right, Footing.OVER, 0));
        }

        /** Along one side, where a boat can still go by; or along the quay, once there is no room. */
        private boolean afloat(ResourceLocation id, VillageBuilding building, Vec3i volume) {
            VillageSize.Canal canal = size.canal().orElseThrow();
            int half = volume.getX() / 2;
            for (int row : Util.toShuffledList(IntStream.rangeClosed(canal.basin().last() + half + 1, street.length() - half - 1), random)) {
                Direction front = random.nextBoolean() ? street.right : street.right.getOpposite();
                if (put(id, building, volume, street.at(row, 0).relative(front, canal.half() - volume.getZ() / 2), front, Footing.AFLOAT, OARS)) {
                    return true;
                }
            }
            Shore river = shore.orElseThrow();
            for (int aside : IntStream.rangeClosed(half - river.half(), river.half() - half).boxed().sorted(Comparator.comparingInt(Math::abs)).toList()) {
                BlockPos middle = street.at(river.last(), aside).relative(along, 1 + volume.getZ() / 2);
                boolean isClear = Math.abs(aside) - half > canal.half() + OARS;
                if (isClear && BlockPos.betweenClosedStream(-half, 0, 0, half, 0, volume.getZ() - 1).allMatch(by -> isDeep(street.at(river.last(), aside + by.getX()).relative(along, 1 + by.getZ()), AFLOAT))
                        && put(id, building, volume, middle, along.getOpposite(), Footing.AFLOAT, OARS)) {
                    return true;
                }
            }
            return false;
        }

        /** In the middle of the basin, seen from the street; one comes from its side. */
        private boolean basin(ResourceLocation id, VillageBuilding building, Vec3i volume) {
            VillageSize.Basin basin = size.canal().orElseThrow().basin();
            Direction front = random.nextBoolean() ? street.right : street.right.getOpposite();
            return put(id, building, volume, street.at(basin.from() + basin.depth() / 2, 0).relative(front, basin.half() - volume.getZ() + 1 + volume.getZ() / 2), front, Footing.PIER, 0);
        }

        /** @param middle of what it covers @param around what is left free */
        private boolean put(ResourceLocation id, VillageBuilding building, Vec3i volume, BlockPos middle, Direction front, Footing footing, int around) {
            BlockPos door = middle.relative(front, volume.getZ() - 1 - volume.getZ() / 2).relative(front.getCounterClockWise(), building.door() - volume.getX() / 2);
            BoundingBox box = box(corner(building, volume, door, front), front, volume, 0);
            if (!isOpen(box.inflatedBy(around)) || BlockPos.betweenClosedStream(box.minX(), 0, box.minZ(), box.maxX(), 0, box.maxZ()).anyMatch(at -> landings.contains(at.asLong()))) {
                return false;
            }
            put(id, building, volume, door, front, middle.getY(), middle.getY(), footing);
            return true;
        }

        /** At the edge of the quay, its back over the river. */
        private boolean bank(ResourceLocation id, VillageBuilding building, Vec3i volume) {
            Shore river = shore.orElseThrow();
            for (int far = street.half + 1; far <= river.half(); far++) {
                for (int side : new int[] {1, -1}) {
                    BlockPos door = street.at(river.last(), side * far).relative(along, -building.wall());
                    BoundingBox box = box(corner(building, volume, door, along.getOpposite()), along.getOpposite(), volume, 0);
                    int near = Math.min(Math.abs(aside(box.minX(), box.minZ())), Math.abs(aside(box.maxX(), box.maxZ())));
                    int most = Math.max(Math.abs(aside(box.minX(), box.minZ())), Math.abs(aside(box.maxX(), box.maxZ())));
                    int out = river.last() + volume.getZ() - building.wall() - 1;
                    if (near > street.half && most <= river.half() && isOpen(box) && isDeep(spot(out, side * near), DEEP) && isDeep(spot(out, side * (near + most) / 2), DEEP) && isDeep(spot(out, side * most), DEEP)) {
                        put(id, building, volume, door, along.getOpposite(), river.level(), river.level(), Footing.PIER);
                        return true;
                    }
                }
            }
            return false;
        }

        /** Lights at the edge of the water, not in the way of anyone. */
        private void kindle() {
            List<BlockPos> lit = new ArrayList<>();
            for (Map.Entry<Long, Way> way : List.copyOf(ways.entrySet())) {
                BlockPos at = BlockPos.of(way.getKey()).atY(way.getValue().y());
                if (way.getValue().surface() == Surface.BANK && !landings.contains(way.getKey()) && !isBuilt(at) && lit.stream().allMatch(other -> other.distManhattan(at) >= BANKS)
                        && placed.stream().noneMatch(other -> other.door().distManhattan(at) <= OARS)) {
                    lantern(at);
                    lit.add(at);
                }
            }
        }

        /** Plants on the basin, and seats at the edge of the water. */
        private void adorn(VillageSize.Canal canal) {
            VillageSize.Basin basin = canal.basin();
            for (int t = basin.from(); t <= basin.last(); t++) {
                for (int s = -basin.half(); s <= basin.half(); s++) {
                    BlockPos at = street.at(t, s);
                    if (random.nextFloat() < PLANTS && !isBuilt(at)) {
                        fixtures.add(new Fixture(at, Fitting.PLANT));
                    }
                }
            }
            List<BlockPos> lit = fixtures.stream().filter(fixture -> fixture.fitting() == Fitting.LAMP).map(fixture -> fixture.pos().below()).toList();
            List<BlockPos> seats = new ArrayList<>();
            for (int t = basin.last() + 1; t < street.length(); t++) {
                for (int side : new int[] {-1, 1}) {
                    BlockPos at = street.at(t, side * (canal.half() + 1));
                    if (!landings.contains(column(at)) && !isBuilt(at) && lit.stream().allMatch(light -> light.distManhattan(at) > NEAR) && seats.stream().allMatch(seat -> seat.distManhattan(at) >= SEATS)
                            && placed.stream().noneMatch(other -> other.door().distManhattan(at) <= OARS)) {
                        fixtures.add(new Fixture(at.above(), Fitting.SEAT, (side > 0 ? street.right.getOpposite() : street.right).get2DDataValue()));
                        seats.add(at);
                    }
                }
            }
        }

        /** From the edge of the quay, the closest to the main street first. */
        private boolean pier(ResourceLocation id, VillageBuilding building, Vec3i volume) {
            Shore sea = shore.orElseThrow();
            for (int far = 0; far <= sea.half() - BERTH; far++) {
                for (int side : new int[] {1, -1}) {
                    BlockPos door = street.at(sea.last() + 1, street.drift[sea.last()] + side * far);
                    BoundingBox box = box(corner(building, volume, door, along.getOpposite()), along.getOpposite(), volume, 0);
                    if (isOpen(box.inflatedBy(WATERS)) && isDeep(door.relative(along, volume.getZ() - 1), DEEP)) {
                        put(id, building, volume, door, along.getOpposite(), sea.level(), sea.level(), Footing.PIER);
                        return true;
                    }
                }
            }
            return false;
        }

        /** Across the end of a pier: its gangway comes to one of the corners. */
        private boolean moor(ResourceLocation id, VillageBuilding building, Vec3i volume) {
            Direction front = along.getOpposite();
            for (Placed pier : placed.stream().filter(other -> other.footing() == Footing.PIER).toList()) {
                int length = along.getAxis() == Direction.Axis.X ? pier.box().getXSpan() : pier.box().getZSpan();
                for (int gangway : GANGWAYS) {
                    BlockPos door = pier.door().relative(along, length + 1).relative(street.right, gangway);
                    BoundingBox box = box(corner(building, volume, door, front), front, volume, 0);
                    if (isOpen(box) && Stream.of(new BlockPos(box.minX(), 0, box.minZ()), new BlockPos(box.maxX(), 0, box.minZ()), new BlockPos(box.minX(), 0, box.maxZ()), new BlockPos(box.maxX(), 0, box.maxZ())).allMatch(at -> isDeep(at, DEEPER))) {
                        put(id, building, volume, door, front, pier.ground(), pier.ground(), Footing.AFLOAT);
                        return true;
                    }
                }
            }
            return false;
        }

        private boolean isOpen(BoundingBox box) {
            return placed.stream().noneMatch(other -> other.box().intersects(box.minX(), box.minZ(), box.maxX(), box.maxZ()));
        }

        private boolean isDeep(BlockPos at, int depth) {
            return relief.floor(at.getX(), at.getZ()) <= driest - depth;
        }

        // THE STILTS

        /** The main street goes on until it comes down to the land. @return its new end */
        private BlockPos land(BlockPos end) {
            List<BlockPos> middles = new ArrayList<>();
            BlockPos at = end;
            boolean isLand = false;
            while (middles.size() < LANDFALL && !isLand) {
                at = at.relative(along);
                BlockPos foot = at.relative(along, Math.max(0, at.getY() - driest));
                double under = relief.floor(at.getX(), at.getZ());
                if (at.getY() > under && relief.floor(foot.getX(), foot.getZ()) >= driest || at.getY() < end.getY()) {
                    at = at.below();
                }
                middles.add(at);
                isLand = at.getY() <= Math.max(driest, Math.round(under));
            }
            if (!isLand) {
                middles = middles.stream().limit(JETTY).map(row -> row.atY(end.getY())).toList();
            }
            for (BlockPos row : middles) {
                for (int s = -STREET; s <= STREET; s++) {
                    way(row.relative(street.right, s), Surface.PAVED, true);
                }
            }
            if (isLand) {
                for (int s = -STREET; s <= STREET; s++) {
                    landing.add(column(middles.getLast().relative(along).relative(street.right, s)));
                }
            }
            return middles.getLast();
        }

        /** A rail around all that is over the void, with ladders here and there, and posts under it. */
        private void rail() {
            Set<Long> parapets = new HashSet<>();
            fixtures.stream().filter(fixture -> fixture.fitting() == Fitting.PARAPET).forEach(fixture -> parapets.add(column(fixture.pos())));
            List<BlockPos> ladders = new ArrayList<>();
            Map<Long, Way> edge = new LinkedHashMap<>();
            for (Map.Entry<Long, Way> way : ways.entrySet()) {
                BlockPos at = BlockPos.of(way.getKey()).atY(way.getValue().y());
                for (Direction out : Direction.Plane.HORIZONTAL) {
                    BlockPos next = at.relative(out);
                    if (parapets.contains(way.getKey()) || ways.containsKey(column(next)) || landing.contains(column(next)) || isHouse(next)) {
                        continue;
                    }
                    BlockPos beyond = next.relative(out);
                    boolean isLadder = !edge.containsKey(column(next)) && lights.reach(next) && ladders.stream().allMatch(other -> other.distManhattan(at) > LADDERS) && !ways.containsKey(column(beyond)) && !isHouse(beyond) && next.getY() > relief.floor(beyond.getX(), beyond.getZ()) + 1;
                    if (isLadder) {
                        ladders.add(at);
                        fixtures.add(new Fixture(beyond, Fitting.LADDER, out.get2DDataValue()));
                        edge.put(column(next), new Way(at.getY(), Surface.PILE));
                    } else if (edge.putIfAbsent(column(next), new Way(at.getY(), Surface.DECK)) == null) {
                        fixtures.add(new Fixture(next.above(), Fitting.PARAPET));
                    }
                }
            }
            ways.putAll(edge);
            ways.replaceAll((column, way) -> new Way(way.y(), way.surface() == Surface.PILE || isPost(BlockPos.getX(column)) && isPost(BlockPos.getZ(column)) ? Surface.PILE : Surface.DECK));
        }

        private static boolean isPost(int at) {
            return Math.floorMod(at, VillagePlan.BAY) == 0;
        }

        /** Trees aside. */
        private boolean isHouse(BlockPos at) {
            return placed.stream().anyMatch(other -> !other.isWild() && isIn(other.box(), at.getX(), at.getZ()));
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
            List<Rampart.Gate> gates = new ArrayList<>();
            // The sea is the other way in, but no one opens a town for a river
            boolean isOpen = shore.isPresent() && size.canal().isEmpty();
            if (!isOpen) {
                gate(town.gate(), street, town.front(), town.height()).ifPresent(gates::add);
            }
            gate(town.postern(), way, town.back() - 1, town.height()).ifPresent(gates::add);
            if (gates.size() < (isOpen ? 1 : 2)) {
                return false;
            }
            alleys.forEach(alley -> alley.cut(town.back() - APPROACH));
            Rampart wall = new Rampart(relief, corners(town), town.height(), driest, gates, isOpen);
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
        private Optional<Rampart.Gate> gate(String kind, Road road, int row, int height) {
            ResourceLocation id = next(kind);
            VillageBuilding building = buildings.apply(id);
            Vec3i volume = sizes.apply(building.template());
            BlockPos door = road.at(row, road.drift[row]).relative(road.along, building.wall());
            BoundingBox box = box(corner(building, volume, door, road.along), road.along, volume, 0);
            if (!isWithin(box, road.y[row] - DUG, road.y[row] + DUG)) {
                return Optional.empty();
            }
            put(id, building, volume, door, road.along, road.y[row], road.y[row], road == street && size.canal().isPresent() ? Footing.ASTRIDE : Footing.THROUGH);
            return Optional.of(new Rampart.Gate(box, road.y[row] + height));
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
            int unlit = WATCH;
            for (int row = 0; row < wall.rows(); row++) {
                unlit++;
                if (wall.isGate(row) || wall.isGap(row) || wall.isTower(row)) {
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
                    // Not over the stairs: right after them
                    boolean isLight = unlit >= WATCH;
                    fixtures.add(new Fixture(wall.at(row, Rampart.HALF).above(), isLight ? Fitting.LAMP : Fitting.PARAPET));
                    if (isLight) {
                        lights.add(wall.at(row, Rampart.HALF));
                        unlit = 0;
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
            if (shore.isPresent()) {
                return;
            }
            int inside = lanes.size();
            lane(street, town.front() + FIELDS, true, false);
            lane(street, town.front() + FIELDS, false, false);
            List<Road> out = lanes.subList(inside, lanes.size());
            fields.addAll(out);
            out.clear();
        }

        // THE PALISADE

        /** The main gate comes first: the rest leaves it its place. */
        private boolean open(VillageSize.Fence fence) {
            return gate(fence.gate(), street, fence.front(), fence.height()).isPresent();
        }

        /** The way to the postern, from the end of the first lane that can go on. */
        private Optional<Road> leave() {
            for (Road lane : lanes.reversed()) {
                Road out = new Road(lane.at(lane.length(), 0).atY(lane.y[lane.length() - 1]), lane.along, LANE, new int[EXIT]);
                boolean isFree = true;
                for (int t = 0; t < EXIT && isFree; t++) {
                    for (int s = -LANE; s <= LANE; s++) {
                        BlockPos at = out.at(t, s);
                        isFree &= !ways.containsKey(column(at)) && !isBuilt(at) && !isPast(at.getX(), at.getZ());
                    }
                }
                if (isFree) {
                    for (int t = 0; t < EXIT; t++) {
                        for (int s = -LANE; s <= LANE; s++) {
                            kept.add(column(out.at(t, s)));
                        }
                    }
                    return Optional.of(out);
                }
            }
            return Optional.empty();
        }

        /** Rows of the main street, as if it went on for ever. */
        private int row(int x, int z) {
            return (x - street.origin.getX()) * along.getStepX() + (z - street.origin.getZ()) * along.getStepZ();
        }

        /** And how far on its right. */
        private int aside(int x, int z) {
            return (x - street.origin.getX()) * street.right.getStepX() + (z - street.origin.getZ()) * street.right.getStepZ();
        }

        /** The stakes, around all that is there, with a tower in each corner where the land lets it. */
        private boolean close(VillageSize.Fence fence) {
            int back = 0;
            int left = 0;
            int right = 0;
            List<BlockPos> built = new ArrayList<>();
            ways.keySet().forEach(column -> built.add(BlockPos.of(column)));
            placed.forEach(house -> built.addAll(List.of(new BlockPos(house.box().minX(), 0, house.box().minZ()), new BlockPos(house.box().maxX(), 0, house.box().maxZ()))));
            for (BlockPos at : built) {
                back = Math.min(back, row(at.getX(), at.getZ()));
                left = Math.min(left, aside(at.getX(), at.getZ()));
                right = Math.max(right, aside(at.getX(), at.getZ()));
            }
            int margin = fence.margin();
            Optional<ResourceLocation> tower = fence.tower().map(this::next);
            if (tower.isPresent()) {
                while (margin < fence.margin() + VillageSize.Fence.ROOM && !hasCorners(tower.get(), fence.front(), back - margin, left - margin, right + margin)) {
                    margin++;
                }
            }
            List<BlockPos> corners = List.of(spot(fence.front(), left - margin), spot(fence.front(), right + margin), spot(back - margin, right + margin), spot(back - margin, left - margin));
            fence.tower().ifPresent(kind -> corners.forEach(corner -> stand(tower.get(), corner, corners)));
            exit.ifPresent(way -> leave(fence, way, corners));
            return stakes(fence, corners);
        }

        /** In this corner, one step from the stakes. */
        private BoundingBox corner(ResourceLocation id, BlockPos corner, List<BlockPos> corners) {
            Vec3i volume = sizes.apply(buildings.apply(id).template());
            BlockPos far = corners.get((corners.indexOf(corner) + 2) % corners.size());
            int x = Mth.sign(far.getX() - corner.getX());
            int z = Mth.sign(far.getZ() - corner.getZ());
            // As it is turned
            int wide = street.right.getAxis() == Direction.Axis.X ? volume.getX() : volume.getZ();
            int deep = street.right.getAxis() == Direction.Axis.X ? volume.getZ() : volume.getX();
            return BoundingBox.fromCorners(corner.offset(x * 2, 0, z * 2), corner.offset(x * (wide + 1), volume.getY() - 1, z * (deep + 1)));
        }

        private boolean hasCorners(ResourceLocation tower, int front, int back, int left, int right) {
            List<BlockPos> corners = List.of(spot(front, left), spot(front, right), spot(back, right), spot(back, left));
            return corners.stream().allMatch(corner -> isClear(corner(tower, corner, corners)));
        }

        /** Whether nothing is there: it may be close to the stakes. */
        private boolean isClear(BoundingBox box) {
            return placed.stream().noneMatch(other -> other.box().intersects(box.minX() - 1, box.minZ() - 1, box.maxX() + 1, box.maxZ() + 1))
                    && BlockPos.betweenClosedStream(box.minX(), 0, box.minZ(), box.maxX(), 0, box.maxZ()).noneMatch(at -> ways.containsKey(column(at)) || kept.contains(column(at)));
        }

        /** One of the towers, that looks at the village. */
        private void stand(ResourceLocation id, BlockPos corner, List<BlockPos> corners) {
            VillageBuilding building = buildings.apply(id);
            Vec3i volume = sizes.apply(building.template());
            BoundingBox box = corner(id, corner, corners);
            boolean isFront = corners.indexOf(corner) < 2;
            Direction front = isFront ? along.getOpposite() : along;
            BlockPos middle = box.getCenter();
            int ground = Math.max(driest, (int) Math.round(relief.height(middle.getX(), middle.getZ())));
            if (!isClear(box) || !isWithin(box, ground - DUG, ground + DUG)) {
                return;
            }
            // The first block of its template is at the back, on the left of who looks out of it
            BlockPos first = Stream.of(new BlockPos(box.minX(), 0, box.minZ()), new BlockPos(box.minX(), 0, box.maxZ()), new BlockPos(box.maxX(), 0, box.minZ()), new BlockPos(box.maxX(), 0, box.maxZ()))
                    .filter(at -> isSame(box(at, front, volume, 0), box)).findFirst().orElseThrow();
            BlockPos at = first.atY(ground + 1 - building.sunk());
            placed.add(new Placed(id, building, at, front, box(at, front, volume, at.getY()), ground, middle.atY(ground), false, Footing.LONE));
        }

        private static boolean isSame(BoundingBox one, BoundingBox other) {
            return one.minX() == other.minX() && one.maxX() == other.maxX() && one.minZ() == other.minZ() && one.maxZ() == other.maxZ();
        }

        /** Goes on to the stakes and through them. Where the land does not let it, there is only the main gate. */
        private void leave(VillageSize.Fence fence, Road way, List<BlockPos> corners) {
            BoundingBox yard = BoundingBox.encapsulatingPositions(corners).orElseThrow();
            int wall = 0;
            while (wall < way.y.length && isIn(yard, way.at(wall, 0).getX(), way.at(wall, 0).getZ())) {
                wall++;
            }
            wall--;
            int end = wall + BEYOND;
            if (end >= way.y.length || !way.settle(relief, way.origin.getY(), 0, 0, driest, end + 1) || wall < BEYOND || !way.flatten(relief, wall - BEYOND + 1, end, driest)) {
                return;
            }
            way.cut(end + 1);
            if (gate(fence.postern(), way, wall, fence.height()).isEmpty()) {
                return;
            }
            Placed postern = placed.getLast();
            if (placed.stream().anyMatch(other -> other != postern && other.box().intersects(postern.box()))) {
                placed.removeLast();
                return;
            }
            for (int t = 0; t < way.length(); t++) {
                for (int s = -LANE; s <= LANE; s++) {
                    way(way.at(t, s), Surface.PATH, true);
                }
            }
        }

        private boolean stakes(VillageSize.Fence fence, List<BlockPos> corners) {
            List<BlockPos> line = new ArrayList<>();
            int wet = 0;
            for (int i = 0; i < corners.size(); i++) {
                BlockPos from = corners.get(i);
                BlockPos to = corners.get((i + 1) % corners.size());
                Direction side = Direction.fromDelta(Mth.sign(to.getX() - from.getX()), 0, Mth.sign(to.getZ() - from.getZ()));
                for (int k = 0; k < from.distManhattan(to); k++) {
                    BlockPos at = from.relative(side, k);
                    double ground = relief.height(at.getX(), at.getZ());
                    wet += ground < driest ? 1 : 0;
                    line.add(at.atY(Math.max(driest, (int) Math.round(ground))));
                }
            }
            if (wet * DRY > line.size()) {
                return false;
            }
            for (int i = 0; i < line.size(); i++) {
                BlockPos at = line.get(i);
                if (isBuilt(at)) {
                    continue;
                }
                int top = at.getY();
                for (int k = -OVERLAP; k <= OVERLAP; k++) {
                    top = Math.max(top, line.get(Math.floorMod(i + k, line.size())).getY());
                }
                // They are not all as high
                int height = top - at.getY() + fence.height() + (Math.floorMod(at.getX() * 5 + at.getZ() * 3, 4) == 0 ? 1 : 0);
                way(at, Surface.STAKE, true);
                fixtures.add(new Fixture(at.above(), Fitting.STAKE, height));
            }
            return true;
        }

        /** Behind the gate, on either side of it, with a path to the street. */
        private boolean watch(ResourceLocation id, VillageBuilding building, Vec3i volume) {
            BoundingBox gate = placed.stream().filter(house -> house.footing() == Footing.THROUGH).findFirst().orElseThrow().box();
            int half = (street.right.getAxis() == Direction.Axis.X ? gate.getXSpan() : gate.getZSpan()) / 2;
            int row = size.front().orElseThrow() - GUARD - volume.getZ() + 1;
            Direction front = along.getOpposite();
            for (int far = half + 2 + volume.getX() / 2; far <= half + 2 + volume.getX() / 2 + ASIDE; far++) {
                for (int side : new int[] {1, -1}) {
                    BlockPos door = street.at(row, street.drift[row] + side * far).relative(front.getCounterClockWise(), building.door() - volume.getX() / 2);
                    if (stand(id, building, volume, door, front, street.y[row])) {
                        for (int s = STREET; s <= Math.abs(aside(door.getX(), door.getZ()) - street.drift[row]); s++) {
                            way(street.at(row - 1, street.drift[row] + side * s).atY(street.y[row]), Surface.PATH, true);
                        }
                        return true;
                    }
                }
            }
            return false;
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
                    case STREET -> front(id, building, volume, street, 1, size.front().map(front -> front - APPROACH).orElse(street.length() - 1), false) || along(id, building, volume);
                    case LANE -> along(id, building, volume);
                    case WATCH -> watch(id, building, volume);
                    case OUTSIDE -> shuffled(fields).stream().anyMatch(lane -> front(id, building, volume, lane, 0, lane.length() - 1, false));
                    case QUAY -> shuffled(quays).stream().anyMatch(quay -> front(id, building, volume, quay, 0, quay.length() - 1, false));
                    case PIER -> pier(id, building, volume);
                    case MOORED -> moor(id, building, volume);
                    case BRIDGE -> span(id, building, volume);
                    case CANAL -> afloat(id, building, volume);
                    case BASIN -> basin(id, building, volume);
                    case BANK -> bank(id, building, volume);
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
            return shuffled(Stream.of(lanes, quays, banks).flatMap(List::stream).toList()).stream().anyMatch(lane -> front(id, building, volume, lane, 0, lane.length() - 1, false));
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
            boolean paved = ways.get(column(road.at(door, road.drift[door]))).surface() != Surface.PATH;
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
            Footing stands = size.stilts().isPresent() && footing != Footing.OVER ? Footing.STILTS : footing;
            placed.add(new Placed(id, building, corner, front, box(corner, front, volume, corner.getY()), ground, door.relative(front).atY(road), isHome, stands));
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
            // Stilts can be longer there, and a bump cut away
            double spare = size.stilts().isPresent() ? BUMP : 0;
            if (!isWithin(lower, low - UNEVEN - spare, low + rise + spare)) {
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
                    if (isPast(x, z) || kept.contains(column) || (onSquare ? !square.contains(column) : ways.containsKey(column))) {
                        return false;
                    }
                }
            }
            return true;
        }

        /** Whether it is too close to the front of the palisade, or out of it. */
        private boolean isPast(int x, int z) {
            return size.fence().isPresent() && row(x, z) > size.fence().get().front() - size.fence().get().margin();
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
            if (size.canal().isPresent()) {
                kindle();
            }
            for (int t = LIT / 2; t < street.length() && size.canal().isEmpty(); t += LIT) {
                BlockPos left = street.at(t, street.drift[t] - STREET - 1);
                BlockPos right = street.at(t, street.drift[t] + STREET + 1);
                if (!shade(t) && isBare(left) && isBare(right)) {
                    hang(t);
                }
            }
            for (Road lane : Iterables.concat(lanes, fields)) {
                for (int t = LIT; t < lane.length(); t += LIT) {
                    lamp(lane.at(t, LANE + 1), lane.at(t, -LANE - 1));
                }
            }
            shore.ifPresent(sea -> {
                for (int s = -sea.half(); s <= sea.half(); s += MOORING) {
                    BlockPos at = street.at(sea.last(), street.drift[sea.last()] + s);
                    if (ways.get(column(at)).surface() == Surface.QUAY && !isBuilt(at) && !isHouse(at.relative(along)) && !isHouse(at.relative(along).relative(street.right)) && !isHouse(at.relative(along).relative(street.right, -1))) {
                        lantern(at);
                    }
                }
            });
            // What is still dark
            for (Map.Entry<Long, Way> way : List.copyOf(ways.entrySet())) {
                BlockPos at = BlockPos.of(way.getKey()).atY(way.getValue().y());
                if (!UNWALKED.contains(way.getValue().surface()) && !lights.reach(at) && !isBuilt(at)) {
                    nearest(at).ifPresentOrElse(this::lamp, () -> narrow(at).ifPresent(this::lantern));
                }
            }
        }

        /** A cloth over the street, high enough for a rider, where it goes flat. @return whether there is one */
        private boolean shade(int t) {
            if (style.shade().isEmpty() || t + CLOTH > street.length()) {
                return false;
            }
            int left = street.drift[t];
            int right = left;
            for (int row = t; row < t + CLOTH; row++) {
                if (street.y[row] != street.y[t]) {
                    return false;
                }
                left = Math.min(left, street.drift[row]);
                right = Math.max(right, street.drift[row]);
            }
            left -= STREET + 1;
            right += STREET + 1;
            for (int row = t; row < t + CLOTH; row++) {
                boolean isEnd = row == t || row == t + CLOTH - 1;
                for (int side : new int[] {left, right}) {
                    if (isEnd ? !isBare(street.at(row, side)) : isBuilt(street.at(row, side))) {
                        return false;
                    }
                }
            }
            boolean isAlongX = along.getAxis() == Direction.Axis.X;
            for (int row = t; row < t + CLOTH; row++) {
                boolean isEnd = row == t || row == t + CLOTH - 1;
                for (int side : new int[] {left, right}) {
                    BlockPos at = street.at(row, side);
                    way(at, Surface.VERGE, isEnd);
                    fixtures.add(new Fixture(at.above(SHADE), isAlongX ? Fitting.BEAM_X : Fitting.BEAM_Z));
                    for (int h = 1; isEnd && h < SHADE; h++) {
                        fixtures.add(new Fixture(at.above(h), Fitting.PILLAR));
                    }
                }
                for (int s = left + 1; s < right; s++) {
                    fixtures.add(new Fixture(street.at(row, s).above(SHADE), Fitting.CLOTH, t / LIT));
                }
            }
            for (int side : new int[] {left, right}) {
                BlockPos light = street.at(t + 1, side).above(SHADE - 1);
                fixtures.add(new Fixture(light, Fitting.HANGING));
                lights.add(light);
            }
            return true;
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
            return BlockPos.findClosestMatch(dark, DARK / 2 + 1, 0, at -> ways.containsKey(column(at)) && ways.get(column(at)).surface() != Surface.CANAL && !landings.contains(column(at)) && !isBuilt(at) && Direction.Plane.HORIZONTAL.stream().filter(side -> isBuilt(at.relative(side))).count() == 1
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
