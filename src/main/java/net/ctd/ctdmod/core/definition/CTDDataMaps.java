package net.ctd.ctdmod.core.definition;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.FormationFuel;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/** Data maps of the mod: values given to items by JSON in {@code data/ctdmod/data_maps/}. */
public final class CTDDataMaps {
    /** Synced, so that the client knows which items can be put into a formation core. */
    public static final DataMapType<Item, FormationFuel> FORMATION_FUEL = DataMapType
            .builder(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "formation_fuel"), Registries.ITEM,
                    FormationFuel.CODEC)
            .synced(FormationFuel.CODEC, false)
            .build();

    private CTDDataMaps() {
    }

    public static void register(RegisterDataMapTypesEvent event) {
        event.register(FORMATION_FUEL);
    }
}
