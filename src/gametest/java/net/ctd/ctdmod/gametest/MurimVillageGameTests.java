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
    /** Each size, and how many buildings and people it has at least. */
    private static final Map<ResourceLocation, int[]> SIZES = Map.of(SMALL, new int[] {10, 7}, id("medium"), new int[] {22, 16}, LARGE, new int[] {45, 30});
    private static final int DARK = 13;
    private static final int FURTHEST = 8 * 16 + 8;
    private static final long SEED = 7;

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name);
    }

    private static Optional<VillagePlan> plan(GameTestHelper h, ResourceLocation size, IntBinaryOperator ground, long seed) {
        VillagePlanner planner = planner(h, size, new Relief(ground), seed);
        BlockPos centre = new BlockPos(100, 0, -300);
        return planner.plan(centre, true).or(() -> planner.plan(centre, false));
    }

    private static VillagePlanner planner(GameTestHelper h, ResourceLocation size, Relief relief, long seed) {
        RegistryAccess registries = h.getLevel().registryAccess();
        return new VillagePlanner(registries.registryOrThrow(CTDRegistries.VILLAGE_STYLE).get(TEMPERATE), registries.registryOrThrow(CTDRegistries.VILLAGE_SIZE).get(size),
                registries.registryOrThrow(CTDRegistries.VILLAGE_BUILDING)::get, template -> h.getLevel().getStructureManager().getOrCreate(template).getSize(), relief, 63, new LegacyRandomSource(seed));
    }

    private static int hills(int x, int z) {
        return (int) Math.round(75 + 2.5 * Math.sin(x / 31.0) + 2.5 * Math.cos(z / 37.0));
    }

    @GameTest(template = "empty")
    public static void sameSeedSameVillage(GameTestHelper h) {
        VillagePlan one = plan(h, SMALL, MurimVillageGameTests::hills, 3).orElseThrow();
        if (!one.equals(plan(h, SMALL, MurimVillageGameTests::hills, 3).orElseThrow())) {
            h.fail("Two villages from one seed");
        }
        if (one.equals(plan(h, SMALL, MurimVillageGameTests::hills, 4).orElseThrow())) {
            h.fail("The same village from two seeds");
        }
        h.succeed();
    }

    /** On flat ground, in the hills, and under a high one. */
    @GameTest(template = "empty")
    public static void plansAreSound(GameTestHelper h) {
        SIZES.forEach((size, least) -> {
            for (IntBinaryOperator ground : List.<IntBinaryOperator>of((x, z) -> 70, MurimVillageGameTests::hills, MurimVillageGameTests::mountain)) {
                int found = 0;
                for (int seed = 0; seed < PLANS; seed++) {
                    Optional<VillagePlan> plan = plan(h, size, ground, seed);
                    if (plan.isPresent()) {
                        found++;
                        check(h, plan.get(), least, size + " seed " + seed + ": ");
                    }
                }
                if (found < PLANS * 9 / 10) {
                    h.fail(size + ": " + found + " plans in " + PLANS);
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
            VillagePlan flat = plan(h, id("medium"), (x, z) -> 70, seed).orElseThrow();
            VillagePlan high = plan(h, id("medium"), MurimVillageGameTests::mountain, seed).orElseThrow();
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
                Optional<VillagePlan> plan = plan(h, LARGE, ground, seed);
                plan.ifPresent(town -> checkWall(h, town, ground));
            }
        }
        h.succeed();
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

    private static void check(GameTestHelper h, VillagePlan plan, int[] least, String which) {
        List<Placed> buildings = plan.buildings().stream().filter(placed -> !placed.isWild()).toList();
        if (buildings.size() < least[0]) {
            h.fail(which + buildings.size() + " buildings");
        }
        if (plan.buildings().stream().filter(Placed::isHome).mapToInt(placed -> placed.building().homes()).sum() < least[1]) {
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
            if (placed.footing() == VillagePlan.Footing.TOWER) {
                continue;
            }
            if (!reached.contains(placed.door())) {
                h.fail(which + "no way to " + placed.id() + " at " + placed.door());
            }
            if (Math.abs(placed.door().getY() - placed.ground()) > 1) {
                h.fail(which + "a high step to " + placed.id());
            }
        }
        List<BlockPos> lights = plan.fixtures().stream().filter(fixture -> fixture.fitting() != Fitting.POST).map(VillagePlan.Fixture::pos).toList();
        for (BlockPos at : reached) {
            if (lights.stream().noneMatch(light -> light.distManhattan(at.above()) < DARK) && buildings.stream().noneMatch(placed -> at.getX() >= placed.box().minX() && at.getX() <= placed.box().maxX() && at.getZ() >= placed.box().minZ() && at.getZ() <= placed.box().maxZ())) {
                h.fail(which + "dark at " + at);
            }
        }
    }

    /** All the ground that can be reached from the entrance, one step at a time, around what stands there. */
    private static Set<BlockPos> walk(VillagePlan plan) {
        Set<Long> blocked = new HashSet<>();
        plan.fixtures().stream().filter(fixture -> fixture.fitting() == Fitting.LAMP || fixture.fitting() == Fitting.POST).forEach(fixture -> blocked.add(fixture.pos().atY(0).asLong()));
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
        if (SIZES.keySet().stream().anyMatch(size -> !structures.getHolderOrThrow(structure(size)).is(StructureTags.VILLAGE)
                || !structures.getHolderOrThrow(structure(size)).is(TagKey.create(Registries.STRUCTURE, id("murim_village/" + size.getPath())))) || !structures.getHolderOrThrow(BuiltinStructures.VILLAGE_DESERT).is(StructureTags.VILLAGE)) {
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

    private static ResourceKey<Structure> structure(ResourceLocation size) {
        return ResourceKey.create(Registries.STRUCTURE, id(size.getPath() + "_temperate_village"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void smallVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, SMALL);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void mediumVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, id("medium"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void largeVillagesFindTheirPlace(GameTestHelper h) {
        findTheirPlace(h, LARGE);
    }

    private static void findTheirPlace(GameTestHelper h, ResourceLocation size) {
        ServerLevel level = h.getLevel();
        RegistryAccess registries = level.registryAccess();
        ChunkGenerator world = registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions().get(LevelStem.OVERWORLD).orElseThrow().generator();
        RandomState noise = RandomState.create(registries.asGetterLookup(), NoiseGeneratorSettings.OVERWORLD, SEED);
        BiomeSource biomes = world.getBiomeSource();
        Structure village = registries.registryOrThrow(Registries.STRUCTURE).getOrThrow(structure(size));
        List<ChunkPos> home = new ArrayList<>();
        for (int x = -300; x <= 300 && home.size() < 30; x += 20) {
            for (int z = -300; z <= 300 && home.size() < 30; z += 20) {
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
        CTDMod.LOGGER.info("VILLAGE {} {}/{} {} in {} ms", size, found, home.size(), one, times);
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
        for (ResourceLocation size : SIZES.keySet()) {
            for (int seed = 0; seed < 8; seed++) {
                Relief land = new Relief(cliff);
                BlockPos centre = new BlockPos(100, 0, -300);
                Relief shaped = land.soften(centre, 100, 63);
                VillagePlan plan = planner(h, size, shaped, seed).plan(centre, false).orElse(null);
                if (plan == null) {
                    h.fail(size + " finds no place on shaped land");
                    return;
                }
                Earthwork earth = new Earthwork(plan, h.getLevel().registryAccess().registryOrThrow(CTDRegistries.VILLAGE_STYLE).get(TEMPERATE).earth(), land, shaped, 63, new BoundingBox(centre).inflatedBy(134));
                for (Placed placed : earth.settle(plan).buildings()) {
                    BlockPos middle = placed.box().getCenter();
                    int ground = earth.cell(middle.getX(), middle.getZ()).filter(Earthwork.Cell::isVillage).orElseThrow().level();
                    if (ground < 63 || placed.footing() == VillagePlan.Footing.FLAT && Math.abs(ground - placed.ground()) > 6) {
                        h.fail(size + ": " + placed.id() + " at " + placed.ground() + " over " + ground);
                    }
                }
                for (int x = earth.bounds().minX(); x < earth.bounds().maxX(); x++) {
                    for (int z = earth.bounds().minZ(); z < earth.bounds().maxZ(); z++) {
                        var here = earth.cell(x, z);
                        var next = earth.cell(x + 1, z);
                        if (here.isPresent() && next.isPresent() && here.get().isVillage() && next.get().isVillage() && Math.abs(here.get().level() - next.get().level()) > 1) {
                            h.fail(size + ": a step at " + x + " " + z);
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
        VillagePlan whole = plan(h, SMALL, (x, z) -> at.getY(), 3).orElseThrow();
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

    /** The first building of this name, or that starts by it, taken there. */
    private static Placed move(VillagePlan plan, String name, BlockPos to) {
        Placed dojo = plan.buildings().getFirst();
        VillageBuilding building = new VillageBuilding(id("village/murim/" + name), name.equals("dojo") ? 1 : 0, 0, 1, 0);
        return new Placed(id(name), building, to.above(1 - building.sunk()), Direction.SOUTH, dojo.box(), to.getY(), to, true, VillagePlan.Footing.FLAT);
    }
}
