package net.ctd.ctdmod.worldgen.land;

import com.mojang.datafixers.util.Pair;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;

/**
 * The lands of cultivation, in the ordinary world. The game gives each climate a biome; each land takes the place of some of its
 * biomes in one cell of the climate, so it is as large as any of them, and the others stay elsewhere.
 */
public final class Lands {
    public static final ResourceKey<Biome> PLUM_MOUNTAINS = key("plum_mountains");
    public static final ResourceKey<Biome> BAMBOO_SEA = key("bamboo_sea");
    public static final ResourceKey<Biome> CELESTIAL_PEAKS = key("celestial_peaks");
    public static final ResourceKey<Biome> EMBER_VALLEY = key("ember_valley");
    public static final ResourceKey<Biome> DEMONIC_WASTES = key("demonic_wastes");
    public static final List<ResourceKey<Biome>> ALL = List.of(PLUM_MOUNTAINS, BAMBOO_SEA, CELESTIAL_PEAKS, EMBER_VALLEY, DEMONIC_WASTES);

    /** The cells of the game, from cold to hot and from dry to wet: where each starts. */
    private static final float[] TEMPERATURES = {-1, -0.45f, -0.15f, 0.2f, 0.55f};
    private static final float[] HUMIDITIES = {-1, -0.35f, -0.1f, 0.1f, 0.3f};

    private static final List<Share> SHARES = List.of(
            new Share(PLUM_MOUNTAINS, Set.of(2), Set.of(1, 2), Part.MOUNTAINS),
            new Share(BAMBOO_SEA, Set.of(3), Set.of(2), Part.WARMER, Biomes.FOREST),
            new Share(CELESTIAL_PEAKS, Set.of(1), Set.of(1, 2), Part.MOUNTAINS),
            new Share(EMBER_VALLEY, Set.of(3), Set.of(0), Part.WHOLE, Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU),
            new Share(DEMONIC_WASTES, Set.of(2), Set.of(4), Part.STRANGE, Biomes.DARK_FOREST));

    /** Of the game: the ground is worn flat above it. */
    private static final float MOUNTAIN_EROSION = 0.05f;
    private static final float COAST = -0.19f;
    private static final ThreadLocal<Boolean> AWAY = ThreadLocal.withInitial(() -> false);

    private Lands() {
    }

    /** Does something as if there were no lands. */
    public static <T> T without(Supplier<T> what) {
        AWAY.set(true);
        try {
            return what.get();
        } finally {
            AWAY.remove();
        }
    }

    private enum Part {
        WHOLE,
        /** Only where the ground is of the other kind, that the game calls weird. */
        STRANGE,
        /** Only the warmer half: the biome of the game keeps the other. */
        WARMER,
        /** Whatever the biome, wherever the ground is mountainous, from the valley to the crest. Their shape is made by tools/mountains.py, in the same cells. */
        MOUNTAINS
    }

    /**
     * @param humidities which cells, none for all
     * @param part       how much of them
     */
    private record Share(ResourceKey<Biome> land, Set<Integer> temperatures, Set<Integer> humidities, Part part, List<ResourceKey<Biome>> from) {
        @SafeVarargs
        Share(ResourceKey<Biome> land, Set<Integer> temperatures, Set<Integer> humidities, Part part, ResourceKey<Biome>... from) {
            this(land, temperatures, humidities, part, List.of(from));
        }

        boolean takes(Climate.ParameterPoint climate, ResourceKey<Biome> biome) {
            return (part == Part.MOUNTAINS ? isMountain(climate, biome) : from.contains(biome)) && temperatures.contains(cell(TEMPERATURES, climate.temperature()))
                    && (humidities.isEmpty() || humidities.contains(cell(HUMIDITIES, climate.humidity())))
                    && (part != Part.STRANGE || climate.weirdness().max() > 0);
        }

        private static boolean isMountain(Climate.ParameterPoint climate, ResourceKey<Biome> biome) {
            return biome != Biomes.RIVER && biome != Biomes.FROZEN_RIVER && climate.depth().min() == climate.depth().max()
                    && climate.erosion().max() <= Climate.quantizeCoord(MOUNTAIN_EROSION) && climate.continentalness().min() >= Climate.quantizeCoord(COAST);
        }

        private static int cell(float[] starts, Climate.Parameter parameter) {
            return (int) Arrays.stream(quantized(starts)).filter(start -> start <= parameter.min()).count() - 1;
        }

        private static long[] quantized(float[] starts) {
            long[] out = new long[starts.length];
            for (int i = 0; i < starts.length; i++) {
                out[i] = Climate.quantizeCoord(starts[i]);
            }
            return out;
        }
    }

    private static ResourceKey<Biome> key(String path) {
        return ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, path));
    }

    private static void settle(Share share, Pair<Climate.ParameterPoint, ResourceKey<Biome>> entry, Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> table) {
        Climate.ParameterPoint climate = entry.getFirst();
        if (share.part != Part.WARMER) {
            table.accept(Pair.of(climate, share.land));
            return;
        }
        Climate.Parameter temperature = climate.temperature();
        long middle = (temperature.min() + temperature.max()) / 2;
        table.accept(Pair.of(warmed(climate, new Climate.Parameter(temperature.min(), middle)), entry.getSecond()));
        table.accept(Pair.of(warmed(climate, new Climate.Parameter(middle, temperature.max())), share.land));
    }

    private static Climate.ParameterPoint warmed(Climate.ParameterPoint climate, Climate.Parameter temperature) {
        return new Climate.ParameterPoint(temperature, climate.humidity(), climate.continentalness(), climate.erosion(), climate.depth(), climate.weirdness(), climate.offset());
    }

    /** What the game puts in its table of climates, once each land took its share. */
    public static Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> settled(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> table) {
        if (AWAY.get()) {
            return table;
        }
        return entry -> SHARES.stream().filter(share -> share.takes(entry.getFirst(), entry.getSecond())).findFirst()
                .ifPresentOrElse(share -> settle(share, entry, table), () -> table.accept(entry));
    }
}
