package net.ctd.ctdmod.sect.outfit;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.sect.Sect;
import net.ctd.ctdmod.sect.SectMember;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The four pieces outfits are made of, and the creative tab where the members of the sects are found, with all they wear and hold. */
public final class SectOutfits {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CTDMod.MODID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CTDMod.MODID);
    private static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, CTDMod.MODID);
    /** As well as leather. */
    private static final int ENCHANTS = 15;

    /** The outfit on the creative tab. */
    private static final ResourceLocation SHOWN = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "mont_hua_master");

    /** What a piece protects is told by its outfit. The one layer is there to be drawn: its picture comes from the outfit too. */
    private static final DeferredHolder<ArmorMaterial, ArmorMaterial> CLOTH = MATERIALS.register("sect_cloth", () -> new ArmorMaterial(Map.of(), ENCHANTS, SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Ingredient.EMPTY, List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sect_cloth"))), 0, 0));

    public static final Map<ArmorItem.Type, DeferredItem<OutfitItem>> PIECES = new EnumMap<>(ArmorItem.Type.class);

    static {
        piece("outfit_head", ArmorItem.Type.HELMET);
        piece("outfit_chest", ArmorItem.Type.CHESTPLATE);
        piece("outfit_legs", ArmorItem.Type.LEGGINGS);
        piece("outfit_feet", ArmorItem.Type.BOOTS);
        TABS.register("sect_outfits", () -> CreativeModeTab.builder()
                .title(Component.translatable("creative_tab.ctdmod.sect_outfits"))
                .icon(SectOutfits::icon)
                .displayItems((parameters, output) -> contents(parameters.holders()).forEach(output::accept))
                .build());
    }

    private SectOutfits() {
    }

    private static void piece(String id, ArmorItem.Type type) {
        PIECES.put(type, ITEMS.registerItem(id, properties -> new OutfitItem(CLOTH, type, properties), new Item.Properties()));
    }

    private static ItemStack icon() {
        ItemStack icon = PIECES.get(ArmorItem.Type.CHESTPLATE).toStack();
        icon.set(CTDDataComponents.OUTFIT, SHOWN);
        return icon;
    }

    /** Member by member: their egg, their weapon, then what they wear. The heads have nothing of their own yet: they wear what their masters do. */
    private static Stream<ItemStack> contents(HolderLookup.Provider registries) {
        return Sect.all(registries).flatMap(sect -> sect.value().members().entrySet().stream().flatMap(member -> member.getValue().leader().isPresent() ? Stream.of(SectMember.egg(sect.key().location(), member.getKey())) : Stream.concat(
                Stream.concat(Stream.of(SectMember.egg(sect.key().location(), member.getKey())), member.getValue().weapon().stream().map(weapon -> weapon.item().getDefaultInstance())),
                registries.lookupOrThrow(CTDRegistries.OUTFIT).get(Outfit.key(member.getValue().outfit())).stream().flatMap(outfit -> OutfitItem.all(outfit).stream()))));
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        MATERIALS.register(modEventBus);
        TABS.register(modEventBus);
    }
}
