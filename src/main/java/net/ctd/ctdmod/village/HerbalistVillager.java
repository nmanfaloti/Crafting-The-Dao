package net.ctd.ctdmod.village;

import com.google.common.collect.ImmutableSet;
import java.util.Set;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The herbalist villager, who keeps an {@link HerbStallBlock} and the field around it, see {@link TendField}. */
public final class HerbalistVillager {
    private static final DeferredRegister<PoiType> POIS = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, CTDMod.MODID);
    private static final DeferredRegister<VillagerProfession> PROFESSIONS = DeferredRegister.create(Registries.VILLAGER_PROFESSION, CTDMod.MODID);

    public static final DeferredHolder<PoiType, PoiType> STALL = POIS.register("herb_stall",
            () -> new PoiType(Set.copyOf(CTDBlocks.HERB_STALL.block().getStateDefinition().getPossibleStates()), 1, 1));
    public static final DeferredHolder<VillagerProfession, VillagerProfession> HERBALIST =
            PROFESSIONS.register("herbalist", id -> new VillagerProfession(id.getPath(), poi -> poi.is(STALL.getKey()), poi -> poi.is(STALL.getKey()),
                    ImmutableSet.of(), ImmutableSet.of(), SoundEvents.VILLAGER_WORK_FARMER));

    private HerbalistVillager() {
    }

    public static boolean is(Villager villager) {
        return villager.getVillagerData().getProfession() == HERBALIST.get();
    }

    public static void register(IEventBus modEventBus) {
        POIS.register(modEventBus);
        PROFESSIONS.register(modEventBus);
    }
}
