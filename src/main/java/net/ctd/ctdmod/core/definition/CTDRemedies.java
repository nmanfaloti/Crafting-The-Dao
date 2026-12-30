package net.ctd.ctdmod.core.definition;

import java.util.function.Function;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.api.CTDCreativeTabIds;
import net.ctd.ctdmod.remedy.DriedHerbItem;
import net.ctd.ctdmod.remedy.InfusionItem;
import net.ctd.ctdmod.remedy.PoulticeItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/** What is made of dried herbs. The drying rack and the mortar are with the other blocks. */
public final class CTDRemedies {
    public static final ItemDefinition<DriedHerbItem> DRIED_HERB = item("Dried Herb", "dried_herb", DriedHerbItem::new);
    public static final ItemDefinition<InfusionItem> INFUSION = item("Infusion", "infusion", InfusionItem::new);
    public static final ItemDefinition<PoulticeItem> POULTICE = item("Poultice", "poultice", PoulticeItem::new);

    private CTDRemedies() {
    }

    private static <T extends Item> ItemDefinition<T> item(String name, String path, Function<Item.Properties, T> factory) {
        return CTDItems.item(name, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, path), factory, CTDCreativeTabIds.ALCHEMY);
    }

    /** Loads the class, before the items are registered. */
    public static void init() {
    }
}
