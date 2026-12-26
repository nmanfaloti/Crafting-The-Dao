package net.ctd.ctdmod.formation.effect;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Applies {@link CTDMobEffects#HARDENED}. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class HardenedHandler {
    private HardenedHandler() {
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        MobEffectInstance hardened = event.getEntity().getEffect(CTDMobEffects.HARDENED);
        if (hardened != null && !event.getSource().is(DamageTypeTags.BYPASSES_EFFECTS)) {
            event.setAmount(event.getAmount() * (1 - CTDMobEffects.shareOf(hardened)));
        }
    }
}
