package net.ctd.ctdmod.alchemy;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.alchemy.flame.FlameAttack;
import net.ctd.ctdmod.alchemy.flame.FlameForm;
import net.ctd.ctdmod.alchemy.flame.FlameHearthEntity;
import net.ctd.ctdmod.alchemy.flame.FlameInfluence;
import net.ctd.ctdmod.alchemy.flame.FlameMastery;
import net.ctd.ctdmod.alchemy.flame.FlamePassive;
import net.ctd.ctdmod.alchemy.flame.FlameTemper;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
 *   "refund_chance": 0.0,                          // chance to keep the ingredients of a failure (Mer: 0.3)
 *   "zone_speed_multiplier": 1.0,                  // < 1: the green zone moves slower
 *   "experience_multiplier": 1.0,                  // > 1: more alchemist experience
 *   "color": "#FF9A2E",
 *   "carried": { "min_realm": 3, "meditation_cost": 0.5 }   // only for flames players carry, see Carried
 * }
 * }</pre>
 * The flame is the block right under the cauldron; lit-able blocks (campfires) only count when lit.
 * A {@link FlameHearthEntity} there gives the flame of the player who sent it; carried flames need no blocks.
 * When several flames match, the one with the highest rank wins.
 */
public record AlchemyFlame(HolderSet<Block> blocks, int maxRank, FlameInfluence influence, int color,
        Optional<Carried> carried) {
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
     * @param grade          its rank among flames; none for the Qi Flame
     * @param minRealm       cultivation realm needed to use it at all
     * @param fullRealm      realm from which it gives all its power (see {@link FlameMastery})
     * @param meditationCost Qi it burns while refining: ticks of meditation for each tick and rank of the recipe
     * @param form           the shape that shows in it
     * @param accent         colour of that shape
     * @param passives       what it does for its owner all the time
     * @param temper         what it adds to a weapon it burns on
     */
    public record Carried(Optional<ItemGrade> grade, int minRealm, int fullRealm, float meditationCost, FlameForm form, int accent,
            List<FlamePassive> passives, Optional<FlameAttack> attack, FlameTemper temper) {
        private static final Codec<Carried> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ItemGrade.CODEC.optionalFieldOf("grade").forGetter(Carried::grade),
                ExtraCodecs.POSITIVE_INT.fieldOf("min_realm").forGetter(Carried::minRealm),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("full_realm", 1).forGetter(Carried::fullRealm),
                Codec.floatRange(0, Float.MAX_VALUE).fieldOf("meditation_cost").forGetter(Carried::meditationCost),
                FlameForm.CODEC.optionalFieldOf("form", FlameForm.PLAIN).forGetter(Carried::form),
                COLOR.optionalFieldOf("accent", FIRE).forGetter(Carried::accent),
                FlamePassive.CODEC.listOf().optionalFieldOf("passives", List.of()).forGetter(Carried::passives),
                FlameAttack.CODEC.optionalFieldOf("attack").forGetter(Carried::attack),
                FlameTemper.CODEC.optionalFieldOf("temper", FlameTemper.PLAIN).forGetter(Carried::temper)
        ).apply(instance, Carried::new));
    }

    public static final Codec<AlchemyFlame> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryCodecs.homogeneousList(Registries.BLOCK).optionalFieldOf("blocks", HolderSet.empty()).forGetter(AlchemyFlame::blocks),
            Codec.intRange(1, 4).fieldOf("max_rank").forGetter(AlchemyFlame::maxRank),
            FlameInfluence.CODEC.forGetter(AlchemyFlame::influence),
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
            return hearth.isAwake() ? hearth.flame() : Optional.empty();
        }
        return level.registryAccess().registryOrThrow(CTDRegistries.ALCHEMY_FLAME).holders()
                .filter(flame -> flame.value().blocks().contains(below.getBlockHolder()))
                .max((a, b) -> Integer.compare(a.value().maxRank(), b.value().maxRank()));
    }

    /** What the flame under the cauldron changes right now, given the power its owner draws from it. */
    public static FlameInfluence influenceUnder(Level level, BlockPos cauldronPos) {
        float power = level.getBlockEntity(cauldronPos.below()) instanceof FlameHearthEntity hearth ? hearth.power() : 1;
        return under(level, cauldronPos).map(flame -> flame.value().influence().at(power)).orElse(FlameInfluence.NEUTRAL);
    }

    /** Translated name, {@code alchemy_flame.<namespace>.<path>} in the lang files. */
    public static Component displayName(Holder<AlchemyFlame> flame) {
        ResourceLocation id = flame.unwrapKey().map(key -> key.location())
                .orElse(ResourceLocation.withDefaultNamespace("unknown"));
        MutableComponent name = Component.translatable("alchemy_flame." + id.getNamespace() + "." + id.getPath());
        return flame.value().carried().flatMap(Carried::grade).map(grade -> name.withStyle(grade.color())).orElse(name);
    }
}
