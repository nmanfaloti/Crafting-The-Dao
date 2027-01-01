package net.ctd.ctdmod.combat.style;

import net.minecraft.world.item.Item;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.Iterator;
import net.ctd.ctdmod.combat.foe.CombatFoe;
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

    /** Asked many times a tick, for everyone who fights: what a name means is only worked out once. */
    private static final Map<TagKey<Item>, Optional<String>> WEAPONS = new ConcurrentHashMap<>();
    private static final Map<String, ResourceKey<CombatStyle>> KEYS = new ConcurrentHashMap<>();

    private CombatStyles() {
    }

    /** Which weapon an item is, for a fight. */
    public static Optional<String> of(ItemStack stack) {
        Iterator<TagKey<Item>> tags = stack.getTags().iterator();
        while (tags.hasNext()) {
            Optional<String> weapon = WEAPONS.computeIfAbsent(tags.next(), CombatStyles::named);
            if (weapon.isPresent()) {
                return weapon;
            }
        }
        return Optional.empty();
    }

    /** The weapon a tag stands for. */
    private static Optional<String> named(TagKey<Item> tag) {
        String path = tag.location().getPath();
        return tag.location().getNamespace().equals(CTDMod.MODID) && path.startsWith(FOLDER) ? Optional.of(path.substring(FOLDER.length())) : Optional.empty();
    }

    /** The style someone fights in with what they hold: the one they chose, or the plain one. */
    public static Optional<String> of(LivingEntity body) {
        return of(body.getMainHandItem()).map(weapon -> {
            String chosen = body instanceof Player ? body.getData(CTDAttachments.COMBAT_STYLES).of(weapon) : body instanceof CombatFoe foe ? foe.style(weapon) : weapon;
            return get(body.registryAccess(), chosen) == null ? weapon : chosen;
        });
    }

    /** The weapon a style is for. */
    public static String weapon(String style) {
        int end = style.indexOf('/');
        return end < 0 ? style : style.substring(0, end);
    }

    /** From a manual: the plain style of a weapon is known by all. */
    public static boolean isLearnt(String style) {
        return !weapon(style).equals(style);
    }

    /** All that can be learned. */
    public static Stream<String> learnable(RegistryAccess registries) {
        return registries.registryOrThrow(CTDRegistries.COMBAT_STYLE).keySet().stream().map(ResourceLocation::getPath).filter(CombatStyles::isLearnt).sorted();
    }

    /** What anyone may come to learn: no sect keeps it. */
    public static Stream<String> common(RegistryAccess registries) {
        return learnable(registries).filter(style -> get(registries, style).sect().isEmpty());
    }

    public static Component title(String style) {
        return Component.translatable("combat_style." + CTDMod.MODID + "." + style.replace('/', '.'));
    }

    public static ResourceKey<CombatStyle> key(String style) {
        return KEYS.computeIfAbsent(style, name -> ResourceKey.create(CTDRegistries.COMBAT_STYLE, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name)));
    }

    @Nullable
    public static CombatStyle get(RegistryAccess registries, String name) {
        return registries.registryOrThrow(CTDRegistries.COMBAT_STYLE).get(key(name));
    }
}
