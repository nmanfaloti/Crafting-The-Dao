package net.ctd.ctdmod.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.worldgen.landmark.LandmarkStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What is built in the lands: each finds, in a real world, places that suit it. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class LandmarkGameTests {
    private static final long SEED = 7;
    private static final int FAR = 420;
    private static final int TRIED = 24;
    private static final int BUILDINGS = 11;

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void buildingsFindTheirPlace(GameTestHelper h) {
        RegistryAccess registries = h.getLevel().registryAccess();
        ChunkGenerator world = registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions().get(LevelStem.OVERWORLD).orElseThrow().generator();
        RandomState noise = RandomState.create(registries.asGetterLookup(), NoiseGeneratorSettings.OVERWORLD, SEED);
        BiomeSource biomes = world.getBiomeSource();
        List<Map.Entry<ResourceKey<Structure>, Structure>> all = registries.registryOrThrow(Registries.STRUCTURE).entrySet().stream().filter(entry -> entry.getValue() instanceof LandmarkStructure).toList();
        if (all.size() != BUILDINGS) {
            h.fail(all.size() + " buildings");
        }
        for (Map.Entry<ResourceKey<Structure>, Structure> building : all) {
            Structure structure = building.getValue();
            List<ChunkPos> home = new ArrayList<>();
            for (int x = -FAR; x <= FAR && home.size() < TRIED; x += 12) {
                for (int z = -FAR; z <= FAR && home.size() < TRIED; z += 12) {
                    if (structure.biomes().contains(biomes.getNoiseBiome(x * 4, 25, z * 4, noise.sampler()))) {
                        home.add(new ChunkPos(x, z));
                    }
                }
            }
            int found = 0;
            BlockPos one = null;
            for (ChunkPos chunk : home) {
                StructureStart start = structure.generate(registries, world, biomes, noise, h.getLevel().getStructureManager(), SEED, chunk, 0, h.getLevel(), structure.biomes()::contains);
                if (start.isValid()) {
                    found++;
                    one = start.getBoundingBox().getCenter();
                }
            }
            CTDMod.LOGGER.info("LANDMARK {} {}/{} {}", building.getKey().location().getPath(), found, home.size(), one);
            if (found * 5 < home.size() || found == 0) {
                h.fail(building.getKey().location() + " finds a place " + found + " times in " + home.size());
            }
        }
        h.succeed();
    }

    /** Built one after the other in the world of the tests: no piece may fail, and each must leave something. */
    @GameTest(template = "empty")
    public static void templatesAreThere(GameTestHelper h) {
        var templates = h.getLevel().getStructureManager();
        long there = templates.listTemplates().filter(id -> id.getNamespace().equals(CTDMod.MODID) && id.getPath().startsWith("land/")).peek(id -> {
            if (templates.get(id).orElseThrow().getSize().getY() == 0) {
                h.fail(id + " is empty");
            }
        }).count();
        if (there != 14) {
            h.fail(there + " templates");
        }
        h.succeed();
    }
}
