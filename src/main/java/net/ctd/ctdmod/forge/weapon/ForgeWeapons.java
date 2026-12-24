package net.ctd.ctdmod.forge.weapon;

import java.util.ArrayList;
import java.util.List;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The 54 forged weapons, with a creative tab of their own: one column per kind, one row per rank. */
public final class ForgeWeapons {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CTDMod.MODID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CTDMod.MODID);

    /** Rank after rank, each with its nine weapons. */
    public static final List<DeferredItem<SpiritWeaponItem>> ALL = new ArrayList<>();

    static {
        for (WeaponRank rank : WeaponRank.values()) {
            for (WeaponKind kind : WeaponKind.values()) {
                ALL.add(ITEMS.registerItem(rank.id() + "_" + kind.id(),
                        properties -> new SpiritWeaponItem(kind, rank, properties), new Item.Properties()));
            }
        }
        TABS.register("forge_weapons", () -> CreativeModeTab.builder()
                .title(Component.translatable("creative_tab.ctdmod.forge_weapons"))
                .icon(() -> ALL.get(WeaponRank.DIVINE.ordinal() * WeaponKind.values().length).toStack())
                .displayItems((parameters, output) -> ALL.forEach(output::accept))
                .build());
    }

    private ForgeWeapons() {
    }

    public static SpiritWeaponItem of(WeaponKind kind, WeaponRank rank) {
        return ALL.get(rank.ordinal() * WeaponKind.values().length + kind.ordinal()).get();
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        TABS.register(modEventBus);
        modEventBus.addListener((RegisterPayloadHandlersEvent event) ->
                event.registrar(CTDMod.MODID).playToClient(PowerPayload.TYPE, PowerPayload.STREAM_CODEC, PowerPayload::handle)
                        .playToClient(DomainPayload.TYPE, DomainPayload.STREAM_CODEC, DomainPayload::handle)
                        .playToClient(DomainStrikePayload.TYPE, DomainStrikePayload.STREAM_CODEC, DomainStrikePayload::handle));
    }
}
