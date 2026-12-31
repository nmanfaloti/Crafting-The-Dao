package net.ctd.ctdmod.village.murim.plan;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * What the villages of a kind of land are like.
 *
 * @param sects     who watches over them: the first line whose biomes match, or that has none
 * @param buildings what can be built, by kind
 * @param earth     how the land is shaped where there is no place
 * @param shade     what hangs over its main street against the sun, if anything does: lines of lanterns do otherwise
 * @param palisade  what its fences are made of, for the sizes that have one
 * @param waterside what is along a canal, for the sizes that have one
 * @param cut       of the clothes of its people: see tools/outfits/village
 * @param swaps     blocks that take the place of one another from one house to the next
 */
public record VillageStyle(List<Sects> sects, Map<String, List<ResourceLocation>> buildings, Materials materials, Earth earth, Optional<Shade> shade, Optional<Palisade> palisade, Optional<Waterside> waterside, List<List<Block>> swaps, String cut) {
    public record Sects(Optional<HolderSet<Biome>> biomes, List<ResourceLocation> among) {
        private static final Codec<Sects> CODEC = RecordCodecBuilder.create(in -> in.group(
                RegistryCodecs.homogeneousList(Registries.BIOME).optionalFieldOf("biomes").forGetter(Sects::biomes),
                ResourceLocation.CODEC.listOf(1, Integer.MAX_VALUE).fieldOf("among").forGetter(Sects::among)).apply(in, Sects::new));
    }

    /**
     * What the streets are made of.
     *
     * @param step set where the way climbs, turned that way
     * @param line hangs between two posts, over the street
     * @param parapet around a terrace, and on the side of the wall that looks to the town
     * @param wall of the town @param merlon on its other side @param cap on most of these
     */
    public record Materials(BlockStateProvider paving, BlockStateProvider path, BlockState verge, BlockState soil, BlockState foundation, BlockState step, BlockState lamp, BlockState post, BlockState line, BlockState parapet, BlockStateProvider wall, BlockState merlon, BlockState cap) {
        private static final Codec<Materials> CODEC = RecordCodecBuilder.create(in -> in.group(
                BlockStateProvider.CODEC.fieldOf("paving").forGetter(Materials::paving),
                BlockStateProvider.CODEC.fieldOf("path").forGetter(Materials::path),
                BlockState.CODEC.fieldOf("verge").forGetter(Materials::verge),
                BlockState.CODEC.fieldOf("soil").forGetter(Materials::soil),
                BlockState.CODEC.fieldOf("foundation").forGetter(Materials::foundation),
                BlockState.CODEC.fieldOf("step").forGetter(Materials::step),
                BlockState.CODEC.fieldOf("lamp").forGetter(Materials::lamp),
                BlockState.CODEC.fieldOf("post").forGetter(Materials::post),
                BlockState.CODEC.fieldOf("line").forGetter(Materials::line),
                BlockState.CODEC.fieldOf("parapet").forGetter(Materials::parapet),
                BlockStateProvider.CODEC.fieldOf("wall").forGetter(Materials::wall),
                BlockState.CODEC.fieldOf("merlon").forGetter(Materials::merlon),
                BlockState.CODEC.fieldOf("cap").forGetter(Materials::cap)).apply(in, Materials::new));
    }

    /**
     * Where the land is shaped.
     *
     * @param margin of level ground around what is built
     * @param step   where the land is no further than this from the village, a slope joins them; else walls do, this high
     * @param ledge  how wide the ground is over each of these walls
     * @param wall   what they are made of, when it is not the same as the wall of a town
     */
    public record Earth(int margin, int step, int ledge, Optional<BlockStateProvider> wall) {
        private static final Codec<Earth> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.intRange(2, 16).fieldOf("margin").forGetter(Earth::margin),
                Codec.intRange(2, 16).fieldOf("step").forGetter(Earth::step),
                Codec.intRange(2, 16).fieldOf("ledge").forGetter(Earth::ledge),
                BlockStateProvider.CODEC.optionalFieldOf("wall").forGetter(Earth::wall)).apply(in, Earth::new));
    }

    /**
     * Cloths stretched between two beams.
     *
     * @param cloths one after the other along the street
     * @param light  hangs under the beams
     */
    public record Shade(List<BlockState> cloths, BlockState post, BlockState beam, BlockState light) {
        private static final Codec<Shade> CODEC = RecordCodecBuilder.create(in -> in.group(
                BlockState.CODEC.listOf(1, Integer.MAX_VALUE).fieldOf("cloths").forGetter(Shade::cloths),
                BlockState.CODEC.fieldOf("post").forGetter(Shade::post),
                BlockState.CODEC.fieldOf("beam").forGetter(Shade::beam),
                BlockState.CODEC.fieldOf("light").forGetter(Shade::light)).apply(in, Shade::new));
    }

    /** @param tip on each stake */
    public record Palisade(BlockState stake, BlockState tip) {
        private static final Codec<Palisade> CODEC = RecordCodecBuilder.create(in -> in.group(
                BlockState.CODEC.fieldOf("stake").forGetter(Palisade::stake),
                BlockState.CODEC.fieldOf("tip").forGetter(Palisade::tip)).apply(in, Palisade::new));
    }

    /** @param plant on the water @param seat turned to it */
    public record Waterside(BlockState plant, BlockState seat) {
        private static final Codec<Waterside> CODEC = RecordCodecBuilder.create(in -> in.group(
                BlockState.CODEC.fieldOf("plant").forGetter(Waterside::plant),
                BlockState.CODEC.fieldOf("seat").forGetter(Waterside::seat)).apply(in, Waterside::new));
    }

    public static final Codec<VillageStyle> CODEC = RecordCodecBuilder.create(in -> in.group(
            Sects.CODEC.listOf(1, Integer.MAX_VALUE).fieldOf("sects").forGetter(VillageStyle::sects),
            Codec.unboundedMap(Codec.STRING, ResourceLocation.CODEC.listOf(1, Integer.MAX_VALUE)).fieldOf("buildings").forGetter(VillageStyle::buildings),
            Materials.CODEC.fieldOf("materials").forGetter(VillageStyle::materials),
            Earth.CODEC.fieldOf("earth").forGetter(VillageStyle::earth),
            Shade.CODEC.optionalFieldOf("shade").forGetter(VillageStyle::shade),
            Palisade.CODEC.optionalFieldOf("palisade").forGetter(VillageStyle::palisade),
            Waterside.CODEC.optionalFieldOf("waterside").forGetter(VillageStyle::waterside),
            BuiltInRegistries.BLOCK.byNameCodec().listOf().listOf().optionalFieldOf("swaps", List.of()).forGetter(VillageStyle::swaps),
            Codec.STRING.optionalFieldOf("cut", "plain").forGetter(VillageStyle::cut)).apply(in, VillageStyle::new));

    /** The sect of a village of this biome. */
    public Optional<ResourceLocation> sect(Holder<Biome> biome, RandomSource random) {
        return sects.stream().filter(line -> line.biomes().map(biomes -> biomes.contains(biome)).orElse(true)).findFirst()
                .map(line -> line.among().get(random.nextInt(line.among().size())));
    }
}
