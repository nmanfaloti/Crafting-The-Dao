package net.ctd.ctdmod.alchemy.pill.effect;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/**
 * Immune to poison (Hundred Venoms Pill). Toxicity coming from outside (poisoned food, venomous
 * mobs...) also asks {@link #protects} before being added.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public class HundredVenomsEffect extends MobEffect {
    public HundredVenomsEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x4E9A3A);
    }

    public static boolean protects(LivingEntity entity) {
        return entity.hasEffect(CTDMobEffects.HUNDRED_VENOMS);
    }

    @Override
    public void onEffectStarted(LivingEntity entity, int amplifier) {
        entity.removeEffect(MobEffects.POISON);
    }

    @SubscribeEvent
    public static void onApplicable(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance().is(MobEffects.POISON) && protects(event.getEntity())) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }
}
