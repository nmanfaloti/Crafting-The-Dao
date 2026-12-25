package net.ctd.ctdmod.combat.style;

import java.util.Optional;
import java.util.stream.Stream;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The styles, by name. That of a weapon, such as {@code sword}, is its plain fight; those one learns for it are under it: {@code sword/swallow}.
 * An item is the weapon whose tag, {@code ctdmod:combat_style/<weapon>}, holds it.
 */
public final class CombatStyles {
    public static final String SWORD = "sword";
    private static final String FOLDER = "combat_style/";

    private CombatStyles() {
    }

    /** Which weapon an item is, for a fight. */
    public static Optional<String> of(ItemStack stack) {
        return stack.getTags().map(TagKey::location).filter(tag -> tag.getNamespace().equals(CTDMod.MODID) && tag.getPath().startsWith(FOLDER))
                .map(tag -> tag.getPath().substring(FOLDER.length())).findFirst();
    }

    /** The style someone fights in with what they hold: the one they chose, or the plain one. */
    public static Optional<String> of(LivingEntity body) {
        return of(body.getMainHandItem()).map(weapon -> {
            String chosen = body instanceof Player ? body.getData(CTDAttachments.COMBAT_STYLES).of(weapon) : weapon;
            return get(body.registryAccess(), chosen) == null ? weapon : chosen;
        });
    }

    /** The weapon a style is for. */
    public static String weapon(String style) {
        int end = style.indexOf('/');
        return end < 0 ? style : style.substring(0, end);
    }

    /** All that can be learned. */
    public static Stream<String> learnable(RegistryAccess registries) {
        return registries.registryOrThrow(CTDRegistries.COMBAT_STYLE).keySet().stream().map(ResourceLocation::getPath).filter(style -> !weapon(style).equals(style)).sorted();
    }

    public static Component title(String style) {
        return Component.translatable("combat_style." + CTDMod.MODID + "." + style.replace('/', '.'));
    }

    public static ResourceKey<CombatStyle> key(String style) {
        return ResourceKey.create(CTDRegistries.COMBAT_STYLE, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, style));
    }

    @Nullable
    public static CombatStyle get(RegistryAccess registries, String name) {
        return registries.registryOrThrow(CTDRegistries.COMBAT_STYLE).get(key(name));
    }
}
