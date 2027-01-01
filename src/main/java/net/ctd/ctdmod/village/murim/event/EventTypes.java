package net.ctd.ctdmod.village.murim.event;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.village.murim.event.raid.Raid;
import net.ctd.ctdmod.village.murim.event.raid.RaidRules;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The kinds of {@link VillageEvent}. */
public final class EventTypes {
    private static final DeferredRegister<EventType> DR = DeferredRegister.create(CTDRegistries.VILLAGE_EVENT_TYPE_KEY, CTDMod.MODID);

    public static final DeferredHolder<EventType, EventType> RAID = DR.register("raid", () -> new EventType(RaidRules.CODEC, Raid.CODEC));

    private EventTypes() {
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
    }
}
