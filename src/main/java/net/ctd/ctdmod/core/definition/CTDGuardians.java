package net.ctd.ctdmod.core.definition;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.herb.guardian.GuardianKind;
import net.ctd.ctdmod.herb.guardian.HerbGuardian;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The beasts that guard strong herbs, and their eggs. */
public final class CTDGuardians {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, CTDMod.MODID);
    private static final Map<GuardianKind, DeferredHolder<EntityType<?>, EntityType<HerbGuardian>>> GUARDIANS = new EnumMap<>(GuardianKind.class);

    static {
        guardian(GuardianKind.WHITE_TIGER, 0xF2F2EE, 0x272934);
        guardian(GuardianKind.JADE_SERPENT, 0x218C64, 0xFFC83C);
        guardian(GuardianKind.FROST_WOLF, 0x7FA7C6, 0xF4FEFF);
        guardian(GuardianKind.THUNDER_QILIN, 0x2C3883, 0xFFC83C);
        guardian(GuardianKind.EMBER_LION, 0x1E171B, 0xFF8A1C);
    }

    private CTDGuardians() {
    }

    private static void guardian(GuardianKind kind, int hide, int marks) {
        String path = kind.getSerializedName();
        DeferredHolder<EntityType<?>, EntityType<HerbGuardian>> type = TYPES.register(path, () -> {
            EntityType.Builder<HerbGuardian> builder = EntityType.Builder.<HerbGuardian>of((made, level) -> new HerbGuardian(made, level, kind), MobCategory.CREATURE)
                    .sized(kind.width(), kind.height()).clientTrackingRange(10);
            return (kind == GuardianKind.EMBER_LION ? builder.fireImmune() : builder).build(CTDMod.MODID + ":" + path);
        });
        GUARDIANS.put(kind, type);
        CTDItems.item(path + "_spawn_egg", ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, path + "_spawn_egg"),
                properties -> new DeferredSpawnEggItem(type, hide, marks, properties));
    }

    public static EntityType<HerbGuardian> type(GuardianKind kind) {
        return GUARDIANS.get(kind).get();
    }

    /** The herbs it guards, as the {@code wild_<herb>} features have them. */
    public static List<CTDHerbs.Herb> herbs(GuardianKind kind) {
        return switch (kind) {
            case WHITE_TIGER -> List.of(CTDHerbs.GINSENG, CTDHerbs.MILLENNIAL_GINGER, CTDHerbs.MOON_DATURA);
            case JADE_SERPENT -> List.of(CTDHerbs.SPIRIT_DEW_GRASS, CTDHerbs.SHADOW_MUSHROOM, CTDHerbs.HEARTBREAK_GRASS, CTDHerbs.BLACK_ACONITE);
            case FROST_WOLF -> List.of(CTDHerbs.ICE_SOUL_FLOWER);
            case THUNDER_QILIN -> List.of(CTDHerbs.THUNDER_ESSENCE_FRUIT);
            case EMBER_LION -> List.of(CTDHerbs.PRIMORDIAL_BLOOD_GINGER);
        };
    }

    /** To call before the items are registered. */
    public static void register(IEventBus modEventBus) {
        TYPES.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) ->
                GUARDIANS.values().forEach(type -> event.put(type.get(), HerbGuardian.createAttributes().build())));
    }
}
