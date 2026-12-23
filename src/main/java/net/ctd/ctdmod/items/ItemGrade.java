package net.ctd.ctdmod.items;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * Quality grades of crafted items, stored as an integer level in the {@code ctdmod:grade} data component.
 */
public enum ItemGrade {
    MORTAL(1, "mortal", ChatFormatting.GRAY),
    EARTHLY(2, "earthly", ChatFormatting.GREEN),
    HEAVENLY(3, "heavenly", ChatFormatting.AQUA),
    DIVINE(4, "divine", ChatFormatting.GOLD);

    private final int level;
    private final String name;
    private final ChatFormatting color;

    ItemGrade(int level, String name, ChatFormatting color) {
        this.level = level;
        this.name = name;
        this.color = color;
    }

    public int level() {
        return level;
    }

    public static ItemGrade min() {
        return MORTAL;
    }

    public static ItemGrade max() {
        return DIVINE;
    }

    /** Clamps a raw level into the valid range. */
    public static int clamp(int level) {
        return Math.max(min().level, Math.min(max().level, level));
    }

    /** The grade for a raw level, clamped into the valid range. */
    public static ItemGrade fromLevel(int level) {
        return values()[clamp(level) - 1];
    }

    public Component displayName() {
        return Component.translatable("grade.ctdmod." + name).withStyle(color);
    }
}
