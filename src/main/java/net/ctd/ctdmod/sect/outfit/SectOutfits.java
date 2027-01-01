package net.ctd.ctdmod.sect.outfit;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.sect.Sect;
import net.ctd.ctdmod.sect.SectMember;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The four pieces outfits are made of, and all that the members of the sects wear and hold. */
public final class SectOutfits {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CTDMod.MODID);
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
    }

    private SectOutfits() {
    }

    private static void piece(String id, ArmorItem.Type type) {
        PIECES.put(type, ITEMS.registerItem(id, properties -> new OutfitItem(CLOTH, type, properties), new Item.Properties()));
    }

    public static ItemStack icon() {
        ItemStack icon = PIECES.get(ArmorItem.Type.CHESTPLATE).toStack();
        icon.set(CTDDataComponents.OUTFIT, SHOWN);
        return icon;
    }

    /** The eggs of all the members, sect by sect. */
    public static Stream<ItemStack> eggs(HolderLookup.Provider registries) {
        return each(registries, (sect, rank, member) -> Stream.of(SectMember.egg(sect, rank)));
    }

    /** All their weapons, sect by sect. */
    public static Stream<ItemStack> weapons(HolderLookup.Provider registries) {
        return each(registries, (sect, rank, member) -> member.weapon().stream().map(weapon -> weapon.item().getDefaultInstance()));
    }

    /** All they wear, sect by sect, then the outfits that belong to no sect. */
    public static Stream<ItemStack> outfits(HolderLookup.Provider registries) {
        return Stream.concat(each(registries, (sect, rank, member) -> registries.lookupOrThrow(CTDRegistries.OUTFIT).get(Outfit.key(member.outfit())).stream().flatMap(outfit -> OutfitItem.all(outfit).stream())),
                withoutSect(registries).flatMap(outfit -> OutfitItem.all(outfit).stream()));
    }

    /** The outfits that belong to no sect. */
    public static Stream<Holder.Reference<Outfit>> withoutSect(HolderLookup.Provider registries) {
        Set<ResourceLocation> ofSects = Sect.all(registries).flatMap(sect -> sect.value().members().values().stream()).map(Sect.Member::outfit).collect(Collectors.toSet());
        return Outfit.all(registries).filter(outfit -> !ofSects.contains(outfit.key().location()));
    }

    @FunctionalInterface
    private interface Belongings {
        Stream<ItemStack> of(ResourceLocation sect, String rank, Sect.Member member);
    }

    private static Stream<ItemStack> each(HolderLookup.Provider registries, Belongings belongings) {
        return Sect.all(registries).flatMap(sect -> sect.value().members().entrySet().stream().flatMap(member -> belongings.of(sect.key().location(), member.getKey(), member.getValue())));
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        MATERIALS.register(modEventBus);
    }
}
