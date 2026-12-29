package net.ctd.ctdmod.core.definition;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.api.CTDCreativeTabIds;
import net.ctd.ctdmod.season.beast.AzureDragon;
import net.ctd.ctdmod.season.beast.AzureEssenceItem;
import net.ctd.ctdmod.season.beast.DragonSettings;
import net.ctd.ctdmod.season.beast.SpringBud;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The divine beasts of the seasons, and what they leave. The world never saves them, only their visits. */
public final class CTDDivineBeasts {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, CTDMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<AzureDragon>> AZURE_DRAGON = TYPES.register("azure_dragon", () ->
            EntityType.Builder.of(AzureDragon::new, MobCategory.MISC).sized(DragonSettings.HEAD_WIDTH, DragonSettings.HEAD_HEIGHT).eyeHeight(1.8f).fireImmune().noSave().clientTrackingRange(20).updateInterval(1)
                    .build(CTDMod.MODID + ":azure_dragon"));
    public static final DeferredHolder<EntityType<?>, EntityType<SpringBud>> SPRING_BUD = TYPES.register("spring_bud", () ->
            EntityType.Builder.of(SpringBud::new, MobCategory.MISC).sized(1.6f, 1.5f).noSave().clientTrackingRange(8).build(CTDMod.MODID + ":spring_bud"));

    public static final ItemDefinition<AzureEssenceItem> AZURE_ESSENCE =
            CTDItems.item("Azure Essence", ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "azure_essence"), AzureEssenceItem::new, CTDCreativeTabIds.ALCHEMY);

    private CTDDivineBeasts() {
    }

    /** To call before the items are registered. */
    public static void register(IEventBus modEventBus) {
        TYPES.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(AZURE_DRAGON.get(), AzureDragon.createAttributes().build());
            event.put(SPRING_BUD.get(), SpringBud.createAttributes().build());
        });
    }
}
