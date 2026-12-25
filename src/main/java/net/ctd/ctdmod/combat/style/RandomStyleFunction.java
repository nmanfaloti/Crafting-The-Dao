package net.ctd.ctdmod.combat.style;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Loot function that turns the item into the manual of a random style: {@code {"function": "ctdmod:random_style"}}. */
public class RandomStyleFunction extends LootItemConditionalFunction {
    public static final MapCodec<RandomStyleFunction> CODEC = RecordCodecBuilder.mapCodec(in -> commonFields(in).apply(in, RandomStyleFunction::new));

    private static final DeferredRegister<LootItemFunctionType<?>> DR = DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, CTDMod.MODID);
    private static final DeferredHolder<LootItemFunctionType<?>, LootItemFunctionType<RandomStyleFunction>> TYPE =
            DR.register("random_style", () -> new LootItemFunctionType<>(CODEC));

    private RandomStyleFunction(List<LootItemCondition> conditions) {
        super(conditions);
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
    }

    @Override
    public LootItemFunctionType<RandomStyleFunction> getType() {
        return TYPE.get();
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        return Util.getRandomSafe(CombatStyles.learnable(context.getLevel().registryAccess()).toList(), context.getRandom()).map(StyleManualItem::of).orElse(ItemStack.EMPTY);
    }
}
