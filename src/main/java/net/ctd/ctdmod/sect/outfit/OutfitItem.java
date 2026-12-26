package net.ctd.ctdmod.sect.outfit;

import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** A piece of an {@link Outfit}: one item for each place on the body; the stack tells which outfit it comes from. */
public class OutfitItem extends ArmorItem {
    public OutfitItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        // the crafting grid would mend two pieces into one that has forgotten its outfit
        super(material, type, properties.stacksTo(1).setNoRepair());
    }

    public static ItemStack of(Holder.Reference<Outfit> outfit, Type type) {
        Outfit rules = outfit.value();
        ItemStack stack = new ItemStack(SectOutfits.PIECES.get(type).get());
        stack.set(CTDDataComponents.OUTFIT.get(), outfit.key().location());
        stack.set(DataComponents.MAX_DAMAGE, type.getDurability(rules.durability()));
        stack.set(DataComponents.DAMAGE, 0);
        // the same name as the armour of the game: a piece replaces another, it does not add to it
        ResourceLocation id = ResourceLocation.withDefaultNamespace("armor." + type.getName());
        EquipmentSlotGroup place = EquipmentSlotGroup.bySlot(type.getSlot());
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(id, rules.protection().getOrDefault(type, 0), AttributeModifier.Operation.ADD_VALUE), place)
                .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, rules.toughness(), AttributeModifier.Operation.ADD_VALUE), place).build());
        return stack;
    }

    /** All the pieces of an outfit, from head to feet. */
    public static List<ItemStack> all(Holder.Reference<Outfit> outfit) {
        return outfit.value().pieces().stream().map(type -> of(outfit, type)).toList();
    }

    /**
     * What is left of an outfit.
     *
     * @param chance from 0 to 1, excluded, compared with what the outfit gives
     * @param which  from 0 to 1, excluded: the piece
     */
    public static Optional<ItemStack> left(Holder.Reference<Outfit> outfit, float chance, float which) {
        List<Type> pieces = outfit.value().pieces();
        return chance < outfit.value().drops() && !pieces.isEmpty() ? Optional.of(of(outfit, pieces.get((int) (which * pieces.size())))) : Optional.empty();
    }

    @Nullable
    public static ResourceLocation outfit(ItemStack stack) {
        return stack.getItem() instanceof OutfitItem ? stack.get(CTDDataComponents.OUTFIT.get()) : null;
    }

    public static ResourceLocation texture(ResourceLocation outfit) {
        return outfit.withPath(path -> "textures/entity/outfit/" + path + ".png");
    }

    @Override
    @Nullable
    public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean innerModel) {
        ResourceLocation outfit = outfit(stack);
        return outfit == null ? null : texture(outfit);
    }

    @Override
    public Component getName(ItemStack stack) {
        ResourceLocation outfit = outfit(stack);
        return outfit == null ? super.getName(stack) : Component.translatable(getDescriptionId() + ".of", Outfit.title(outfit));
    }
}
