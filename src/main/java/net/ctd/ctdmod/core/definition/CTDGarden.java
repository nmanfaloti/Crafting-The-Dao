package net.ctd.ctdmod.core.definition;

import java.util.Set;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.api.CTDCreativeTabIds;
import net.ctd.ctdmod.garden.SpiritBee;
import net.ctd.ctdmod.garden.SpiritHoneyItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Bee;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The spirit bees, their honey, and what makes them see their hive. The hive and the spirit soil are with the other blocks. */
public final class CTDGarden {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, CTDMod.MODID);
    private static final DeferredRegister<PoiType> POIS = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, CTDMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<SpiritBee>> SPIRIT_BEE = TYPES.register("spirit_bee",
            () -> EntityType.Builder.<SpiritBee>of(SpiritBee::new, MobCategory.CREATURE).sized(0.7f, 0.6f).eyeHeight(0.3f).clientTrackingRange(8)
                    .build(CTDMod.MODID + ":spirit_bee"));
    public static final ItemDefinition<SpiritHoneyItem> SPIRIT_HONEY =
            CTDItems.item("Spirit Honey", id("spirit_honey"), SpiritHoneyItem::new, CTDCreativeTabIds.ALCHEMY);

    static {
        CTDItems.item("spirit_bee_spawn_egg", id("spirit_bee_spawn_egg"), properties -> new DeferredSpawnEggItem(SPIRIT_BEE, 0x1C8A6A, 0xFFD25A, properties));
        // Told to bees by the tag bee_home
        POIS.register("spirit_hive", () -> new PoiType(Set.copyOf(CTDBlocks.SPIRIT_HIVE.block().getStateDefinition().getPossibleStates()), 0, 1));
    }

    private CTDGarden() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, path);
    }

    /** To call before the items are registered. */
    public static void register(IEventBus modEventBus) {
        TYPES.register(modEventBus);
        POIS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(SPIRIT_BEE.get(), Bee.createAttributes().build()));
    }
}
