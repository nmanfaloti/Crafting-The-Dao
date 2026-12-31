package net.ctd.ctdmod.gametest;

import java.util.ArrayDeque;
import java.util.ArrayList;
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
import net.ctd.ctdmod.village.murim.MurimVillageStructure;
import net.ctd.ctdmod.village.murim.block.SectBannerBlock;
import net.ctd.ctdmod.village.murim.furniture.StorageEntity;
import net.ctd.ctdmod.village.murim.plan.Earthwork;
import net.ctd.ctdmod.village.murim.plan.Relief;
import net.ctd.ctdmod.village.murim.plan.VillageBuilding;
import net.ctd.ctdmod.village.murim.plan.VillagePlan;
import net.ctd.ctdmod.village.murim.plan.VillagePlan.Fitting;
import net.ctd.ctdmod.village.murim.plan.VillagePlan.Placed;
import net.ctd.ctdmod.village.murim.plan.VillagePlanner;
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
            new Kind(id("badlands"), id("small_fort"), 11, 7), new Kind(id("badlands"), id("medium_fort"), 24, 16), new Kind(id("badlands"), id("large_fort"), 40, 30));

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
    /** One walks around these. */
    private static final Set<Fitting> NARROW = Set.of(Fitting.LAMP, Fitting.POST, Fitting.PILLAR, Fitting.STAKE);
    private static final int DARK = 13;
    private static final int FURTHEST = 8 * 16 + 8;
    private static final long SEED = 7;
    /** Chunks looked at for places: some lands are rare. */
    private static final int WIDE = 1200;

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name);
    }

    private static Optional<VillagePlan> plan(GameTestHelper h, Kind kind, IntBinaryOperator ground, long seed) {
        VillagePlanner planner = planner(h, kind, new Relief(ground), seed);
        BlockPos centre = new BlockPos(100, 0, -300);
        return planner.plan(centre, true).or(() -> planner.plan(centre, false));
    }

    private static VillagePlanner planner(GameTestHelper h, Kind kind, Relief relief, long seed) {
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
            for (IntBinaryOperator ground : List.<IntBinaryOperator>of((x, z) -> 70, MurimVillageGameTests::hills, MurimVillageGameTests::mountain)) {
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
                        plan(h, kind, ground, seed).ifPresent(town -> checkWall(h, town, ground));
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
        List<Placed> gates = town.buildings().stream().filter(placed -> placed.footing() == VillagePlan.Footing.THROUGH).toList();
        List<Placed> towers = town.buildings().stream().filter(placed -> placed.footing() == VillagePlan.Footing.TOWER).toList();
        if (gates.size() != 2 || towers.size() < 4) {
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
            if (!reached.contains(placed.door())) {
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
        plan.fixtures().stream().filter(fixture -> NARROW.contains(fixture.fitting())).forEach(fixture -> blocked.add(fixture.pos().atY(0).asLong()));
        for (Placed placed : plan.buildings()) {
            if (placed.footing() == VillagePlan.Footing.OVER || placed.footing() == VillagePlan.Footing.THROUGH) {
                continue;
            }
            BlockPos.betweenClosed(placed.box().minX(), 0, placed.box().minZ(), placed.box().maxX(), 0, placed.box().maxZ()).forEach(at -> blocked.add(at.asLong()));
        }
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
                    home.add(new ChunkPos(x, z));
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
        if (found * 10 < home.size() * 8) {
            h.fail("A place " + found + " times in " + home.size());
        }
        h.succeed();
    }

    /** On a cliff over the sea: the land is made for it, all of it is dry, and it comes back to what is around. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void landIsShaped(GameTestHelper h) {
        IntBinaryOperator cliff = (x, z) -> x < 90 ? 40 : Math.min(150, 70 + (x - 90) * 2);
        for (Kind kind : KINDS) {
            for (int seed = 0; seed < 8; seed++) {
                Relief land = new Relief(cliff);
                BlockPos centre = new BlockPos(100, 0, -300);
                Relief shaped = land.soften(centre, 100, 63);
                VillagePlan plan = planner(h, kind, shaped, seed).plan(centre, false).orElse(null);
                if (plan == null) {
                    h.fail(kind + " finds no place on shaped land");
                    return;
                }
                Earthwork earth = new Earthwork(plan, h.getLevel().registryAccess().registryOrThrow(CTDRegistries.VILLAGE_STYLE).get(kind.style()).earth(), land, shaped, 63, new BoundingBox(centre).inflatedBy(134));
                for (Placed placed : earth.settle(plan).buildings()) {
                    BlockPos middle = placed.box().getCenter();
                    int ground = earth.cell(middle.getX(), middle.getZ()).filter(Earthwork.Cell::isVillage).orElseThrow().level();
                    if (ground < 63 || placed.footing() == VillagePlan.Footing.FLAT && Math.abs(ground - placed.ground()) > 6) {
                        h.fail(kind + ": " + placed.id() + " at " + placed.ground() + " over " + ground);
                    }
                }
                for (int x = earth.bounds().minX(); x < earth.bounds().maxX(); x++) {
                    for (int z = earth.bounds().minZ(); z < earth.bounds().maxZ(); z++) {
                        var here = earth.cell(x, z);
                        var next = earth.cell(x + 1, z);
                        if (here.isPresent() && next.isPresent() && here.get().isVillage() && next.get().isVillage() && Math.abs(here.get().level() - next.get().level()) > 1) {
                            h.fail(kind + ": a step at " + x + " " + z);
                        }
                    }
                }
            }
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
        long members = people.stream().filter(one -> one instanceof WanderingCultivator cultivator && cultivator.member().filter(place -> place.sect().equals(id("tang"))).isPresent() && cultivator.hasRestriction()).count();
        long villagers = people.stream().filter(Villager.class::isInstance).count();
        people.forEach(Entity::discard);
        BlockPos.betweenClosed(all.minX(), all.minY() - 24, all.minZ(), all.maxX(), all.maxY(), all.maxZ()).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 18));
        if (members != 3 || villagers != 1 || banners < 2 || stores < 2) {
            h.fail(members + " members, " + villagers + " villagers, " + banners + " banners, " + stores + " stores");
        }
        h.succeed();
    }

    /** Horses in their boxes, and camels tied to a post. */
    @GameTest(template = "empty")
    public static void animalsLiveThere(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(BlockPos.ZERO).above(180);
        VillagePlan whole = plan(h, PLAIN, (x, z) -> at.getY(), 3).orElseThrow();
        List<Placed> houses = List.of(move(whole, "relay", at), move(whole, "caravan", at.south(60)));
        var chunks = level.getChunkSource();
        var context = new Structure.GenerationContext(level.registryAccess(), chunks.getGenerator(), chunks.getGenerator().getBiomeSource(), chunks.randomState(), level.getStructureManager(), SEED, new ChunkPos(at), level, biome -> true);
        var village = new MurimVillageStructure(new Structure.StructureSettings(HolderSet.<Biome>direct(List.<Holder<Biome>>of())), ResourceKey.create(CTDRegistries.VILLAGE_STYLE, id("desert")), ResourceKey.create(CTDRegistries.VILLAGE_SIZE, SMALL));
        List<StructurePiece> pieces = village.pieces(context, new MurimVillageStructure.Site(at, new VillagePlan(houses, Map.of(), List.of(), at, at), Optional.empty()), id("peng"));
        BoundingBox all = BoundingBox.encapsulatingBoxes(pieces.stream().map(StructurePiece::getBoundingBox).toList()).orElseThrow();
        pieces.forEach(piece -> piece.postProcess(level, level.structureManager(), chunks.getGenerator(), level.getRandom(), all, new ChunkPos(at), at));
        List<Entity> there = level.getEntitiesOfClass(Entity.class, AABB.of(all));
        long horses = there.stream().filter(one -> one.getType() == EntityType.HORSE).count();
        long camels = there.stream().filter(one -> one.getType() == EntityType.CAMEL && one.saveWithoutId(new CompoundTag()).contains(Leashable.LEASH_TAG)).count();
        there.forEach(Entity::discard);
        BlockPos.betweenClosed(all.minX(), all.minY() - 24, all.minZ(), all.maxX(), all.maxY(), all.maxZ()).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 18));
        if (horses != 2 || camels != 2) {
            h.fail(horses + " horses, " + camels + " tied camels");
        }
        h.succeed();
    }

    /** The first building of this name, or that starts by it, taken there. */
    private static Placed move(VillagePlan plan, String name, BlockPos to) {
        Placed dojo = plan.buildings().getFirst();
        VillageBuilding building = new VillageBuilding(id("village/murim/" + name), name.equals("dojo") ? 1 : 0, 0, 1, 0);
        return new Placed(id(name), building, to.above(1 - building.sunk()), Direction.SOUTH, dojo.box(), to.getY(), to, true, VillagePlan.Footing.FLAT);
    }
}
