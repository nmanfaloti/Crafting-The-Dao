package net.ctd.ctdmod.items;

import com.mojang.serialization.Codec;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * Quality grades of crafted items, stored as an integer level in the {@code ctdmod:grade} data component.
 */
public enum ItemGrade implements StringRepresentable {
    MORTAL(1, "mortal", ChatFormatting.GRAY, 1.0f, 25f, 0x8A8A8A),
    EARTHLY(2, "earthly", ChatFormatting.GREEN, 1.25f, 15f, 0x55E06A),
    HEAVENLY(3, "heavenly", ChatFormatting.AQUA, 1.6f, 8f, 0x5AD8FF),
    DIVINE(4, "divine", ChatFormatting.GOLD, 2.0f, 0f, 0xFFC93C);

    /** By name, for data files. */
    public static final Codec<ItemGrade> CODEC = StringRepresentable.fromEnum(ItemGrade::values);

    private final int level;
    private final String name;
    private final ChatFormatting color;
    private final float pillPotency;
    private final float pillToxicity;
    private final int haloColor;

    ItemGrade(int level, String name, ChatFormatting color, float pillPotency, float pillToxicity, int haloColor) {
        this.level = level;
        this.name = name;
        this.color = color;
        this.pillPotency = pillPotency;
        this.pillToxicity = pillToxicity;
        this.haloColor = haloColor;
    }

    /** How strong a pill of this grade is (1 = the pill's base effect). */
    public float pillPotency() {
        return pillPotency;
    }

    /** Toxicity a pill of this grade adds, before the pill's own factor. */
    public float pillToxicity() {
        return pillToxicity;
    }

    /** Colour (RGB) of the halo drawn around items of this grade. */
    public int haloColor() {
        return haloColor;
    }

    public ChatFormatting color() {
        return color;
    }

    @Override
    public String getSerializedName() {
        return name;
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
