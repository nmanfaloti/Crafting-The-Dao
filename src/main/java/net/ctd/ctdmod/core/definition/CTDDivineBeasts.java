package net.ctd.ctdmod.core.definition;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.api.CTDCreativeTabIds;
import net.ctd.ctdmod.season.beast.AzureDragon;
import net.ctd.ctdmod.season.beast.BirdSettings;
import net.ctd.ctdmod.season.beast.BlackTortoise;
import net.ctd.ctdmod.season.beast.DivineBeast;
import net.ctd.ctdmod.season.beast.DivineKind;
import net.ctd.ctdmod.season.beast.DragonSettings;
import net.ctd.ctdmod.season.beast.EssenceItem;
import net.ctd.ctdmod.season.beast.SpringBud;
import net.ctd.ctdmod.season.beast.TigerBlade;
import net.ctd.ctdmod.season.beast.TigerSettings;
import net.ctd.ctdmod.season.beast.TortoiseSettings;
import net.ctd.ctdmod.season.beast.VermilionBird;
import net.ctd.ctdmod.season.beast.WhiteTiger;
import net.ctd.ctdmod.season.seal.SealSpirit;
import net.ctd.ctdmod.season.seal.SeasonsSealItem;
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
    public static final DeferredHolder<EntityType<?>, EntityType<VermilionBird>> VERMILION_BIRD = TYPES.register("vermilion_bird", () ->
            EntityType.Builder.of(VermilionBird::new, MobCategory.MISC).sized(BirdSettings.WIDTH, BirdSettings.HEIGHT).eyeHeight(1.8f).fireImmune().noSave().clientTrackingRange(20).updateInterval(1)
                    .build(CTDMod.MODID + ":vermilion_bird"));
    public static final DeferredHolder<EntityType<?>, EntityType<WhiteTiger>> WHITE_TIGER = TYPES.register("divine_white_tiger", () ->
            EntityType.Builder.of(WhiteTiger::new, MobCategory.MISC).sized(TigerSettings.WIDTH, TigerSettings.HEIGHT).eyeHeight(4.4f).fireImmune().noSave().clientTrackingRange(20).updateInterval(1)
                    .build(CTDMod.MODID + ":divine_white_tiger"));
    public static final DeferredHolder<EntityType<?>, EntityType<TigerBlade>> TIGER_BLADE = TYPES.register("tiger_blade", () ->
            EntityType.Builder.<TigerBlade>of(TigerBlade::new, MobCategory.MISC).sized(1, 4).noSave().fireImmune().clientTrackingRange(8).build(CTDMod.MODID + ":tiger_blade"));
    public static final DeferredHolder<EntityType<?>, EntityType<BlackTortoise>> BLACK_TORTOISE = TYPES.register("divine_black_tortoise", () ->
            EntityType.Builder.of(BlackTortoise::new, MobCategory.MISC).sized(TortoiseSettings.WIDTH, TortoiseSettings.HEIGHT).fireImmune().noSave().clientTrackingRange(20).updateInterval(1)
                    .build(CTDMod.MODID + ":divine_black_tortoise"));
    public static final DeferredHolder<EntityType<?>, EntityType<SpringBud>> SPRING_BUD = TYPES.register("spring_bud", () ->
            EntityType.Builder.of(SpringBud::new, MobCategory.MISC).sized(1.6f, 1.5f).noSave().clientTrackingRange(8).build(CTDMod.MODID + ":spring_bud"));

    /** Of one of them, called by the seal. */
    public static final DeferredHolder<EntityType<?>, EntityType<SealSpirit>> SEAL_SPIRIT = TYPES.register("seal_spirit", () ->
            EntityType.Builder.<SealSpirit>of(SealSpirit::new, MobCategory.MISC).sized(1.2f, 0.8f).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(1)
                    .build(CTDMod.MODID + ":seal_spirit"));

    public static final ItemDefinition<EssenceItem> AZURE_ESSENCE = essence("Azure Essence", "azure_essence", DivineKind.AZURE_DRAGON);
    public static final ItemDefinition<EssenceItem> VERMILION_ESSENCE = essence("Vermilion Essence", "vermilion_essence", DivineKind.VERMILION_BIRD);
    public static final ItemDefinition<EssenceItem> WHITE_ESSENCE = essence("White Essence", "white_essence", DivineKind.WHITE_TIGER);
    public static final ItemDefinition<EssenceItem> BLACK_ESSENCE = essence("Black Essence", "black_essence", DivineKind.BLACK_TORTOISE);

    /** The four essences made one. */
    public static final ItemDefinition<SeasonsSealItem> SEASONS_SEAL = CTDItems.item("Seal of the Four Seasons", ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "seasons_seal"),
            SeasonsSealItem::new, CTDCreativeTabIds.ALCHEMY);

    private static ItemDefinition<EssenceItem> essence(String name, String id, DivineKind kind) {
        return CTDItems.item(name, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, id), properties -> new EssenceItem(properties, kind), CTDCreativeTabIds.ALCHEMY);
    }

    public static EntityType<? extends DivineBeast> type(DivineKind kind) {
        return switch (kind) {
            case AZURE_DRAGON -> AZURE_DRAGON.get();
            case VERMILION_BIRD -> VERMILION_BIRD.get();
            case WHITE_TIGER -> WHITE_TIGER.get();
            case BLACK_TORTOISE -> BLACK_TORTOISE.get();
        };
    }

    public static ItemDefinition<EssenceItem> essence(DivineKind kind) {
        return switch (kind) {
            case AZURE_DRAGON -> AZURE_ESSENCE;
            case VERMILION_BIRD -> VERMILION_ESSENCE;
            case WHITE_TIGER -> WHITE_ESSENCE;
            case BLACK_TORTOISE -> BLACK_ESSENCE;
        };
    }

    private CTDDivineBeasts() {
    }

    /** To call before the items are registered. */
    public static void register(IEventBus modEventBus) {
        TYPES.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(AZURE_DRAGON.get(), DivineBeast.createAttributes().build());
            event.put(VERMILION_BIRD.get(), DivineBeast.createAttributes().build());
            event.put(WHITE_TIGER.get(), DivineBeast.createAttributes().build());
            event.put(BLACK_TORTOISE.get(), DivineBeast.createAttributes().build());
            event.put(SPRING_BUD.get(), SpringBud.createAttributes().build());
        });
    }
}
