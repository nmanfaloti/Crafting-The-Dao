package net.ctd.ctdmod.client.combat.mastery;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.combat.mastery.MasteryRules;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** The words of the mastery. Those of a style come from its name: another one only has to bring its own. */
final class MasteryWords {
    private MasteryWords() {
    }

    static MutableComponent of(String key, Object... arguments) {
        return Component.translatable("gui." + CTDMod.MODID + ".mastery." + key, arguments);
    }

    private static String key(String style) {
        return "combat_style." + CTDMod.MODID + "." + style.replace('/', '.');
    }

    static Component weapon(String weapon) {
        return Component.translatable("weapon_kind." + CTDMod.MODID + "." + weapon);
    }

    static Component technique(String style) {
        return Component.translatable(key(style) + ".technique");
    }

    static Component secret(String style) {
        return Component.translatable(key(style) + ".secret");
    }

    /** The name of the trial of a level. */
    static Component trial(MasteryLevel level) {
        return of("trial." + level.getSerializedName());
    }

    /** What has to be done to reach a level. */
    static Component trial(String style, MasteryLevel level) {
        return Component.translatable(key(style) + ".trial." + level.getSerializedName());
    }

    /** What a level brings. */
    static Component opens(String style, MasteryLevel level) {
        return switch (level) {
            case INITIATE -> technique(style);
            case ADEPT -> of("opens.adept", sooner());
            case MASTER -> of("opens.master", secret(style));
            case UNITY -> Component.translatable(key(style) + ".unity");
        };
    }

    /** How much sooner a technique comes back, in percents. */
    static int sooner() {
        var level = Minecraft.getInstance().level;
        return level == null ? 0 : Math.round(100 * (1 - MasteryRules.of(level.registryAccess()).rest()));
    }

    static Component button() {
        return KeyMapping.createNameSupplier(SpiritWeaponItem.ART_KEY).get();
    }

    static Component held() {
        return of("held", button());
    }
}
