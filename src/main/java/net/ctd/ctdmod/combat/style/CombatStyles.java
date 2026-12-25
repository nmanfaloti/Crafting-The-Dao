package net.ctd.ctdmod.combat.style;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Which style an item fights in: the one whose tag, {@code ctdmod:combat_style/<style>}, holds it. */
public final class CombatStyles {
    public static final String SWORD = "sword";

    private static final List<TagKey<Item>> TAGS = List.of(tag(SWORD));
    private static final String FOLDER = "combat_style/";

    private CombatStyles() {
    }

    private static TagKey<Item> tag(String style) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, FOLDER + style));
    }

    public static Optional<String> of(ItemStack stack) {
        return TAGS.stream().filter(stack::is).findFirst().map(tag -> tag.location().getPath().substring(FOLDER.length()));
    }
}
