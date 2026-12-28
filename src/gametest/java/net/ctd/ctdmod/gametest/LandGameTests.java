package net.ctd.ctdmod.gametest;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.data.GainQi;
import net.ctd.ctdmod.worldgen.land.Lands;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The lands of cultivation: where they are, and what they change. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class LandGameTests {
    private static final String[] SECTS = {"mont_hua", "wudang", "taoistes", "peng", "tang", "namgung", "shaolin", "yang", "dongying", "demon_celeste"};
    /** On each side of the square looked at, and how far apart, in quarters of a chunk. */
    private static final int SAMPLES = 160;
    private static final int STEP = 50;

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    /** In a few real worlds, without making them: each land is there, and none is everywhere. */
    @GameTest(template = "empty")
    public static void landsTakeTheirShareOfTheWorld(GameTestHelper h) {
        RegistryAccess registries = h.getLevel().registryAccess();
        Climate.ParameterList<Holder<Biome>> table = registries.registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
                .getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD).parameters();
        Map<ResourceKey<Biome>, Integer> found = new HashMap<>();
        int all = 0;
        for (long seed = 1; seed <= 3; seed++) {
            Climate.Sampler climate = RandomState.create(registries.asGetterLookup(), NoiseGeneratorSettings.OVERWORLD, seed).sampler();
            for (int x = -SAMPLES / 2; x < SAMPLES / 2; x++) {
                for (int z = -SAMPLES / 2; z < SAMPLES / 2; z++) {
                    found.merge(table.findValue(climate.sample(x * STEP, 25, z * STEP)).unwrapKey().orElseThrow(), 1, Integer::sum);
                    all++;
                }
            }
        }
        StringBuilder told = new StringBuilder("LANDS");
        for (ResourceKey<Biome> land : Lands.ALL) {
            float share = 100f * found.getOrDefault(land, 0) / all;
            told.append(String.format(" %s %.2f%%", land.location().getPath(), share));
        }
        CTDMod.LOGGER.info(told.toString());
        for (ResourceKey<Biome> land : Lands.ALL) {
            float share = 100f * found.getOrDefault(land, 0) / all;
            check(h, share > 0.3f && share < 8, told.toString());
        }
        h.succeed();
    }

    /** The lands take room from the biomes of the game, never all of it. */
    @GameTest(template = "empty")
    public static void noBiomeOfTheGameIsLost(GameTestHelper h) {
        var left = h.getLevel().registryAccess().registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
                .getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD).parameters().values().stream().map(entry -> entry.getSecond().unwrapKey().orElseThrow()).collect(Collectors.toSet());
        Lands.without(MultiNoiseBiomeSourceParameterList::knownPresets).get(MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD).values()
                .forEach(entry -> check(h, left.contains(entry.getSecond()), entry.getSecond().location() + " is still somewhere"));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void landsHaveTheirQiAndTheirSects(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        check(h, GainQi.duLieu(biomes.getHolderOrThrow(Lands.PLUM_MOUNTAINS)) == CultivationSettings.PURE_BIOME_MULTIPLIER, "pure");
        check(h, GainQi.duLieu(biomes.getHolderOrThrow(Lands.CELESTIAL_PEAKS)) == CultivationSettings.DENSE_BIOME_MULTIPLIER, "dense");
        check(h, GainQi.duLieu(biomes.getHolderOrThrow(Lands.DEMONIC_WASTES)) == CultivationSettings.CORRUPTED_BIOME_MULTIPLIER, "corrupted");
        check(h, GainQi.duLieu(biomes.getHolderOrThrow(Lands.EMBER_VALLEY)) == 1, "ordinary");
        Lands.ALL.forEach(land -> check(h, biomes.getHolderOrThrow(land).is(BiomeTags.IS_OVERWORLD), land + " is of the overworld"));
        for (String sect : SECTS) {
            TagKey<Biome> home = TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sect_home/" + sect));
            check(h, biomes.getTag(home).filter(lands -> lands.size() > 0).isPresent(), sect + " has a home");
        }
        h.succeed();
    }
}
