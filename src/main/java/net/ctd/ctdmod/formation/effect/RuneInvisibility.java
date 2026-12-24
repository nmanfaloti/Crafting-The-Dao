package net.ctd.ctdmod.formation.effect;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.Cooldowns;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** The invisibility given by the runes, which ends when the hidden one hurts someone. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class RuneInvisibility {
    private static final String NAME = "rune_invisibility";

    private RuneInvisibility() {
    }

    /** Does nothing to someone who is already hidden for longer, for example by a potion. */
    public static void hide(LivingEntity friend, int ticks) {
        MobEffectInstance current = friend.getEffect(MobEffects.INVISIBILITY);
        if (current != null && (current.isInfiniteDuration() || current.getDuration() >= ticks)) {
            return;
        }
        Cooldowns.end(friend, NAME);
        Cooldowns.start(friend, NAME, ticks);
        friend.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, ticks, 0, false, false, true));
    }

    @SubscribeEvent
    public static void onAttack(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != event.getEntity()
                && Cooldowns.end(attacker, NAME)) {
            attacker.removeEffect(MobEffects.INVISIBILITY);
        }
    }
}
