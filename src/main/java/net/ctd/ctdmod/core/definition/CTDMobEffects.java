package net.ctd.ctdmod.core.definition;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Effects changing how entities move, one percent for each level. The game keeps the strongest one and ends them by
 * itself, so zones that overlap do not add up, and leaving one needs nothing.
 */
public final class CTDMobEffects {
    public static final DeferredRegister<MobEffect> DR = DeferredRegister.create(Registries.MOB_EFFECT, CTDMod.MODID);

    /** Entities that do not move with their speed attribute, see {@code SlowedFlightHandler}. */
    public static final TagKey<EntityType<?>> IGNORES_SPEED = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "ignores_movement_speed"));

    private static final int LEVELS = 100;

    /** Walks slower. */
    public static final DeferredHolder<MobEffect, MobEffect> SLOWED =
            percent("slowed", MobEffectCategory.HARMFUL, 0xC8742A, Attributes.MOVEMENT_SPEED, -1);
    /** Jumps with less strength. */
    public static final DeferredHolder<MobEffect, MobEffect> WEIGHED_DOWN =
            percent("weighed_down", MobEffectCategory.HARMFUL, 0x8A4A1C, Attributes.JUMP_STRENGTH, -1);
    /** Walks faster. */
    public static final DeferredHolder<MobEffect, MobEffect> HASTENED =
            percent("hastened", MobEffectCategory.BENEFICIAL, 0x5AB4FF, Attributes.MOVEMENT_SPEED, 1);

    private CTDMobEffects() {
    }

    private static DeferredHolder<MobEffect, MobEffect> percent(String name, MobEffectCategory category, int color,
            Holder<Attribute> attribute, int sign) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "effect." + name);
        return DR.register(name, () -> new MobEffect(category, color) {
        }.addAttributeModifier(attribute, id, (double) sign / LEVELS,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /**
     * Gives one of these effects, without particles.
     *
     * @param share how much it changes, 1 for 100 %
     */
    public static void give(LivingEntity entity, Holder<MobEffect> effect, float share, int ticks) {
        int level = Math.min(Math.round(share * LEVELS), LEVELS);
        if (level > 0 && ticks > 0) {
            boolean hasIcon = !effect.is(WEIGHED_DOWN.getKey()); // Always comes with the first one
            MobEffectInstance given = new MobEffectInstance(effect, ticks, level - 1, true, false, hasIcon);
            if (!entity.getType().is(IGNORES_SPEED)) {
                entity.addEffect(given);
            } else if (!entity.hasEffect(effect) || entity.getEffect(effect).getAmplifier() < level) {
                entity.forceAddEffect(given, null); // Bosses refuse all the usual effects
            }
        }
    }

    /** How much an effect given by {@link #give} changes. */
    public static float shareOf(MobEffectInstance effect) {
        return (effect.getAmplifier() + 1f) / LEVELS;
    }

    /** For a duration in seconds that depends on the strength of what gives the effect. */
    public static int ticks(float seconds) {
        return Mth.ceil(seconds * 20);
    }
}
