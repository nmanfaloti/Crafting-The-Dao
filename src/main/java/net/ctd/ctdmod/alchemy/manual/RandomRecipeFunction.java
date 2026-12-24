package net.ctd.ctdmod.alchemy.manual;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Loot function that turns the item into the scroll of a random pill recipe:
 * {@code {"function": "ctdmod:random_recipe", "min_rank": 1, "max_rank": 2}}.
 */
public class RandomRecipeFunction extends LootItemConditionalFunction {
    public static final MapCodec<RandomRecipeFunction> CODEC = RecordCodecBuilder.mapCodec(instance -> commonFields(instance)
            .and(instance.group(
                    Codec.intRange(1, 4).fieldOf("min_rank").forGetter(function -> function.minRank),
                    Codec.intRange(1, 4).fieldOf("max_rank").forGetter(function -> function.maxRank)))
            .apply(instance, RandomRecipeFunction::new));

    private static final DeferredRegister<LootItemFunctionType<?>> DR =
            DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, CTDMod.MODID);
    private static final DeferredHolder<LootItemFunctionType<?>, LootItemFunctionType<RandomRecipeFunction>> TYPE =
            DR.register("random_recipe", () -> new LootItemFunctionType<>(CODEC));

    private final int minRank;
    private final int maxRank;

    private RandomRecipeFunction(List<LootItemCondition> conditions, int minRank, int maxRank) {
        super(conditions);
        this.minRank = minRank;
        this.maxRank = maxRank;
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
    }

    @Override
    public LootItemFunctionType<RandomRecipeFunction> getType() {
        return TYPE.get();
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        return RecipeManual.randomScroll(context.getLevel().getRecipeManager(), minRank, maxRank, context.getRandom())
                .orElse(ItemStack.EMPTY);
    }
}
