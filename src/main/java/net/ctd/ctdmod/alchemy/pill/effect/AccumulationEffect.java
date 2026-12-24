package net.ctd.ctdmod.alchemy.pill.effect;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.meditation.MeditationGainEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Meditation gathers more Qi (Accumulation Pill). */
@EventBusSubscriber(modid = CTDMod.MODID)
public class AccumulationEffect extends MobEffect {
    public AccumulationEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x7FD7FF);
    }

    @SubscribeEvent
    public static void onMeditationGain(MeditationGainEvent event) {
        MobEffectInstance accumulation = event.getPlayer().getEffect(CTDMobEffects.ACCUMULATION);
        if (accumulation != null) {
            event.multiply(1 + CTDMobEffects.toPercent(accumulation.getAmplifier()) / 100f);
        }
    }
}
