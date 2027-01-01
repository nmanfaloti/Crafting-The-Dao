package net.ctd.ctdmod.village.murim;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.core.definition.CTDVillages;
import net.ctd.ctdmod.village.murim.plan.Deck;
import net.ctd.ctdmod.village.murim.plan.Earthwork;
import net.ctd.ctdmod.village.murim.plan.Ground;
import net.ctd.ctdmod.village.murim.plan.Relief;
import net.ctd.ctdmod.village.murim.plan.Shore;
import net.ctd.ctdmod.village.murim.plan.Tiers;
import net.ctd.ctdmod.village.murim.plan.VillageBuilding;
import net.ctd.ctdmod.village.murim.plan.VillagePlan;
import net.ctd.ctdmod.village.murim.plan.VillagePlanner;
import net.ctd.ctdmod.village.murim.plan.VillageSize;
import net.ctd.ctdmod.village.murim.plan.VillageStyle;
import net.ctd.ctdmod.worldgen.landmark.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;

/** A village of the murim, watched over by a sect. What it is made of is told by its style, how big it is by its size. */
public class MurimVillageStructure extends Structure {
    public static final MapCodec<MurimVillageStructure> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            settingsCodec(in),
            ResourceKey.codec(CTDRegistries.VILLAGE_STYLE).fieldOf("style").forGetter(structure -> structure.style),
            ResourceKey.codec(CTDRegistries.VILLAGE_SIZE).fieldOf("size").forGetter(structure -> structure.size)).apply(in, MurimVillageStructure::new));

    /** Its streets can climb, but not more than this part of their length. */
    private static final int CLIMB = 3;
    /** The game does not build further than 128 blocks from the chunk a village starts in, and it shapes the land 12 blocks around. */
    private static final int FURTHEST = 116;
    /** The last blocks it builds. */
    private static final int LAST = 134;
    /** How far from its chunk a village may be. */
    private static final int AROUND = 48;
    /** Its ground is looked at each so many blocks, always at the same places: they are soon known. */
    private static final int STEP = 16;
    /** Each place in the water counts as much as this many blocks. */
    private static final int WET = 1;
    /** Places tried, the most even first. */
    private static final int TRIED = 5;
    /** The same, for a village on stilts: nothing can be done where the land goes through its floor. */
    private static final int RAISED = 12;
    /** How far the sea may be from its chunk: most of a harbour is behind its shore. */
    private static final int SHORE = 80;
    /** Those whose land is shaped when none is good as it is: there is hardly ever a second one. */
    private static final int SHAPED = 3;

    /** @param at the biome of the village is the one there @param earth how the land is shaped, if it has to be */
    public record Site(BlockPos at, VillagePlan plan, Optional<Earthwork> earth) {
    }

    private record Place(BlockPos at, int climb) {
    }

    private record Slope(BlockPos centre, Tiers tiers) {
    }

    private record Coast(BlockPos centre, Shore shore) {
    }

    private final ResourceKey<VillageStyle> style;
    private final ResourceKey<VillageSize> size;

    public MurimVillageStructure(StructureSettings settings, ResourceKey<VillageStyle> style, ResourceKey<VillageSize> size) {
        super(settings);
        this.style = style;
        this.size = size;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        Terrain terrain = new Terrain(context);
        if (!terrain.isHome()) {
            return Optional.empty();
        }
        Relief relief = relief(context, terrain);
        List<Place> places = places(context, terrain);
        int highest = size(context).street() / CLIMB;
        List<BlockPos> even = places.stream().filter(place -> place.climb() <= highest).limit(TRIED).map(Place::at).toList();
        return choose(context, relief, even, places.stream().map(Place::at).toList())
                .flatMap(site -> sect(context, site.at()).map(sect -> new GenerationStub(site.at(), pieces -> pieces(context, site, sect).forEach(pieces::addPiece))));
    }

    /** @param even places where the land may be good as it is @param all the most even first */
    public Optional<Site> choose(GenerationContext context, Relief relief, List<BlockPos> even, List<BlockPos> all) {
        VillageSize wanted = size(context);
        if (wanted.tiers().isPresent()) {
            return step(context, relief, all);
        }
        if (wanted.stilts().isPresent()) {
            return raise(context, relief, all, wanted.stilts().get());
        }
        if (wanted.quay().isPresent()) {
            return moor(context, relief, all);
        }
        return settle(context, relief, even).or(() -> shape(context, relief, all.stream().limit(SHAPED).toList()));
    }

    private static Relief relief(GenerationContext context, Terrain terrain) {
        if (context.chunkGenerator() instanceof NoiseBasedChunkGenerator drawn) {
            GroundProbe probe = new GroundProbe(context.randomState(), drawn.generatorSettings().value().noiseSettings());
            return new Relief((x, z) -> probe.height(x, z, terrain.rough(x, z)));
        }
        return new Relief((x, z) -> terrain.surface(x, z).getY());
    }

    /** Where the village may be, the most even first. */
    private List<Place> places(GenerationContext context, Terrain terrain) {
        VillageSize wanted = size(context);
        int half = wanted.street() / 2;
        // Those by the sea are not around their place: each one is looked at
        int around = wanted.quay().isPresent() ? SHORE : Math.min(AROUND, (FURTHEST - wanted.reach()) / STEP * STEP);
        BlockPos middle = context.chunkPos().getMiddleBlockPosition(0);
        List<Place> places = new ArrayList<>();
        for (int x = -around; x <= around; x += STEP) {
            for (int z = -around; z <= around; z += STEP) {
                BlockPos at = middle.offset(x, terrain.rough(middle.getX() + x, middle.getZ() + z), z);
                if (context.validBiome().test(biome(context, at))) {
                    places.add(new Place(at, climb(terrain, at, half, context.chunkGenerator().getSeaLevel())));
                }
            }
        }
        places.sort(Comparator.comparingInt(Place::climb));
        return places;
    }

    /** How uneven it is there, water being worse than any hill. */
    private static int climb(Terrain terrain, BlockPos at, int half, int driest) {
        int wet = 0;
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int x = -half; x <= half; x += STEP) {
            for (int z = -half; z <= half; z += STEP) {
                int y = terrain.rough(at.getX() + x, at.getZ() + z);
                low = Math.min(low, y);
                high = Math.max(high, y);
                wet += y < driest ? 1 : 0;
            }
        }
        return high - low + wet * WET;
    }

    /** Where all would go, around the first of these places that is good enough. A hill anywhere is better than a terrace. */
    private Optional<Site> settle(GenerationContext context, Relief relief, List<BlockPos> centres) {
        VillagePlanner planner = planner(context, relief);
        return Stream.of(true, false).flatMap(onHill -> centres.stream().map(centre -> planner.plan(centre, onHill))).flatMap(Optional::stream).findFirst().map(plan -> new Site(plan.square(), plan, Optional.empty()));
    }

    /** Where all would go around the first of these places, once its land is shaped for that. */
    private Optional<Site> shape(GenerationContext context, Relief relief, List<BlockPos> centres) {
        int driest = context.chunkGenerator().getSeaLevel();
        BlockPos middle = context.chunkPos().getMiddleBlockPosition(0);
        BoundingBox limit = new BoundingBox(middle).inflatedBy(LAST);
        return centres.stream().flatMap(centre -> {
            Relief shaped = relief.soften(centre, size(context).reach(), driest);
            return planner(context, shaped).plan(centre, false).map(plan -> {
                Earthwork earth = new Earthwork(plan, style(context).earth(), relief, shaped, driest, limit);
                return new Site(centre, earth.settle(plan), Optional.of(earth));
            }).stream();
        }).findFirst();
    }

    /** Where all would go down a slope, on tiers made for it: around the one of these places, and the way, where the least land has to be moved. */
    private Optional<Site> step(GenerationContext context, Relief relief, List<BlockPos> centres) {
        int driest = context.chunkGenerator().getSeaLevel();
        BoundingBox limit = new BoundingBox(context.chunkPos().getMiddleBlockPosition(0)).inflatedBy(LAST);
        List<VillageSize.Tier> wanted = size(context).tiers().orElseThrow().draw(context.random());
        return centres.stream().flatMap(centre -> Direction.Plane.HORIZONTAL.stream().map(along -> new Slope(centre, Tiers.fit(size(context), wanted, relief, centre, along, driest))))
                .sorted(Comparator.comparingDouble(slope -> slope.tiers().effort())).limit(SHAPED)
                .flatMap(slope -> planner(context, slope.tiers()).plan(slope.tiers()).map(plan -> {
                    Earthwork earth = new Earthwork(plan, style(context).earth(), relief, slope.tiers(), driest, limit);
                    return new Site(slope.centre(), earth.settle(plan), Optional.of(earth));
                }).stream()).findFirst();
    }

    /** Over the first of these places where the ground is not too far down: the land stays as it is. */
    private Optional<Site> raise(GenerationContext context, Relief relief, List<BlockPos> centres, VillageSize.Stilts stilts) {
        return centres.stream().limit(RAISED).flatMap(centre -> planner(context, new Deck(relief, centre, size(context).reach(), stilts, context.chunkGenerator().getSeaLevel())).plan(centre, false).stream())
                .map(plan -> new Site(plan.square(), plan, Optional.empty())).findFirst();
    }

    /** By the sea, around the one of these places, and the way, where the least land has to be moved. */
    private Optional<Site> moor(GenerationContext context, Relief relief, List<BlockPos> centres) {
        int driest = context.chunkGenerator().getSeaLevel();
        BoundingBox start = new BoundingBox(context.chunkPos().getMiddleBlockPosition(0));
        BoundingBox village = start.inflatedBy(FURTHEST);
        return centres.stream().flatMap(centre -> Direction.Plane.HORIZONTAL.stream().flatMap(along -> Shore.fit(size(context), relief, centre, along, driest).map(shore -> new Coast(centre, shore)).stream()))
                .filter(coast -> isIn(coast.shore().bounds(), village)).sorted(Comparator.comparingDouble(coast -> coast.shore().effort())).limit(SHAPED)
                .flatMap(coast -> {
                    Shore shore = coast.shore().soften(relief, driest);
                    return planner(context, shore).plan(shore).map(plan -> {
                        Earthwork earth = new Earthwork(plan, style(context).earth(), relief, shore, driest, start.inflatedBy(LAST));
                        return new Site(coast.centre(), earth.settle(plan), Optional.of(earth));
                    }).stream();
                }).findFirst();
    }

    private static boolean isIn(BoundingBox small, BoundingBox big) {
        return small.minX() >= big.minX() && small.maxX() <= big.maxX() && small.minZ() >= big.minZ() && small.maxZ() <= big.maxZ();
    }

    private VillagePlanner planner(GenerationContext context, Ground relief) {
        Registry<VillageBuilding> buildings = context.registryAccess().registryOrThrow(CTDRegistries.VILLAGE_BUILDING);
        return new VillagePlanner(style(context), size(context),
                id -> buildings.getOptional(id).orElseThrow(() -> new IllegalStateException("No village building " + id)),
                template -> context.structureTemplateManager().getOrCreate(template).getSize(),
                relief, context.chunkGenerator().getSeaLevel(), context.random());
    }

    /** Who watches over a village there. */
    public Optional<ResourceLocation> sect(GenerationContext context, BlockPos at) {
        return style(context).sect(biome(context, at), context.random());
    }

    /** The first one this building is of, in the style of the village. What follows a slash only tells how big it is. */
    private String kind(GenerationContext context, ResourceLocation building) {
        return style(context).buildings().entrySet().stream().filter(kind -> kind.getValue().contains(building)).map(Map.Entry::getKey).sorted().findFirst().map(kind -> kind.split("/")[0]).orElse("");
    }

    /** The ground first, then what stands on it. */
    public List<StructurePiece> pieces(GenerationContext context, Site site, ResourceLocation sect) {
        List<StructurePiece> pieces = new ArrayList<>();
        site.earth().ifPresent(earth -> pieces.addAll(EarthPiece.of(style.location(), style(context), earth)));
        pieces.addAll(StreetPiece.of(style.location(), style(context), site.plan()));
        site.plan().buildings().forEach(placed -> pieces.add(new BuildingPiece(context.structureTemplateManager(), style.location(), style(context), placed, kind(context, placed.id()), sect, context.random().nextInt(), context.chunkPos().toLong())));
        return pieces;
    }

    @Override
    public void afterPlace(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, PiecesContainer pieces) {
        BoundingBox village = pieces.calculateBoundingBox();
        if (village.intersects(box)) {
            VillageStyle.Materials materials = level.registryAccess().registryOrThrow(CTDRegistries.VILLAGE_STYLE).getOrThrow(style).materials();
            Groundwork.quench(level, new BoundingBox(Math.max(box.minX(), village.minX()), village.minY(), Math.max(box.minZ(), village.minZ()), Math.min(box.maxX(), village.maxX()), village.maxY(), Math.min(box.maxZ(), village.maxZ())),
                    materials.verge(), materials.soil());
            Groundwork.forget(level, chunk);
        }
    }

    /** Whether a village has, or will have, a street or a building within this distance. */
    public static boolean isBuilt(WorldGenLevel level, BlockPos at, int distance) {
        return isNear(level, at, distance, piece -> !(piece instanceof EarthPiece));
    }

    /** The same, or land shaped for it. */
    public static boolean isTaken(WorldGenLevel level, BlockPos at, int distance) {
        return isNear(level, at, distance, piece -> true);
    }

    private static boolean isNear(WorldGenLevel level, BlockPos at, int distance, Predicate<StructurePiece> which) {
        if (!(level instanceof WorldGenRegion region)) {
            return false;
        }
        for (StructureStart start : region.getLevel().structureManager().forWorldGenRegion(region).startsForStructure(new ChunkPos(at), structure -> structure instanceof MurimVillageStructure)) {
            for (StructurePiece piece : start.getPieces()) {
                BoundingBox box = piece.getBoundingBox();
                if (at.getX() >= box.minX() - distance && at.getX() <= box.maxX() + distance && at.getZ() >= box.minZ() - distance && at.getZ() <= box.maxZ() + distance && !(piece instanceof BuildingPiece building && building.isWild()) && which.test(piece)) {
                    return true;
                }
            }
        }
        return false;
    }

    private VillageSize size(GenerationContext context) {
        return context.registryAccess().registryOrThrow(CTDRegistries.VILLAGE_SIZE).getOrThrow(size);
    }

    private VillageStyle style(GenerationContext context) {
        return context.registryAccess().registryOrThrow(CTDRegistries.VILLAGE_STYLE).getOrThrow(style);
    }

    private static Holder<Biome> biome(GenerationContext context, BlockPos at) {
        return context.biomeSource().getNoiseBiome(QuartPos.fromBlock(at.getX()), QuartPos.fromBlock(at.getY()), QuartPos.fromBlock(at.getZ()), context.randomState().sampler());
    }

    @Override
    public StructureType<?> type() {
        return CTDVillages.STRUCTURE.get();
    }
}
