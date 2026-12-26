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

/** The forged weapons, with a creative tab of their own. A new one is a line here, its model on the client and, if it has one, its power in {@link WeaponPowers}. */
public final class ForgeWeapons {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CTDMod.MODID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CTDMod.MODID);

    /** In the order of the creative tab. */
    public static final List<DeferredItem<SpiritWeaponItem>> ALL = new ArrayList<>();

    public static final DeferredItem<SpiritWeaponItem> MORTAL_SWORD = weapon(WeaponRank.MORTAL, WeaponKind.SWORD);
    public static final DeferredItem<SpiritWeaponItem> MORTAL_SPEAR = weapon(WeaponRank.MORTAL, WeaponKind.SPEAR);
    public static final DeferredItem<SpiritWeaponItem> MORTAL_GAUNTLETS = weapon(WeaponRank.MORTAL, WeaponKind.GAUNTLETS);
    public static final DeferredItem<SpiritWeaponItem> MORTAL_KATANA = weapon(WeaponRank.MORTAL, WeaponKind.KATANA);
    public static final DeferredItem<SpiritWeaponItem> MORTAL_SCYTHE = weapon(WeaponRank.MORTAL, WeaponKind.SCYTHE);
    public static final DeferredItem<SpiritWeaponItem> MORTAL_DAGGERS = weapon(WeaponRank.MORTAL, WeaponKind.DAGGERS);
    public static final DeferredItem<SpiritWeaponItem> MORTAL_BOW = weapon(WeaponRank.MORTAL, WeaponKind.BOW);
    /** The demon sword. */
    public static final DeferredItem<SpiritWeaponItem> PRIMORDIAL_SWORD = weapon(WeaponRank.PRIMORDIAL, WeaponKind.SWORD);

    static {
        TABS.register("forge_weapons", () -> CreativeModeTab.builder()
                .title(Component.translatable("creative_tab.ctdmod.forge_weapons"))
                .icon(PRIMORDIAL_SWORD::toStack)
                .displayItems((parameters, output) -> ALL.forEach(output::accept))
                .build());
    }

    private ForgeWeapons() {
    }

    private static DeferredItem<SpiritWeaponItem> weapon(WeaponRank rank, WeaponKind kind) {
        DeferredItem<SpiritWeaponItem> item = ITEMS.registerItem(rank.id() + "_" + kind.id(),
                properties -> new SpiritWeaponItem(kind, rank, properties), new Item.Properties());
        ALL.add(item);
        return item;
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
