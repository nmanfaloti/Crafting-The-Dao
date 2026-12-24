package net.ctd.ctdmod.alchemy;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.alchemy.flame.FlameHearthEntity;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * A flame that can heat an alchemy cauldron, loaded from datapack JSON in
 * {@code data/<namespace>/ctdmod/alchemy_flame/<name>.json}:
 *
 * <pre>{@code
 * {
 *   "blocks": "#ctdmod:alchemy_flames/ordinary",   // a block, a list or a block tag
 *   "max_rank": 2,                                 // highest pill rank it can refine (1-4)
 *   "progress_multiplier": 1.0,                    // > 1: refines faster (Cœur de Magma: 2)
 *   "temperature_multiplier": 1.0,                 // < 1: temperature changes slower (Givre Pâle)
 *   "double_chance": 0.0,                          // chance to get twice the result (Vide: 0.25)
 *   "color": "#FF9A2E",
 *   "carried": { "min_realm": 3, "meditation_cost": 0.5 }   // only for flames players carry, see Carried
 * }
 * }</pre>
 * The flame is the block right under the cauldron; lit-able blocks (campfires) only count when lit.
 * A {@link FlameHearthEntity} there gives the flame of the player who sent it; carried flames need no blocks.
 * When several flames match, the one with the highest rank wins.
 */
public record AlchemyFlame(HolderSet<Block> blocks, int maxRank, float progressMultiplier,
        float temperatureMultiplier, float doubleChance, int color, Optional<Carried> carried) {
    private static final int FIRE = 0xFF9A2E;
    private static final Codec<Integer> COLOR = Codec.STRING.comapFlatMap(text -> {
        try {
            return DataResult.success(Integer.parseInt(text.substring(1), 16));
        } catch (NumberFormatException | IndexOutOfBoundsException e) {
            return DataResult.error(() -> "Not a colour: " + text);
        }
    }, color -> String.format("#%06X", color));

    /**
     * For a flame that players carry inside.
     *
     * @param minRealm       cultivation realm needed to send it
     * @param meditationCost Qi it burns while refining: ticks of meditation for each tick and rank of the recipe
     */
    public record Carried(int minRealm, float meditationCost) {
        private static final Codec<Carried> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("min_realm").forGetter(Carried::minRealm),
                Codec.floatRange(0, Float.MAX_VALUE).fieldOf("meditation_cost").forGetter(Carried::meditationCost)
        ).apply(instance, Carried::new));
    }

    public static final Codec<AlchemyFlame> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryCodecs.homogeneousList(Registries.BLOCK).optionalFieldOf("blocks", HolderSet.empty()).forGetter(AlchemyFlame::blocks),
            Codec.intRange(1, 4).fieldOf("max_rank").forGetter(AlchemyFlame::maxRank),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("progress_multiplier", 1f).forGetter(AlchemyFlame::progressMultiplier),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("temperature_multiplier", 1f).forGetter(AlchemyFlame::temperatureMultiplier),
            Codec.floatRange(0f, 1f).optionalFieldOf("double_chance", 0f).forGetter(AlchemyFlame::doubleChance),
            COLOR.optionalFieldOf("color", FIRE).forGetter(AlchemyFlame::color),
            Carried.CODEC.optionalFieldOf("carried").forGetter(AlchemyFlame::carried)
    ).apply(instance, AlchemyFlame::new));

    /** Detects the flame right under the cauldron at {@code cauldronPos}. */
    public static Optional<Holder.Reference<AlchemyFlame>> under(Level level, BlockPos cauldronPos) {
        BlockState below = level.getBlockState(cauldronPos.below());
        if (below.hasProperty(BlockStateProperties.LIT) && !below.getValue(BlockStateProperties.LIT)) {
            return Optional.empty();
        }
        if (level.getBlockEntity(cauldronPos.below()) instanceof FlameHearthEntity hearth) {
            return hearth.flame();
        }
        return level.registryAccess().registryOrThrow(CTDRegistries.ALCHEMY_FLAME).holders()
                .filter(flame -> flame.value().blocks().contains(below.getBlockHolder()))
                .max((a, b) -> Integer.compare(a.value().maxRank(), b.value().maxRank()));
    }

    /** Translated name, {@code alchemy_flame.<namespace>.<path>} in the lang files. */
    public static Component displayName(Holder<AlchemyFlame> flame) {
        ResourceLocation id = flame.unwrapKey().map(key -> key.location())
                .orElse(ResourceLocation.withDefaultNamespace("unknown"));
        return Component.translatable("alchemy_flame." + id.getNamespace() + "." + id.getPath());
    }
}
