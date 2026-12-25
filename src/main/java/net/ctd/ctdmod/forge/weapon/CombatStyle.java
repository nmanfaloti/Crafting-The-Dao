package net.ctd.ctdmod.forge.weapon;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The ways of fighting. The item tags {@code ctdmod:combat_styles/*} say which weapons serve each one; a weapon may serve several. */
public enum CombatStyle {
    BLADE,
    REACH,
    MIGHT,
    FISTS,
    SHADOW,
    RANGED;

    private final TagKey<Item> weapons = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "combat_styles/" + name().toLowerCase(Locale.ROOT)));

    public TagKey<Item> weapons() {
        return weapons;
    }

    public Component displayName() {
        return Component.translatable("tag.item.ctdmod.combat_styles." + name().toLowerCase(Locale.ROOT));
    }

    public static List<CombatStyle> of(ItemStack weapon) {
        return Arrays.stream(values()).filter(style -> weapon.is(style.weapons)).toList();
    }
}
