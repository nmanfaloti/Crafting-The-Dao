package net.ctd.ctdmod.village;

import java.util.Set;
import java.util.stream.Collectors;

import com.google.common.collect.ImmutableSet;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.block.alchemy.AlchemyCauldron;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The alchemist villager, who works at any alchemy cauldron. What they trade is in {@link AlchemistTrades}. */
public final class AlchemistVillager {
    private static final DeferredRegister<PoiType> POIS =
            DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, CTDMod.MODID);
    private static final DeferredRegister<VillagerProfession> PROFESSIONS =
            DeferredRegister.create(Registries.VILLAGER_PROFESSION, CTDMod.MODID);

    public static final DeferredHolder<PoiType, PoiType> CAULDRON =
            POIS.register("alchemy_cauldron", () -> new PoiType(cauldrons(), 1, 1));
    public static final DeferredHolder<VillagerProfession, VillagerProfession> ALCHEMIST =
            PROFESSIONS.register("alchemist", id -> new VillagerProfession(id.getPath(),
                    poi -> poi.is(CAULDRON.getKey()), poi -> poi.is(CAULDRON.getKey()),
                    ImmutableSet.of(), ImmutableSet.of(), SoundEvents.VILLAGER_WORK_CLERIC));

    private AlchemistVillager() {
    }

    public static void register(IEventBus modEventBus) {
        POIS.register(modEventBus);
        PROFESSIONS.register(modEventBus);
    }

    private static Set<BlockState> cauldrons() {
        return CTDBlocks.BLOCKS.stream()
                .filter(definition -> definition.block() instanceof AlchemyCauldron)
                .flatMap(definition -> definition.block().getStateDefinition().getPossibleStates().stream())
                .collect(Collectors.toUnmodifiableSet());
    }
}
