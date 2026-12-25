package net.ctd.ctdmod.forge;

import java.util.Optional;

import com.mojang.serialization.Codec;

import net.minecraft.network.chat.Component;
import net.minecraft.tags.EntityTypeTags;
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

    /** 3: Fire dries Water, which washes Earth away, which smothers Wood, which wears Metal out, which splits Fire. 2: the usual cycle, the other way round. */
    private static final int WAY = 3;
    /** What a blow gains against the element it defeats, and loses against the one that defeats it. */
    private static final float ADVANTAGE = 0.25f;
    private static final float WEAKNESS = -0.15f;

    /** The points of the pentagram. */
    public ForgeElement defeats() {
        return values()[(ordinal() + WAY) % values().length];
    }

    /** The one that defeats it. */
    public ForgeElement fears() {
        return values()[(ordinal() + values().length - WAY) % values().length];
    }

    /** The element of someone: the one of the weapon in their hand, or of what they are made of. */
    static Optional<ForgeElement> of(LivingEntity entity) {
        return Optional.ofNullable(entity.getMainHandItem().get(Forge.ELEMENT.get()))
                .or(() -> entity.fireImmune() ? Optional.of(FIRE) : entity.getType().is(EntityTypeTags.AQUATIC) ? Optional.of(WATER) : Optional.empty());
    }

    /** What a blow of this element is multiplied by against someone. */
    float against(LivingEntity target) {
        return 1 + of(target).map(other -> other == defeats() ? ADVANTAGE : other == fears() ? WEAKNESS : 0).orElse(0f);
    }

    /** What it defeats and what defeats it, in words. */
    public Component rivals() {
        return Component.translatable("forge.ctdmod.element.rivals", defeats().displayName(), fears().displayName());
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
