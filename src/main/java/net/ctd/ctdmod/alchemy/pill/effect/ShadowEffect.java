package net.ctd.ctdmod.alchemy.pill.effect;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

/** Mobs notice the bearer from less far (Shadow Pill; the pill also gives invisibility). */
@EventBusSubscriber(modid = CTDMod.MODID)
public class ShadowEffect extends MobEffect {
    public ShadowEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x3B3358);
    }

    @SubscribeEvent
    public static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
        MobEffectInstance shadow = event.getEntity().getEffect(CTDMobEffects.SHADOW);
        if (shadow != null) {
            float hidden = Math.min(0.9f, CTDMobEffects.toPercent(shadow.getAmplifier()) / 100f);
            event.modifyVisibility(1 - hidden);
        }
    }
}
