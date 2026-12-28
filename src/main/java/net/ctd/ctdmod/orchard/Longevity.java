package net.ctd.ctdmod.orchard;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.herb.HerbEffects;
import net.ctd.ctdmod.network.HerbEffectPayload.Kind;
import net.ctd.ctdmod.tribulation.EpreuveTribulation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Whoever ate a peach of immortality comes back once from death, but not from the judgement of the Heavens. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class Longevity {
    private Longevity() {
    }

    private static boolean isFinal(DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(EpreuveTribulation.DEGATS);
    }

    /** After all else that saves: it would be a waste. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dying = event.getEntity();
        if (dying.level().isClientSide() || !dying.hasEffect(CTDMobEffects.LONGEVITY) || isFinal(event.getSource())) {
            return;
        }
        event.setCanceled(true);
        dying.removeEffect(CTDMobEffects.LONGEVITY);
        dying.setHealth(Math.max(1, dying.getMaxHealth() * OrchardSettings.SAVED));
        dying.clearFire();
        dying.level().playSound(null, dying.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8f, 1.2f);
        HerbEffects.show(Kind.AWAKENED, dying, PeachSaplingBlock.PINK);
    }
}
