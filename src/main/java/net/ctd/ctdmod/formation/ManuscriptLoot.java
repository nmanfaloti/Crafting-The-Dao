package net.ctd.ctdmod.formation;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.items.formation.FormationManuscriptItem;
import net.minecraft.Util;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Puts manuscripts in the places of the {@link DiscoveryRules}: {@code {"type": "ctdmod:formation_manuscripts"}}. */
public final class ManuscriptLoot extends LootModifier {
    private static final MapCodec<ManuscriptLoot> CODEC =
            RecordCodecBuilder.mapCodec(instance -> codecStart(instance).apply(instance, ManuscriptLoot::new));
    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> DR =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, CTDMod.MODID);

    static {
        DR.register("formation_manuscripts", () -> CODEC);
    }

    private ManuscriptLoot(LootItemCondition[] conditions) {
        super(conditions);
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        RegistryAccess registries = context.getLevel().registryAccess();
        DiscoveryRules rules = DiscoveryRules.of(registries);
        for (DiscoveryRules.Place place : rules.places()) {
            if (place.lootTables().contains(context.getQueriedLootTableId())
                    && context.getRandom().nextFloat() < place.chance()) {
                draw(rules.givenBy(place, registries), finder(context), context.getRandom())
                        .map(FormationManuscriptItem::of).ifPresent(loot::add);
            }
        }
        return loot;
    }

    /** One of these formations, that the player does not know if there is one. */
    public static Optional<ResourceKey<Formation>> draw(List<ResourceKey<Formation>> formations,
            @Nullable Player finder, RandomSource random) {
        List<ResourceKey<Formation>> unknown = finder == null ? List.of()
                : formations.stream().filter(formation -> !FormationKnowledge.knows(finder, formation)).toList();
        return Util.getRandomSafe(unknown.isEmpty() ? formations : unknown, random);
    }

    /** Who opened the chest, or killed the boss. */
    @Nullable
    private static Player finder(LootContext context) {
        Player killer = context.getParamOrNull(LootContextParams.LAST_DAMAGE_PLAYER);
        return killer == null && context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof Player opener
                ? opener : killer;
    }
}
