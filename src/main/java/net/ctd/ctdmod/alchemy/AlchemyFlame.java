package net.ctd.ctdmod.alchemy;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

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
 *   "double_chance": 0.0                           // chance to get twice the result (Vide: 0.25)
 * }
 * }</pre>
 * The flame is the block right under the cauldron; lit-able blocks (campfires) only count when lit.
 * When several flames match, the one with the highest rank wins.
 */
public record AlchemyFlame(HolderSet<Block> blocks, int maxRank, float progressMultiplier,
        float temperatureMultiplier, float doubleChance) {

    public static final Codec<AlchemyFlame> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryCodecs.homogeneousList(Registries.BLOCK).fieldOf("blocks").forGetter(AlchemyFlame::blocks),
            Codec.intRange(1, 4).fieldOf("max_rank").forGetter(AlchemyFlame::maxRank),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("progress_multiplier", 1f).forGetter(AlchemyFlame::progressMultiplier),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("temperature_multiplier", 1f).forGetter(AlchemyFlame::temperatureMultiplier),
            Codec.floatRange(0f, 1f).optionalFieldOf("double_chance", 0f).forGetter(AlchemyFlame::doubleChance)
    ).apply(instance, AlchemyFlame::new));

    /** Detects the flame right under the cauldron at {@code cauldronPos}. */
    public static Optional<Holder.Reference<AlchemyFlame>> under(Level level, BlockPos cauldronPos) {
        BlockState below = level.getBlockState(cauldronPos.below());
        if (below.hasProperty(BlockStateProperties.LIT) && !below.getValue(BlockStateProperties.LIT)) {
            return Optional.empty();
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
