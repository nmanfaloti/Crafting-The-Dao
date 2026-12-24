package net.ctd.ctdmod.forge;

import java.util.Optional;

import com.mojang.serialization.Codec;

import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The five elements, in the order in which each one feeds the next. A material gives its own to a forged weapon. */
public enum ForgeElement implements StringRepresentable {
    WOOD("wood", Items.MOSS_BLOCK, 0x5FD35A),
    FIRE("fire", Items.BLAZE_POWDER, 0xFF7A1E),
    EARTH("earth", Items.POINTED_DRIPSTONE, 0xD9A441),
    METAL("metal", Items.GOLD_INGOT, 0xF2EFE0),
    WATER("water", Items.BLUE_ICE, 0x4FB4FF);

    public static final Codec<ForgeElement> CODEC = StringRepresentable.fromEnum(ForgeElement::values);

    private static final int EFFECT_TICKS = 80;

    private final String name;
    private final Item material;
    private final int color;

    ForgeElement(String name, Item material, int color) {
        this.name = name;
        this.material = material;
        this.color = color;
    }

    public static Optional<ForgeElement> of(ItemStack stack) {
        for (ForgeElement element : values()) {
            if (stack.is(element.material)) {
                return Optional.of(element);
            }
        }
        return Optional.empty();
    }

    /** Wood feeds Fire, whose ashes make Earth, which holds Metal, on which Water gathers, which grows Wood. */
    public ForgeElement feeds() {
        return values()[(ordinal() + 1) % values().length];
    }

    /** Wood splits Earth, which stops Water, which puts out Fire, which melts Metal, which cuts Wood. */
    public ForgeElement defeats() {
        return values()[(ordinal() + 2) % values().length];
    }

    /** The material that gives it, to show it. */
    public ItemStack icon() {
        return material.getDefaultInstance();
    }

    public int color() {
        return color;
    }

    public Component displayName() {
        return Component.translatable("forge.ctdmod.element." + name).withColor(color);
    }

    /** What it does to those a weapon hits, in words. */
    public Component effect() {
        return Component.translatable("forge.ctdmod.element." + name + ".effect");
    }

    /** What it does to those a weapon hits. Metal only makes the weapon stronger. */
    void strike(LivingEntity target) {
        switch (this) {
            case WOOD -> target.addEffect(new MobEffectInstance(MobEffects.POISON, EFFECT_TICKS));
            case FIRE -> target.igniteForTicks(EFFECT_TICKS);
            case EARTH -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, EFFECT_TICKS));
            case WATER -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, EFFECT_TICKS, 1));
            case METAL -> { }
        }
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
