package net.ctd.ctdmod.combat.style;

import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;

/** Which style an item fights in: the one whose tag, {@code ctdmod:combat_style/<style>}, holds it. */
public final class CombatStyles {
    public static final String SWORD = "sword";
    private static final String FOLDER = "combat_style/";

    private CombatStyles() {
    }

    public static Optional<String> of(ItemStack stack) {
        return stack.getTags().map(TagKey::location).filter(tag -> tag.getNamespace().equals(CTDMod.MODID) && tag.getPath().startsWith(FOLDER))
                .map(tag -> tag.getPath().substring(FOLDER.length())).findFirst();
    }

    @Nullable
    public static CombatStyle get(RegistryAccess registries, String name) {
        return registries.registryOrThrow(CTDRegistries.COMBAT_STYLE).get(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name));
    }
}
