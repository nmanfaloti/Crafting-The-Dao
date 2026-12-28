package net.ctd.ctdmod.core.definition;

import java.util.EnumMap;
import java.util.Map;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.api.CTDCreativeTabIds;
import net.ctd.ctdmod.insect.InsectKind;
import net.ctd.ctdmod.insect.VenomItem;
import net.ctd.ctdmod.insect.VenomousInsect;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The venomous insects, their eggs and their venom. Their jar is with the other blocks. */
public final class CTDInsects {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, CTDMod.MODID);
    private static final Map<InsectKind, DeferredHolder<EntityType<?>, EntityType<VenomousInsect>>> INSECTS = new EnumMap<>(InsectKind.class);

    static {
        insect(InsectKind.AZURE_CENTIPEDE, 0x134F9E, 0xF27A1F);
        insect(InsectKind.BLACK_SCORPION, 0x19111F, 0x93DC2F);
        insect(InsectKind.ICE_SILKWORM, 0xD3EBF7, 0x6CC4FB);
    }

    public static final ItemDefinition<VenomItem> VENOM = CTDItems.item("Venom", id("venom"), VenomItem::new, CTDCreativeTabIds.ALCHEMY);

    private CTDInsects() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, path);
    }

    private static void insect(InsectKind kind, int shell, int marks) {
        String path = kind.getSerializedName();
        DeferredHolder<EntityType<?>, EntityType<VenomousInsect>> type = TYPES.register(path,
                () -> EntityType.Builder.<VenomousInsect>of((made, level) -> new VenomousInsect(made, level, kind), MobCategory.MONSTER)
                        .sized(0.7f, 0.4f).eyeHeight(0.25f).clientTrackingRange(8).build(CTDMod.MODID + ":" + path));
        INSECTS.put(kind, type);
        CTDItems.item(path + "_spawn_egg", id(path + "_spawn_egg"), properties -> new DeferredSpawnEggItem(type, shell, marks, properties));
    }

    public static EntityType<VenomousInsect> type(InsectKind kind) {
        return INSECTS.get(kind).get();
    }

    /** To call before the items are registered. */
    public static void register(IEventBus modEventBus) {
        TYPES.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) ->
                INSECTS.values().forEach(type -> event.put(type.get(), VenomousInsect.createAttributes().build())));
        modEventBus.addListener(VenomousInsect::registerSpawns);
    }
}
