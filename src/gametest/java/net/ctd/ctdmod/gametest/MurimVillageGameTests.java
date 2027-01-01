package net.ctd.ctdmod.gametest;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntBinaryOperator;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.village.murim.EarthPiece;
import net.ctd.ctdmod.village.murim.MurimVillageStructure;
import net.ctd.ctdmod.village.murim.block.SectBannerBlock;
import net.ctd.ctdmod.village.murim.furniture.StorageEntity;
import net.ctd.ctdmod.village.murim.plan.Deck;
import net.ctd.ctdmod.village.murim.plan.Earthwork;
import net.ctd.ctdmod.village.murim.plan.Ground;
import net.ctd.ctdmod.village.murim.plan.Relief;
import net.ctd.ctdmod.village.murim.plan.Shore;
import net.ctd.ctdmod.village.murim.plan.Tiers;
import net.ctd.ctdmod.village.murim.plan.VillageBuilding;
import net.ctd.ctdmod.village.murim.plan.VillagePlan;
import net.ctd.ctdmod.village.murim.plan.VillagePlan.Fitting;
import net.ctd.ctdmod.village.murim.plan.VillagePlan.Placed;
import net.ctd.ctdmod.village.murim.plan.VillagePlanner;
import net.ctd.ctdmod.village.murim.plan.VillageSize;
import net.ctd.ctdmod.village.murim.plan.VillageStyle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The villages of the murim: how they are planned, where they are found, and who lives there. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class MurimVillageGameTests {
    private static final ResourceLocation TEMPERATE = id("temperate");
    private static final ResourceLocation SMALL = id("small");
    private static final ResourceLocation LARGE = id("large");
    private static final ResourceLocation DEMONS = id("demon_celeste");
    private static final int PLANS = 40;
    private static final Kind PLAIN = new Kind(TEMPERATE, SMALL, 10, 7);
    /** All there are. */
    private static final List<Kind> KINDS = List.of(PLAIN, new Kind(TEMPERATE, id("medium"), 22, 16), new Kind(TEMPERATE, LARGE, 45, 30),
            new Kind(id("desert"), id("small_desert"), 11, 7), new Kind(id("desert"), id("medium_desert"), 22, 16), new Kind(id("desert"), id("large_desert"), 45, 30),
            new Kind(id("badlands"), id("small_fort"), 11, 7), new Kind(id("badlands"), id("medium_fort"), 24, 16), new Kind(id("badlands"), id("large_fort"), 40, 30),
            new Kind(id("snowy"), id("small_snowy"), 11, 7), new Kind(id("snowy"), id("medium_snowy"), 24, 16), new Kind(id("snowy"), id("large_snowy"), 40, 30),
            new Kind(id("mountain"), id("small_mountain"), 12, 7), new Kind(id("mountain"), id("medium_mountain"), 22, 16),
            new Kind(id("swamp"), id("small_swamp"), 11, 7), new Kind(id("swamp"), id("medium_swamp"), 22, 16),
            new Kind(id("harbor"), id("small_harbor"), 11, 7), new Kind(id("harbor"), id("medium_harbor"), 24, 16), new Kind(id("harbor"), id("large_harbor"), 36, 30),
            new Kind(id("river"), id("small_river"), 13, 7), new Kind(id("river"), id("medium_river"), 24, 16), new Kind(id("river"), id("large_river"), 40, 30));

    /** A village of this style and size, and how many buildings and people it has at least. */
    private record Kind(ResourceLocation style, ResourceLocation size, int buildings, int people) {
        private String bulk() {
            return size.getPath().split("_")[0];
        }

        private ResourceKey<Structure> structure() {
            return ResourceKey.create(Registries.STRUCTURE, id(bulk() + "_" + style.getPath() + "_village"));
        }

        @Override
        public String toString() {
            return bulk() + " " + style.getPath();
        }
    }

    private static Kind kind(String bulk, String style) {
        return KINDS.stream().filter(kind -> kind.toString().equals(bulk + " " + style)).findFirst().orElseThrow();
    }
    /** Of thirty places, those that suit a village at least: a beach is often only that of a pond, or of an island, jungles have steep hills, and rivers turn. */
    private static final Map<String, Integer> SHARES = Map.of("small swamp", 18, "medium swamp", 15, "small harbor", 18, "medium harbor", 9, "large harbor", 3, "small river", 10, "medium river", 7, "large river", 1);

    /** Over the canal of each size, and at least on its water. */
    private static final Map<String, Integer> BRIDGES = Map.of("small", 1, "medium", 3, "large", 4);
    private static final Map<String, Integer> BOATS = Map.of("small", 1, "medium", 3, "large", 5);

    /** One walks around these. */
    private static final Set<Fitting> NARROW = Set.of(Fitting.LAMP, Fitting.POST, Fitting.PILLAR, Fitting.STAKE, Fitting.PARAPET, Fitting.SEAT);
    private static final int DARK = 13;
    private static final int FURTHEST = 8 * 16 + 8;
    private static final long SEED = 7;
    /** Chunks looked at for places: some lands are rare. */
    private static final int WIDE = 1200;
    private static final int INLAND = 5;

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name);
    }

    private static Optional<VillagePlan> plan(GameTestHelper h, Kind kind, IntBinaryOperator ground, long seed) {
        if (size(h, kind).tiers().isPresent()) {
            Tiers tiers = tiers(h, kind, new Relief(ground), seed);
            return planner(h, kind, tiers, seed).plan(tiers);
        }
        BlockPos centre = new BlockPos(100, 0, -300);
        if (size(h, kind).stilts().isPresent()) {
            return planner(h, kind, new Deck(new Relief(ground), centre, size(h, kind).reach(), size(h, kind).stilts().get(), 63), seed).plan(centre, false);
        }
        if (size(h, kind).quay().isPresent()) {
            Shore shore = shore(h, kind, new Relief(ground));
            return planner(h, kind, shore, seed).plan(shore);
        }
        VillagePlanner planner = planner(h, kind, new Relief(ground), seed);
        return planner.plan(centre, true).or(() -> planner.plan(centre, false));
    }

    private static VillageSize size(GameTestHelper h, Kind kind) {
        return h.getLevel().registryAccess().registryOrThrow(CTDRegistries.VILLAGE_SIZE).getOrThrow(ResourceKey.create(CTDRegistries.VILLAGE_SIZE, kind.size()));
    }

    private static Shore shore(GameTestHelper h, Kind kind, Relief land) {
        BlockPos centre = new BlockPos(100, 0, -300);
        return Direction.Plane.HORIZONTAL.stream().flatMap(along -> Shore.fit(size(h, kind), land, centre, along, 63).stream()).min(Comparator.comparingDouble(Shore::effort)).orElseThrow().soften(land, 63);
    }

    /** The lands a kind is made for: some want the water. */
    private static List<IntBinaryOperator> lands(GameTestHelper h, Kind kind) {
        VillageSize size = size(h, kind);
        if (size.stilts().isPresent()) {
            return List.of((x, z) -> 58, MurimVillageGameTests::marsh, (x, z) -> hills(x, z) - 4);
        }
        if (size.canal().isPresent()) {
            return List.of(MurimVillageGameTests::river, (x, z) -> Math.min(river(x, z), 64));
        }
        return size.quay().isPresent() ? List.of(MurimVillageGameTests::coast, (x, z) -> Math.min(coast(x, z), 64)) : List.of((x, z) -> 70, MurimVillageGameTests::hills, MurimVillageGameTests::mountain);
    }

    private static int marsh(int x, int z) {
        return (int) Math.round(61.5 + 1.2 * Math.sin(x / 13.0) + 1.2 * Math.cos(z / 17.0));
    }

    /** The sea is in the south, under a beach. */
    private static int coast(int x, int z) {
        double far = z + 292 + 5 * Math.sin(x / 40.0);
        return (int) Math.round(far > 0 ? Math.max(48, 63 - far * 0.6) : Math.min(76, 63 - far * 0.12));
    }

    /** It goes from west to east, twenty blocks wide, between two banks. */
    private static int river(int x, int z) {
        double far = Math.abs(z + 280 + 3 * Math.sin(x / 40.0)) - 11;
        return (int) Math.round(far < 0 ? Math.max(56, 62 + far * 2) : Math.min(74, 63 + far * 0.12));
    }

    private static IntBinaryOperator water(GameTestHelper h, Kind kind) {
        return size(h, kind).canal().isPresent() ? MurimVillageGameTests::river : MurimVillageGameTests::coast;
    }

    /** The way down that suits this land best. */
    private static Tiers tiers(GameTestHelper h, Kind kind, Relief land, long seed) {
        VillageSize size = size(h, kind);
        List<VillageSize.Tier> wanted = size.tiers().orElseThrow().draw(new LegacyRandomSource(seed));
        return Direction.Plane.HORIZONTAL.stream().map(along -> Tiers.fit(size, wanted, land, new BlockPos(100, 0, -300), along, 63)).min(Comparator.comparingDouble(Tiers::effort)).orElseThrow();
    }

    private static VillagePlanner planner(GameTestHelper h, Kind kind, Ground relief, long seed) {
        RegistryAccess registries = h.getLevel().registryAccess();
        return new VillagePlanner(registries.registryOrThrow(CTDRegistries.VILLAGE_STYLE).get(kind.style()), registries.registryOrThrow(CTDRegistries.VILLAGE_SIZE).get(kind.size()),
                registries.registryOrThrow(CTDRegistries.VILLAGE_BUILDING)::get, template -> h.getLevel().getStructureManager().getOrCreate(template).getSize(), relief, 63, new LegacyRandomSource(seed));
    }

    private static int hills(int x, int z) {
        return (int) Math.round(75 + 2.5 * Math.sin(x / 31.0) + 2.5 * Math.cos(z / 37.0));
    }

    @GameTest(template = "empty")
    public static void sameSeedSameVillage(GameTestHelper h) {
        VillagePlan one = plan(h, PLAIN, MurimVillageGameTests::hills, 3).orElseThrow();
        if (!one.equals(plan(h, PLAIN, MurimVillageGameTests::hills, 3).orElseThrow())) {
            h.fail("Two villages from one seed");
        }
        if (one.equals(plan(h, PLAIN, MurimVillageGameTests::hills, 4).orElseThrow())) {
            h.fail("The same village from two seeds");
        }
        h.succeed();
    }

    /** On flat ground, in the hills, and under a high one. */
    @GameTest(template = "empty")
    public static void plansAreSound(GameTestHelper h) {
        KINDS.forEach(kind -> {
            for (IntBinaryOperator ground : lands(h, kind)) {
                int found = 0;
                for (int seed = 0; seed < PLANS; seed++) {
                    Optional<VillagePlan> plan = plan(h, kind, ground, seed);
                    if (plan.isPresent()) {
                        found++;
                        check(h, plan.get(), kind, kind + " seed " + seed + ": ");
                    }
                }
                if (found < PLANS * 9 / 10) {
                    h.fail(kind + ": " + found + " plans in " + PLANS);
                }
            }
        });
        h.succeed();
    }

    /** Ten blocks high, behind the place of the village. */
    private static int mountain(int x, int z) {
        return (int) Math.round(70 + 10 * Mth.clamp((-340 - z) / 20.0, 0, 1));
    }

    /** The dojo of a middle village is over it: on the hill when there is one, on its terrace otherwise. */
    @GameTest(template = "empty")
    public static void dojoStandsOverTheVillage(GameTestHelper h) {
        for (int seed = 0; seed < PLANS; seed++) {
            VillagePlan flat = plan(h, kind("medium", "temperate"), (x, z) -> 70, seed).orElseThrow();
            VillagePlan high = plan(h, kind("medium", "temperate"), MurimVillageGameTests::mountain, seed).orElseThrow();
            if (flat.buildings().getFirst().footing() != VillagePlan.Footing.RAISED || flat.buildings().getFirst().ground() != 76) {
                h.fail("No terrace: " + flat.buildings().getFirst());
            }
            if (high.buildings().getFirst().footing() != VillagePlan.Footing.FLAT || high.buildings().getFirst().ground() < 78) {
                h.fail("Not on the hill: " + high.buildings().getFirst());
            }
        }
        h.succeed();
    }

    /** One walks all around a town on its wall, through its towers and over its gates, and comes up there by stairs. */
    @GameTest(template = "empty")
    public static void wallGoesAroundTheTown(GameTestHelper h) {
        for (IntBinaryOperator ground : List.<IntBinaryOperator>of((x, z) -> 70, MurimVillageGameTests::hills)) {
            for (int seed = 0; seed < PLANS; seed++) {
                for (Kind kind : KINDS) {
                    if (kind.bulk().equals("large")) {
                        IntBinaryOperator land = size(h, kind).quay().isPresent() ? water(h, kind) : ground;
                        plan(h, kind, land, seed).ifPresent(town -> checkWall(h, town, land));
                    }
                }
            }
        }
        h.succeed();
    }

    /** All around a fort there is a stake, or a gate, with no hole one could go through. */
    @GameTest(template = "empty")
    public static void palisadeIsClosed(GameTestHelper h) {
        for (Kind kind : List.of(kind("small", "badlands"), kind("medium", "badlands"))) {
            int posterns = 0;
            for (int seed = 0; seed < PLANS; seed++) {
                Optional<VillagePlan> plan = plan(h, kind, MurimVillageGameTests::hills, seed);
                if (plan.isPresent()) {
                    posterns += checkPalisade(h, plan.get(), kind + " seed " + seed + ": ");
                }
            }
            CTDMod.LOGGER.info("FORT {}: {} posterns in {}", kind, posterns, PLANS);
            if (posterns < PLANS / 2) {
                h.fail(kind + ": only " + posterns + " posterns");
            }
        }
        h.succeed();
    }

    /** Goes from the square as far as it can, over anything but stakes and gates. @return how many ways out there are but the main gate */
    private static int checkPalisade(GameTestHelper h, VillagePlan fort, String which) {
        Map<Long, VillagePlan.Fixture> stakes = new HashMap<>();
        fort.fixtures().stream().filter(fixture -> fixture.fitting() == Fitting.STAKE).forEach(stake -> stakes.put(stake.pos().atY(0).asLong(), stake));
        List<Placed> gates = fort.buildings().stream().filter(placed -> placed.footing() == VillagePlan.Footing.THROUGH).toList();
        Set<Long> seen = new HashSet<>(stakes.keySet());
        gates.forEach(gate -> BlockPos.betweenClosed(gate.box().minX(), 0, gate.box().minZ(), gate.box().maxX(), 0, gate.box().maxZ()).forEach(at -> seen.add(at.asLong())));
        Deque<Long> next = new ArrayDeque<>(List.of(fort.square().atY(0).asLong()));
        while (!next.isEmpty()) {
            BlockPos at = BlockPos.of(next.poll());
            if (at.distManhattan(fort.square().atY(0)) > 300) {
                h.fail(which + "the palisade is open");
            }
            Direction.Plane.HORIZONTAL.stream().map(side -> at.relative(side).asLong()).filter(seen::add).forEach(next::add);
        }
        for (VillagePlan.Fixture stake : stakes.values()) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                VillagePlan.Fixture other = stakes.get(stake.pos().relative(side).atY(0).asLong());
                // From the ground next to it, it is too high to be jumped
                if (other != null && stake.pos().getY() + stake.variant() < other.pos().getY() + 3) {
                    h.fail(which + "a low stake at " + stake.pos());
                }
            }
        }
        for (Placed placed : fort.buildings()) {
            if (!placed.isWild() && placed.footing() != VillagePlan.Footing.THROUGH && !seen.contains(placed.box().getCenter().atY(0).asLong())) {
                h.fail(which + placed.id() + " is out of the palisade");
            }
        }
        return gates.size() - 1;
    }

    private static void checkWall(GameTestHelper h, VillagePlan town, IntBinaryOperator ground) {
        List<Placed> gates = town.buildings().stream().filter(placed -> placed.footing() == VillagePlan.Footing.THROUGH || placed.footing() == VillagePlan.Footing.ASTRIDE).toList();
        List<Placed> towers = town.buildings().stream().filter(placed -> placed.footing() == VillagePlan.Footing.TOWER).toList();
        boolean isOpen = town.ways().values().stream().anyMatch(way -> way.surface() == VillagePlan.Surface.QUAY) && town.ways().values().stream().noneMatch(way -> way.surface() == VillagePlan.Surface.CANAL);
        if (gates.size() != (isOpen ? 1 : 2) || towers.size() < 4) {
            h.fail(gates.size() + " gates and " + towers.size() + " towers");
        }
        Set<Long> parapets = new HashSet<>();
        town.fixtures().stream().filter(fixture -> fixture.fitting() != Fitting.LINE_X && fixture.fitting() != Fitting.LINE_Z).forEach(fixture -> parapets.add(fixture.pos().atY(0).asLong()));
        Map<Long, Integer> walk = new HashMap<>();
        town.ways().forEach((column, way) -> {
            if (way.surface() == VillagePlan.Surface.WALL && !parapets.contains(column)) {
                walk.put(column, way.y());
            }
        });
        for (Placed gate : gates) {
            BlockPos.betweenClosed(gate.box().minX(), 0, gate.box().minZ(), gate.box().maxX(), 0, gate.box().maxZ()).forEach(at -> walk.put(at.asLong(), gate.ground() + 6));
        }
        Deque<Long> next = new ArrayDeque<>(List.of(BlockPos.asLong(towers.getFirst().box().getCenter().getX(), 0, towers.getFirst().box().getCenter().getZ())));
        Set<Long> reached = new HashSet<>();
        while (!next.isEmpty()) {
            long column = next.poll();
            if (reached.add(column)) {
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    long other = BlockPos.of(column).relative(side).asLong();
                    if (walk.containsKey(other) && Math.abs(walk.get(other) - walk.get(column)) <= 1) {
                        next.add(other);
                    }
                }
            }
        }
        if (reached.size() != walk.size()) {
            h.fail("The wall is cut: " + reached.size() + " of " + walk.size());
        }
        if (reached.stream().filter(column -> walk.get(column) <= ground.applyAsInt(BlockPos.getX(column), BlockPos.getZ(column)) + 2).count() < 4) {
            h.fail("No stairs to the wall");
        }
    }

    private static void check(GameTestHelper h, VillagePlan plan, Kind kind, String which) {
        List<Placed> buildings = plan.buildings().stream().filter(placed -> !placed.isWild()).toList();
        if (buildings.size() < kind.buildings()) {
            h.fail(which + buildings.size() + " buildings");
        }
        if (plan.buildings().stream().filter(Placed::isHome).mapToInt(placed -> placed.building().homes()).sum() < kind.people()) {
            h.fail(which + "nobody lives there");
        }
        for (int i = 0; i < plan.buildings().size(); i++) {
            for (int j = 0; j < i; j++) {
                if (plan.buildings().get(i).box().intersects(plan.buildings().get(j).box())) {
                    h.fail(which + plan.buildings().get(i).id() + " is in " + plan.buildings().get(j).id());
                }
            }
        }
        Set<BlockPos> reached = walk(plan);
        for (Placed placed : buildings) {
            if (placed.footing() == VillagePlan.Footing.TOWER || placed.footing() == VillagePlan.Footing.LONE) {
                continue;
            }
            if (placed.footing() == VillagePlan.Footing.AFLOAT) {
                if (buildings.stream().noneMatch(pier -> pier.footing() == VillagePlan.Footing.PIER && pier.box().isInside(placed.door())) && !reached.contains(placed.door())) {
                    h.fail(which + "no pier to " + placed.id());
                }
                continue;
            }
            // One goes through a gate over the water on its sides
            if (placed.footing() == VillagePlan.Footing.ASTRIDE ? reached.stream().noneMatch(at -> at.distManhattan(placed.door()) < 8) : !reached.contains(placed.door())) {
                h.fail(which + "no way to " + placed.id() + " at " + placed.door());
            }
            if (Math.abs(placed.door().getY() - placed.ground()) > 1) {
                h.fail(which + "a high step to " + placed.id());
            }
        }
        List<BlockPos> lights = plan.fixtures().stream().filter(fixture -> fixture.fitting().isLight()).map(VillagePlan.Fixture::pos).toList();
        for (BlockPos at : reached) {
            if (lights.stream().noneMatch(light -> light.distManhattan(at.above()) < DARK) && buildings.stream().noneMatch(placed -> at.getX() >= placed.box().minX() && at.getX() <= placed.box().maxX() && at.getZ() >= placed.box().minZ() && at.getZ() <= placed.box().maxZ())) {
                h.fail(which + "dark at " + at);
            }
        }
    }

    /** All the ground that can be reached from the entrance, one step at a time, around what stands there. */
    private static Set<BlockPos> walk(VillagePlan plan) {
        Set<Long> blocked = new HashSet<>();
        List<BoundingBox> bridges = new ArrayList<>();
        plan.fixtures().stream().filter(fixture -> NARROW.contains(fixture.fitting())).forEach(fixture -> blocked.add(fixture.pos().atY(0).asLong()));
        for (Placed placed : plan.buildings()) {
            if (placed.footing() == VillagePlan.Footing.OVER || placed.footing() == VillagePlan.Footing.THROUGH || placed.footing() == VillagePlan.Footing.ASTRIDE) {
                bridges.add(placed.box());
                continue;
            }
            BlockPos.betweenClosed(placed.box().minX(), 0, placed.box().minZ(), placed.box().maxX(), 0, placed.box().maxZ()).forEach(at -> blocked.add(at.asLong()));
        }
        // One does not swim, nor go through a gate on the water
        plan.ways().forEach((column, way) -> {
            if (way.surface() == VillagePlan.Surface.CANAL && bridges.stream().noneMatch(bridge -> bridge.minY() >= way.y() && bridge.isInside(BlockPos.of(column).atY(bridge.minY())))) {
                blocked.add(column);
            }
        });
        Set<BlockPos> reached = new HashSet<>();
        Deque<BlockPos> next = new ArrayDeque<>(List.of(plan.entrance()));
        while (!next.isEmpty()) {
            BlockPos at = next.poll();
            if (!reached.add(at)) {
                continue;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                long column = at.relative(side).atY(0).asLong();
                VillagePlan.Way way = plan.ways().get(column);
                if (way != null && !blocked.contains(column) && Math.abs(way.y() - at.getY()) <= 1) {
                    next.add(at.relative(side).atY(way.y()));
                }
            }
        }
        return reached;
    }

    /** Every building named by a style is there, and so is its template. */
    @GameTest(template = "empty")
    public static void stylesAreWhole(GameTestHelper h) {
        RegistryAccess registries = h.getLevel().registryAccess();
        var buildings = registries.registryOrThrow(CTDRegistries.VILLAGE_BUILDING);
        for (VillageBuilding building : buildings) {
            if (h.getLevel().getStructureManager().get(building.template()).isEmpty()) {
                h.fail("No template " + building.template());
            }
        }
        for (VillageStyle style : registries.registryOrThrow(CTDRegistries.VILLAGE_STYLE)) {
            style.buildings().values().stream().flatMap(List::stream).filter(id -> !buildings.containsKey(id)).findFirst().ifPresent(id -> h.fail("No building " + id));
            for (VillageStyle.Sects line : style.sects()) {
                for (ResourceLocation sect : line.among()) {
                    if (sect.equals(DEMONS) || !registries.registryOrThrow(CTDRegistries.SECT).containsKey(sect)) {
                        h.fail("A village of " + sect);
                    }
                }
            }
        }
        h.succeed();
    }

    /** The old ones are gone where ours are, and the game takes ours for villages. */
    @GameTest(template = "empty")
    public static void villagesAreFound(GameTestHelper h) {
        RegistryAccess registries = h.getLevel().registryAccess();
        var old = registries.registryOrThrow(Registries.STRUCTURE_SET).getOrThrow(BuiltinStructureSets.VILLAGES).structures();
        if (old.size() != 5) {
            h.fail("Old villages: " + old);
        }
        var structures = registries.registryOrThrow(Registries.STRUCTURE);
        if (KINDS.stream().anyMatch(kind -> !structures.getHolderOrThrow(kind.structure()).is(StructureTags.VILLAGE)
                || !structures.getHolderOrThrow(kind.structure()).is(TagKey.create(Registries.STRUCTURE, id("murim_village/" + kind.bulk())))) || !structures.getHolderOrThrow(BuiltinStructures.VILLAGE_DESERT).is(StructureTags.VILLAGE)) {
            h.fail("Not a village");
        }
        // The game leaves its own when ours may be close
        var murim = registries.registryOrThrow(Registries.STRUCTURE_SET).getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, id("murim_villages")));
        var others = registries.registryOrThrow(Registries.STRUCTURE_SET).getOrThrow(BuiltinStructureSets.VILLAGES).placement();
        var world = registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions().get(LevelStem.OVERWORLD).orElseThrow().generator();
        var state = world.createState(registries.lookupOrThrow(Registries.STRUCTURE_SET), RandomState.create(registries.asGetterLookup(), NoiseGeneratorSettings.OVERWORLD, SEED), SEED);
        int kept = 0;
        for (int x = -200; x <= 200; x++) {
            for (int z = -200; z <= 200; z++) {
                if (others.isStructureChunk(state, x, z)) {
                    kept++;
                    if (state.hasStructureChunkInRange(murim, x, z, 14)) {
                        h.fail("Two villages at " + x + " " + z);
                    }
                }
            }
        }
        if (kept < 60) {
            h.fail("Only " + kept + " villages of the game");
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void smallVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, PLAIN);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void mediumVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("medium", "temperate"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void largeVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("large", "temperate"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void smallDesertVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("small", "desert"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void mediumDesertVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("medium", "desert"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void largeDesertVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("large", "desert"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void smallBadlandsVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("small", "badlands"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void mediumBadlandsVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("medium", "badlands"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void largeBadlandsVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("large", "badlands"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void smallSnowyVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("small", "snowy"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void mediumSnowyVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("medium", "snowy"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void largeSnowyVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("large", "snowy"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void smallMountainVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("small", "mountain"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void mediumMountainVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("medium", "mountain"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void smallSwampVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("small", "swamp"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void mediumSwampVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("medium", "swamp"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void smallHarborVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("small", "harbor"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void mediumHarborVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("medium", "harbor"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void largeHarborVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("large", "harbor"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void smallRiverVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("small", "river"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void mediumRiverVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("medium", "river"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void largeRiverVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, kind("large", "river"));
    }

    private static void findTheirPlace(GameTestHelper h, Kind kind) {
        ServerLevel level = h.getLevel();
        RegistryAccess registries = level.registryAccess();
        ChunkGenerator world = registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions().get(LevelStem.OVERWORLD).orElseThrow().generator();
        RandomState noise = RandomState.create(registries.asGetterLookup(), NoiseGeneratorSettings.OVERWORLD, SEED);
        BiomeSource biomes = world.getBiomeSource();
        Structure village = registries.registryOrThrow(Registries.STRUCTURE).getOrThrow(kind.structure());
        List<ChunkPos> home = new ArrayList<>();
        for (int x = -WIDE; x <= WIDE && home.size() < 30; x += 20) {
            for (int z = -WIDE; z <= WIDE && home.size() < 30; z += 20) {
                if (village.biomes().contains(biomes.getNoiseBiome(x * 4, 18, z * 4, noise.sampler()))) {
                    // A river is too narrow for a village to start in it: its middle is this far behind the bank
                    home.add(new ChunkPos(size(h, kind).canal().isPresent() ? x + INLAND : x, z));
                }
            }
        }
        int found = 0;
        List<Long> times = new ArrayList<>();
        BlockPos one = null;
        for (ChunkPos chunk : home) {
            long start = System.nanoTime();
            StructureStart placed = village.generate(registries, world, biomes, noise, level.getStructureManager(), SEED, chunk, 0, level, village.biomes()::contains);
            times.add((System.nanoTime() - start) / 1_000_000);
            if (placed.isValid()) {
                found++;
                one = placed.getBoundingBox().getCenter();
                BoundingBox box = BoundingBox.encapsulatingBoxes(placed.getPieces().stream().map(StructurePiece::getBoundingBox).toList()).orElseThrow();
                BlockPos middle = chunk.getMiddleBlockPosition(0);
                // The game does not build further than eight chunks from the one it starts in
                if (Math.max(Math.max(middle.getX() - box.minX(), box.maxX() - middle.getX()), Math.max(middle.getZ() - box.minZ(), box.maxZ() - middle.getZ())) > FURTHEST) {
                    h.fail("Too far: " + box);
                }
                saved(h, placed);
            }
        }
        CTDMod.LOGGER.info("VILLAGE {} {}/{} {} in {} ms", kind, found, home.size(), one, times);
        // One is not always at home there: its middle may be out of its biomes
        if (found * 30 < home.size() * SHARES.getOrDefault(kind.toString(), 24)) {
            h.fail("A place " + found + " times in " + home.size());
        }
        h.succeed();
    }

    /** Full of water from the basin to the river, with stairs to come out of it, and bridges over it. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void canalsComeToTheRiver(GameTestHelper h) {
        for (Kind kind : List.of(kind("small", "river"), kind("medium", "river"), kind("large", "river"))) {
            for (int seed = 0; seed < PLANS; seed++) {
                Optional<VillagePlan> found = plan(h, kind, MurimVillageGameTests::river, seed);
                if (found.isEmpty()) {
                    continue;
                }
                VillagePlan plan = found.get();
                String which = kind + " seed " + seed + ": ";
                Set<Long> water = new HashSet<>();
                plan.ways().forEach((column, way) -> {
                    if (way.surface() == VillagePlan.Surface.CANAL) {
                        water.add(column);
                    }
                });
                Set<Long> seen = new HashSet<>(List.of(water.iterator().next()));
                Deque<Long> next = new ArrayDeque<>(seen);
                boolean isRiver = false;
                while (!next.isEmpty()) {
                    BlockPos at = BlockPos.of(next.poll());
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        long other = at.relative(side).asLong();
                        if (water.contains(other)) {
                            if (seen.add(other)) {
                                next.add(other);
                            }
                        } else {
                            VillagePlan.Way way = plan.ways().get(other);
                            isRiver |= way == null && river(BlockPos.getX(other), BlockPos.getZ(other)) < 62;
                            if (way != null && way.surface() != VillagePlan.Surface.BANK) {
                                h.fail(which + way + " by the water");
                            }
                        }
                    }
                }
                if (seen.size() != water.size() || !isRiver) {
                    h.fail(which + "the canal is cut");
                }
                if (plan.fixtures().stream().filter(fixture -> fixture.fitting() == Fitting.PLANT).anyMatch(plant -> !water.contains(plant.pos().atY(0).asLong()))) {
                    h.fail(which + "a plant on the ground");
                }
                List<BlockPos> steps = plan.fixtures().stream().filter(fixture -> fixture.fitting() == Fitting.STEP).map(VillagePlan.Fixture::pos).toList();
                if (steps.size() < 12) {
                    h.fail(which + "no way out of the water");
                }
                for (Placed placed : plan.buildings()) {
                    boolean isAbove = placed.footing() != VillagePlan.Footing.FLAT && placed.footing() != VillagePlan.Footing.RAISED && !placed.isWild();
                    if (!isAbove && BlockPos.betweenClosedStream(placed.box().minX(), 0, placed.box().minZ(), placed.box().maxX(), 0, placed.box().maxZ()).anyMatch(at -> water.contains(at.asLong()))) {
                        h.fail(which + placed.id() + " is in the water");
                    }
                }
                long bridges = plan.buildings().stream().filter(placed -> placed.footing() == VillagePlan.Footing.OVER).count();
                long boats = plan.buildings().stream().filter(placed -> placed.footing() == VillagePlan.Footing.AFLOAT).count();
                if (bridges != BRIDGES.get(kind.bulk()) || boats < BOATS.get(kind.bulk())) {
                    h.fail(which + bridges + " bridges, " + boats + " boats");
                }
            }
        }
        h.succeed();
    }

    /** On a cliff over the sea: the land is made for it, all of it is dry, and it comes back to what is around. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void landIsShaped(GameTestHelper h) {
        IntBinaryOperator cliff = (x, z) -> x < 90 ? 40 : Math.min(150, 70 + (x - 90) * 2);
        for (Kind kind : KINDS) {
            // Nothing is shaped under stilts
            for (int seed = 0; seed < 8 && size(h, kind).stilts().isEmpty(); seed++) {
                boolean isQuay = size(h, kind).quay().isPresent();
                Relief land = new Relief(isQuay ? water(h, kind) : cliff);
                BlockPos centre = new BlockPos(100, 0, -300);
                boolean isTiered = size(h, kind).tiers().isPresent();
                Tiers tiers = isTiered ? tiers(h, kind, land, seed) : null;
                Shore shore = isQuay ? shore(h, kind, land) : null;
                Ground shaped = isTiered ? tiers : isQuay ? shore : land.soften(centre, size(h, kind).reach(), 63);
                VillagePlan plan = (isTiered ? planner(h, kind, shaped, seed).plan(tiers) : isQuay ? planner(h, kind, shaped, seed).plan(shore) : planner(h, kind, shaped, seed).plan(centre, false)).orElse(null);
                if (plan == null) {
                    h.fail(kind + " finds no place on shaped land");
                    return;
                }
                Earthwork earth = new Earthwork(plan, h.getLevel().registryAccess().registryOrThrow(CTDRegistries.VILLAGE_STYLE).get(kind.style()).earth(), land, shaped, 63, new BoundingBox(centre).inflatedBy(200));
                for (Placed placed : earth.settle(plan).buildings()) {
                    BlockPos middle = placed.box().getCenter();
                    if (placed.footing() == VillagePlan.Footing.PIER || placed.footing() == VillagePlan.Footing.AFLOAT) {
                        // The land of a canal is dug once it is shaped
                        if (size(h, kind).canal().isEmpty() && earth.cell(middle.getX(), middle.getZ()).isPresent()) {
                            h.fail(kind + ": the sea is filled under " + placed.id());
                        }
                        continue;
                    }
                    int ground = earth.cell(middle.getX(), middle.getZ()).filter(Earthwork.Cell::isVillage).orElseThrow().level();
                    if (ground < 63 || placed.footing() == VillagePlan.Footing.FLAT && Math.abs(ground - placed.ground()) > 6) {
                        h.fail(kind + ": " + placed.id() + " at " + placed.ground() + " over " + ground);
                    }
                }
                for (int x = earth.bounds().minX(); x < earth.bounds().maxX(); x++) {
                    for (int z = earth.bounds().minZ(); z < earth.bounds().maxZ(); z++) {
                        var here = earth.cell(x, z);
                        var next = earth.cell(x + 1, z);
                        if (here.isPresent() && next.isPresent() && here.get().isVillage() && next.get().isVillage() && Math.abs(here.get().level() - next.get().level()) > 1
                                // A tier ends at once, over a wall
                                && !(isTiered && Math.abs(here.get().level() - next.get().level()) >= 3)) {
                            h.fail(kind + ": a step at " + x + " " + z);
                        }
                    }
                }
            }
        }
        h.succeed();
    }

    /** Over the water and the land, with a rail wherever one could fall, and a ladder to come back up. */
    @GameTest(template = "empty")
    public static void decksAreRailed(GameTestHelper h) {
        for (Kind kind : List.of(kind("small", "swamp"), kind("medium", "swamp"))) {
            for (IntBinaryOperator ground : lands(h, kind)) {
                for (int seed = 0; seed < PLANS / 4; seed++) {
                    VillagePlan plan = plan(h, kind, ground, seed).orElse(null);
                    if (plan == null) {
                        continue;
                    }
                    String which = kind + " seed " + seed + ": ";
                    Set<Long> railed = new HashSet<>();
                    plan.fixtures().stream().filter(fixture -> fixture.fitting() == Fitting.PARAPET).forEach(fixture -> railed.add(fixture.pos().atY(0).asLong()));
                    int ladders = (int) plan.fixtures().stream().filter(fixture -> fixture.fitting() == Fitting.LADDER).count();
                    int open = 0;
                    for (Map.Entry<Long, VillagePlan.Way> way : plan.ways().entrySet()) {
                        BlockPos at = BlockPos.of(way.getKey());
                        if (way.getValue().y() < 63 || way.getValue().surface() != VillagePlan.Surface.DECK && way.getValue().surface() != VillagePlan.Surface.PILE) {
                            h.fail(which + way.getValue() + " at " + at);
                        }
                        if (!railed.contains(way.getKey()) && Direction.Plane.HORIZONTAL.stream().map(at::relative)
                                .anyMatch(next -> !plan.ways().containsKey(next.asLong()) && plan.buildings().stream().noneMatch(placed -> !placed.isWild() && placed.box().isInside(next.atY(placed.box().minY()))))) {
                            open++;
                        }
                    }
                    // The end of the street, on the land, and where the ladders are: with their two sides
                    if (ladders == 0 || open > ladders * 3 + 7) {
                        h.fail(which + open + " open places and " + ladders + " ladders");
                    }
                    for (Placed placed : plan.buildings()) {
                        if (!placed.isWild() && placed.ground() < 64) {
                            h.fail(which + placed.id() + " in the water");
                        }
                    }
                }
            }
        }
        h.succeed();
    }

    /** Piers go out over deep water, and what is moored there is out of the land. */
    @GameTest(template = "empty")
    public static void piersAreAtSea(GameTestHelper h) {
        for (Kind kind : List.of(kind("small", "harbor"), kind("medium", "harbor"), kind("large", "harbor"))) {
            int ships = 0;
            for (int seed = 0; seed < PLANS / 4; seed++) {
                VillagePlan plan = plan(h, kind, MurimVillageGameTests::coast, seed).orElseThrow();
                for (Placed placed : plan.buildings()) {
                    int bottom = coast(placed.box().getCenter().getX(), placed.box().maxZ());
                    switch (placed.footing()) {
                        case PIER, AFLOAT -> {
                            ships += placed.footing() == VillagePlan.Footing.AFLOAT ? 1 : 0;
                            if (bottom > 61) {
                                h.fail(kind + " seed " + seed + ": " + placed.id() + " over " + bottom);
                            }
                        }
                        default -> {
                            if (placed.ground() < 63) {
                                h.fail(kind + " seed " + seed + ": " + placed.id() + " in the water");
                            }
                        }
                    }
                }
            }
            if (ships == 0) {
                h.fail(kind + ": no ship");
            }
        }
        h.succeed();
    }

    /** One goes from the gate to each tier, down to up, on foot; the highest wall is no more than the land asks for. */
    @GameTest(template = "empty")
    public static void tiersAreJoined(GameTestHelper h) {
        for (Kind kind : List.of(kind("small", "mountain"), kind("medium", "mountain"))) {
            for (int fall = 0; fall <= 60; fall += 20) {
                double slope = fall / 160.0;
                for (int seed = 0; seed < PLANS / 4; seed++) {
                    String which = kind + " falling by " + fall + ", seed " + seed + ": ";
                    Relief land = new Relief((x, z) -> (int) Math.round(120 + (z + 300) * slope));
                    Tiers tiers = tiers(h, kind, land, seed);
                    VillagePlan plan = planner(h, kind, tiers, seed).plan(tiers).orElse(null);
                    if (plan == null) {
                        h.fail(which + "no village");
                        return;
                    }
                    Set<BlockPos> reached = walk(plan);
                    for (int i = 0; i < tiers.all().size(); i++) {
                        Tiers.Tier tier = tiers.all().get(i);
                        if (reached.stream().filter(at -> at.getY() == tier.level()).count() < 100) {
                            h.fail(which + "no way to tier " + i);
                        }
                        if (i > 0) {
                            int high = tiers.all().get(i - 1).level() - tier.level();
                            if (high < 3 || high > 8 || fall == 0 && high != 3) {
                                h.fail(which + "a wall of " + high);
                            }
                        }
                    }
                    if (plan.buildings().getFirst().ground() != tiers.all().getFirst().level() || plan.entrance().getY() != tiers.all().getLast().level()) {
                        h.fail(which + "upside down");
                    }
                }
            }
        }
        h.succeed();
    }

    /** The edge of a tier, as it is built: a wall down to the next one, and something to hold on to over it. */
    @GameTest(template = "empty")
    public static void tiersHaveParapets(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(BlockPos.ZERO).above(180);
        Kind kind = kind("small", "mountain");
        VillageSize size = size(h, kind);
        Relief land = new Relief((x, z) -> at.getY());
        Tiers tiers = Tiers.fit(size, size.tiers().orElseThrow().draw(new LegacyRandomSource(1)), land, at, Direction.SOUTH, 63);
        VillagePlan plan = planner(h, kind, tiers, 1).plan(tiers).orElseThrow();
        VillageStyle style = level.registryAccess().registryOrThrow(CTDRegistries.VILLAGE_STYLE).get(kind.style());
        Earthwork earth = new Earthwork(plan, style.earth(), land, tiers, 63, new BoundingBox(at).inflatedBy(134));
        var chunks = level.getChunkSource();
        var context = new Structure.GenerationContext(level.registryAccess(), chunks.getGenerator(), chunks.getGenerator().getBiomeSource(), chunks.randomState(), level.getStructureManager(), SEED, new ChunkPos(at), level, biome -> true);
        var village = new MurimVillageStructure(new Structure.StructureSettings(HolderSet.<Biome>direct(List.<Holder<Biome>>of())), ResourceKey.create(CTDRegistries.VILLAGE_STYLE, kind.style()), ResourceKey.create(CTDRegistries.VILLAGE_SIZE, kind.size()));
        // Away from the street, where the first tier ends
        BlockPos edge = null;
        for (int z = earth.bounds().minZ(); z < earth.bounds().maxZ() && edge == null; z++) {
            if (tiers.height(at.getX() + 20, z) > tiers.height(at.getX() + 20, z + 1)) {
                edge = new BlockPos(at.getX() + 20, (int) tiers.height(at.getX() + 20, z), z);
            }
        }
        int low = (int) tiers.height(edge.getX(), edge.getZ() + 1);
        BoundingBox part = new BoundingBox(edge).inflatedBy(3, 0, 3);
        BoundingBox tall = new BoundingBox(part.minX(), low - 70, part.minZ(), part.maxX(), edge.getY() + 20, part.maxZ());
        village.pieces(context, new MurimVillageStructure.Site(at, plan, Optional.of(earth)), id("wudang")).stream().filter(piece -> piece instanceof EarthPiece && piece.getBoundingBox().intersects(part.minX(), part.minZ(), part.maxX(), part.maxZ()))
                .forEach(piece -> piece.postProcess(level, level.structureManager(), chunks.getGenerator(), level.getRandom(), tall, new ChunkPos(at), at));
        String wrong = null;
        for (int x = part.minX(); x <= part.maxX(); x++) {
            for (int y = low + 1; y <= edge.getY() + 1; y++) {
                if (level.getBlockState(new BlockPos(x, y, edge.getZ())).isAir()) {
                    wrong = "A hole at " + x + " " + y;
                }
            }
            if (!level.getBlockState(new BlockPos(x, low + 1, edge.getZ() + 1)).isAir() || level.getBlockState(new BlockPos(x, low, edge.getZ() + 1)).isAir()) {
                wrong = "The lower tier is not level at " + x;
            }
        }
        BlockPos.betweenClosed(tall.minX(), tall.minY(), tall.minZ(), tall.maxX(), tall.maxY(), tall.maxZ()).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 18));
        if (wrong != null) {
            h.fail(wrong);
        }
        h.succeed();
    }

    /** In the cold, snow covers all but the streets, and the water of the baths stays water. */
    @GameTest(template = "empty")
    public static void coldSparesStreetsAndBaths(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Biome cold = level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(net.minecraft.world.level.biome.Biomes.SNOWY_PLAINS);
        BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
        VillageStyle.Materials materials = level.registryAccess().registryOrThrow(CTDRegistries.VILLAGE_STYLE).get(id("snowy")).materials();
        for (int i = 0; i < 40; i++) {
            for (var street : List.of(materials.paving().getState(level.getRandom(), at), materials.path().getState(level.getRandom(), at), materials.step())) {
                level.setBlock(at, street, 18);
                if (Blocks.SNOW.defaultBlockState().canSurvive(level, at.above())) {
                    h.fail("Snow stays on " + street);
                }
            }
        }
        level.setBlock(at, materials.verge(), 18);
        if (!Blocks.SNOW.defaultBlockState().canSurvive(level, at.above())) {
            h.fail("No snow next to the streets");
        }
        level.setBlock(at, Blocks.WATER.defaultBlockState(), 18);
        if (!cold.shouldFreeze(level, at, false)) {
            h.fail("Even water does not freeze here: this test says nothing");
        }
        int warm = 0;
        for (String bath : List.of("baths", "baths_roofed", "ice_pond", "ice_pond_long", "spring", "spring_left")) {
            var template = level.getStructureManager().get(id("village/murim/" + bath)).orElseThrow();
            for (var block : template.filterBlocks(BlockPos.ZERO, new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(), Blocks.LIGHT)) {
                level.setBlock(at, block.state(), 18);
                if (level.getFluidState(at).isEmpty() || cold.shouldFreeze(level, at, false)) {
                    h.fail(bath + " freezes");
                }
                warm++;
            }
            if (!template.filterBlocks(BlockPos.ZERO, new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(), Blocks.WATER).isEmpty()) {
                h.fail("Water that can freeze in " + bath);
            }
        }
        level.setBlock(at, Blocks.AIR.defaultBlockState(), 18);
        if (warm < 100) {
            h.fail("Only " + warm + " blocks of hot water");
        }
        h.succeed();
    }

    /** What the world keeps of a village half built. */
    private static void saved(GameTestHelper h, StructureStart start) {
        StructurePieceSerializationContext context = StructurePieceSerializationContext.fromLevel(h.getLevel());
        for (StructurePiece piece : start.getPieces()) {
            CompoundTag tag = piece.createTag(context);
            if (!piece.getType().load(context, tag).createTag(context).equals(tag)) {
                h.fail("Not kept: " + piece);
            }
        }
    }

    /** A dojo and a house, high over the tests. */
    @GameTest(template = "empty")
    public static void peopleLiveThere(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(BlockPos.ZERO).above(180);
        VillagePlan whole = plan(h, PLAIN, (x, z) -> at.getY(), 3).orElseThrow();
        Placed dojo = move(whole, "dojo", at);
        Placed house = move(whole, "small", at.south(60));
        var chunks = level.getChunkSource();
        var context = new Structure.GenerationContext(level.registryAccess(), chunks.getGenerator(), chunks.getGenerator().getBiomeSource(), chunks.randomState(), level.getStructureManager(), SEED, new ChunkPos(at), level, biome -> true);
        var village = new MurimVillageStructure(new Structure.StructureSettings(HolderSet.<Biome>direct(List.<Holder<Biome>>of())), ResourceKey.create(CTDRegistries.VILLAGE_STYLE, TEMPERATE), ResourceKey.create(CTDRegistries.VILLAGE_SIZE, SMALL));
        List<StructurePiece> pieces = village.pieces(context, new MurimVillageStructure.Site(at, new VillagePlan(List.of(dojo, house), java.util.Map.of(), List.of(), at, at), Optional.empty()), id("tang"));
        BoundingBox all = BoundingBox.encapsulatingBoxes(pieces.stream().map(StructurePiece::getBoundingBox).toList()).orElseThrow();
        pieces.forEach(piece -> piece.postProcess(level, level.structureManager(), chunks.getGenerator(), level.getRandom(), all, new ChunkPos(at), at));
        int banners = 0;
        int stores = 0;
        for (BlockPos pos : BlockPos.betweenClosed(all.minX(), all.minY(), all.minZ(), all.maxX(), all.maxY(), all.maxZ())) {
            var state = level.getBlockState(pos);
            if (state.is(Blocks.STRUCTURE_BLOCK)) {
                h.fail("A mark is left at " + pos);
            }
            if (state.getBlock() instanceof SectBannerBlock banner) {
                if (!banner.sect().equals("tang")) {
                    h.fail("The banner of " + banner.sect());
                }
                banners++;
            }
            if (level.getBlockEntity(pos) instanceof StorageEntity store && store.getLootTable() != null) {
                stores++;
                if (level.getServer().reloadableRegistries().getLootTable(store.getLootTable()) == net.minecraft.world.level.storage.loot.LootTable.EMPTY) {
                    h.fail("No loot table " + store.getLootTable());
                }
            }
        }
        List<Entity> people = level.getEntitiesOfClass(Entity.class, AABB.of(all));
        long members = people.stream().filter(one -> one instanceof WanderingCultivator cultivator && cultivator.member().filter(place -> place.sect().equals(id("tang"))).isPresent() && cultivator.hasData(CTDAttachments.DUTY)).count();
        long villagers = people.stream().filter(Villager.class::isInstance).count();
        people.forEach(Entity::discard);
        BlockPos.betweenClosed(all.minX(), all.minY() - 24, all.minZ(), all.maxX(), all.maxY(), all.maxZ()).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 18));
        if (members != 3 || villagers != 1 || banners < 2 || stores < 2) {
            h.fail(members + " members, " + villagers + " villagers, " + banners + " banners, " + stores + " stores");
        }
        h.succeed();
    }

    /** Horses in their boxes, and camels tied to a post. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void animalsLiveThere(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(BlockPos.ZERO).above(180);
        // Beasts are only seen in chunks that live, and how far those go depends on where the test is run.
        // Not let go of afterwards: the tests next to this one stand on the same chunks and would freeze
        List<ChunkPos> under = ChunkPos.rangeClosed(new ChunkPos(at.offset(-16, 0, -16)), new ChunkPos(at.offset(64, 0, 96))).toList();
        under.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, true));
        h.startSequence()
                .thenWaitUntil(() -> {
                    if (!under.stream().allMatch(chunk -> level.isPositionEntityTicking(chunk.getWorldPosition()))) {
                        h.fail("chunks are loading");
                    }
                })
                .thenExecute(() -> {
                    String wrong = beasts(h, level, at);
                    if (!wrong.isEmpty()) {
                        h.fail(wrong);
                    }
                })
                .thenSucceed();
    }

    /** Builds a relay, a caravan and a pier, counts who is there and takes all away. What is wrong, or nothing. */
    private static String beasts(GameTestHelper h, ServerLevel level, BlockPos at) {
        VillagePlan whole = plan(h, PLAIN, (x, z) -> at.getY(), 3).orElseThrow();
        List<Placed> houses = List.of(move(whole, "relay", at), move(whole, "caravan", at.south(60)), move(whole, "pier", at.east(40)));
        var chunks = level.getChunkSource();
        var context = new Structure.GenerationContext(level.registryAccess(), chunks.getGenerator(), chunks.getGenerator().getBiomeSource(), chunks.randomState(), level.getStructureManager(), SEED, new ChunkPos(at), level, biome -> true);
        var village = new MurimVillageStructure(new Structure.StructureSettings(HolderSet.<Biome>direct(List.<Holder<Biome>>of())), ResourceKey.create(CTDRegistries.VILLAGE_STYLE, id("desert")), ResourceKey.create(CTDRegistries.VILLAGE_SIZE, SMALL));
        List<StructurePiece> pieces = village.pieces(context, new MurimVillageStructure.Site(at, new VillagePlan(houses, Map.of(), List.of(), at, at), Optional.empty()), id("peng"));
        BoundingBox all = BoundingBox.encapsulatingBoxes(pieces.stream().map(StructurePiece::getBoundingBox).toList()).orElseThrow();
        pieces.forEach(piece -> piece.postProcess(level, level.structureManager(), chunks.getGenerator(), level.getRandom(), all, new ChunkPos(at), at));
        List<Entity> there = level.getEntitiesOfClass(Entity.class, AABB.of(all));
        long horses = there.stream().filter(one -> one.getType() == EntityType.HORSE).count();
        long camels = there.stream().filter(one -> one.getType() == EntityType.CAMEL && one.saveWithoutId(new CompoundTag()).contains(Leashable.LEASH_TAG)).count();
        long boats = there.stream().filter(one -> one instanceof Boat).count();
        there.forEach(Entity::discard);
        BlockPos.betweenClosed(all.minX(), all.minY() - 24, all.minZ(), all.maxX(), all.maxY(), all.maxZ()).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 18));
        return horses == 2 && camels == 2 && boats == 2 ? "" : horses + " horses, " + camels + " tied camels, " + boats + " boats";
    }

    /** The first building of this name, or that starts by it, taken there. */
    private static Placed move(VillagePlan plan, String name, BlockPos to) {
        Placed dojo = plan.buildings().getFirst();
        VillageBuilding building = new VillageBuilding(id("village/murim/" + name), name.equals("dojo") ? 1 : 0, 0, 1, 0);
        return new Placed(id(name), building, to.above(1 - building.sunk()), Direction.SOUTH, dojo.box(), to.getY(), to, true, VillagePlan.Footing.FLAT);
    }
}
