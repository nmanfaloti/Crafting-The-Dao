package net.ctd.ctdmod.core.definition;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.pill.effect.AccumulationEffect;
import net.ctd.ctdmod.alchemy.pill.effect.HundredVenomsEffect;
import net.ctd.ctdmod.alchemy.pill.effect.MendingEffect;
import net.ctd.ctdmod.alchemy.pill.effect.ShadowEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Status effects given by pills. Their strength is stored in the amplifier as a percentage
 * ({@code amplifier + 1} = strength in %), so that a grade or a toxicity penalty is kept exactly.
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

    private CTDMobEffects() {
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
