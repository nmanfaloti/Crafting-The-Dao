package net.ctd.ctdmod.core.definition;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.Grip;
import net.ctd.ctdmod.alchemy.pill.effect.AccumulationEffect;
import net.ctd.ctdmod.alchemy.pill.effect.HundredVenomsEffect;
import net.ctd.ctdmod.alchemy.pill.effect.MendingEffect;
import net.ctd.ctdmod.alchemy.pill.effect.ShadowEffect;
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
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Status effects. Those of the pills keep their strength in the amplifier as a percentage
 * ({@code amplifier + 1} = strength in %), so that a grade or a toxicity penalty is kept exactly.
 * <p>
 * Those of the formations change how entities move, one percent for each level. The game keeps the strongest one and
 * ends them by itself, so zones that overlap do not add up, and leaving one needs nothing.
 */
public final class CTDMobEffects {
    public static final DeferredRegister<MobEffect> DR = DeferredRegister.create(Registries.MOB_EFFECT, CTDMod.MODID);

    /** Heals over time: strength = hundredths of a health point per second. */
    public static final DeferredHolder<MobEffect, MendingEffect> MENDING = DR.register("mending", MendingEffect::new);
    /** Mobs notice you from less far: strength = % of detection range removed. */
    public static final DeferredHolder<MobEffect, ShadowEffect> SHADOW = DR.register("shadow", ShadowEffect::new);
    /** More Qi from meditation: strength = % of extra Qi. */
    public static final DeferredHolder<MobEffect, AccumulationEffect> ACCUMULATION =
            DR.register("accumulation", AccumulationEffect::new);
    /** Immune to poison and to toxicity from outside. */
    public static final DeferredHolder<MobEffect, HundredVenomsEffect> HUNDRED_VENOMS =
            DR.register("hundred_venoms", HundredVenomsEffect::new);

    /** Qi comes back little by little: strength = % of the reserve per minute. */
    public static final DeferredHolder<MobEffect, net.ctd.ctdmod.cuisine.QiSpringEffect> QI_SPRING =
            DR.register("qi_spring", net.ctd.ctdmod.cuisine.QiSpringEffect::new);
    /** The cold never sets in. */
    public static final DeferredHolder<MobEffect, net.ctd.ctdmod.cuisine.InnerWarmthEffect> INNER_WARMTH =
            DR.register("inner_warmth", net.ctd.ctdmod.cuisine.InnerWarmthEffect::new);
    /** Toxicity goes little by little: strength = tenths of a point per minute. */
    public static final DeferredHolder<MobEffect, net.ctd.ctdmod.cuisine.CleansingEffect> CLEANSING =
            DR.register("cleansing", net.ctd.ctdmod.cuisine.CleansingEffect::new);

    /** Comes back once from death, see {@code Longevity}. */
    public static final DeferredHolder<MobEffect, MobEffect> LONGEVITY = DR.register("longevity",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xFFC94A) {
            });

    /** What the Azure Dragon gives to who brings it an offering. */
    public static final DeferredHolder<MobEffect, net.ctd.ctdmod.season.beast.AzureBlessing> AZURE_BLESSING =
            DR.register("azure_blessing", net.ctd.ctdmod.season.beast.AzureBlessing::new);

    /** What the Vermilion Bird gives. */
    public static final DeferredHolder<MobEffect, net.ctd.ctdmod.season.beast.VermilionBlessing> VERMILION_BLESSING =
            DR.register("vermilion_blessing", net.ctd.ctdmod.season.beast.VermilionBlessing::new);

    /** What the White Tiger gives. */
    public static final DeferredHolder<MobEffect, net.ctd.ctdmod.season.beast.WhiteBlessing> WHITE_BLESSING =
            DR.register("white_blessing", net.ctd.ctdmod.season.beast.WhiteBlessing::new);

    /** What the Black Tortoise gives. */
    public static final DeferredHolder<MobEffect, net.ctd.ctdmod.season.beast.BlackBlessing> BLACK_BLESSING =
            DR.register("black_blessing", net.ctd.ctdmod.season.beast.BlackBlessing::new);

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

    /** Hits harder. */
    public static final DeferredHolder<MobEffect, MobEffect> MIGHT = percent("might", MobEffectCategory.BENEFICIAL, 0xE0523A, Attributes.ATTACK_DAMAGE, 1);

    /** Takes less damage, see {@code HardenedHandler}. */
    public static final DeferredHolder<MobEffect, MobEffect> HARDENED = DR.register("hardened",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xC9CED6) {
            });
    /** Held by the roots of a flame: cannot move by itself. */
    public static final DeferredHolder<MobEffect, Grip> ROOTED = DR.register("rooted", () -> new Grip("rooted", 0x59D66A));
    /** Armour that a flame opens. */
    public static final DeferredHolder<MobEffect, MobEffect> EXPOSED = percent("exposed", MobEffectCategory.HARMFUL, 0xFFD9E4, Attributes.ARMOR, -1);
    /** Stunned by a flame: cannot do anything. */
    public static final DeferredHolder<MobEffect, Grip> STUNNED = DR.register("stunned", () -> new Grip("stunned", 0x9FE4FF));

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
            MobEffectInstance current = entity.getEffect(effect);
            boolean isKnown = current != null && current.getAmplifier() == level - 1;
            boolean hasIcon = !effect.is(WEIGHED_DOWN.getKey()); // Always comes with the first one
            MobEffectInstance given = new MobEffectInstance(effect, ticks, level - 1, true, false, hasIcon);
            if (isKnown && !(entity instanceof Player)) {
                current.update(given); // Only lasts longer. The game would take it away and put it back
            } else if (!entity.getType().is(IGNORES_SPEED)) {
                entity.addEffect(given);
            } else if (current == null || current.getAmplifier() < level) {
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

    /** Strength (in %) stored in an effect's amplifier. */
    /** Every effect of the mod (for admin commands). */
    public static java.util.List<net.minecraft.core.Holder<MobEffect>> all() {
        return DR.getEntries().stream().<net.minecraft.core.Holder<MobEffect>>map(holder -> holder).toList();
    }

    public static int toAmplifier(float percent) {
        return Math.max(0, Math.round(percent) - 1);
    }

    public static float toPercent(int amplifier) {
        return amplifier + 1;
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
    }
}
