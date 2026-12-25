package net.ctd.ctdmod.alchemy.flame;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Whoever is stunned cannot strike, use anything or break blocks; {@link FlameCaster} refuses their flame. */
@EventBusSubscriber(modid = CTDMod.MODID)
final class StunHandler {
    private StunHandler() {
    }

    private static void refuse(LivingEntity entity, ICancellableEvent event) {
        if (Grip.isStunned(entity)) {
            event.setCanceled(true);
        }
    }

    /** Blows of its own hands; what it had already thrown goes on. */
    @SubscribeEvent
    static void onBlow(LivingIncomingDamageEvent event) {
        if (event.getSource().getDirectEntity() instanceof LivingEntity attacker) {
            refuse(attacker, event);
        }
    }

    @SubscribeEvent
    static void onUse(LivingEntityUseItemEvent.Start event) {
        refuse(event.getEntity(), event);
    }

    /** What it was eating, drawing or raising. */
    @SubscribeEvent
    static void onStunned(MobEffectEvent.Added event) {
        if (event.getEffectInstance().is(CTDMobEffects.STUNNED)) {
            event.getEntity().stopUsingItem();
        }
    }

    @SubscribeEvent
    static void onItem(PlayerInteractEvent.RightClickItem event) {
        refuse(event.getEntity(), event);
    }

    @SubscribeEvent
    static void onBlock(PlayerInteractEvent.RightClickBlock event) {
        refuse(event.getEntity(), event);
    }

    @SubscribeEvent
    static void onEntity(PlayerInteractEvent.EntityInteract event) {
        refuse(event.getEntity(), event);
    }

    @SubscribeEvent
    static void onPart(PlayerInteractEvent.EntityInteractSpecific event) {
        refuse(event.getEntity(), event);
    }

    @SubscribeEvent
    static void onBreak(PlayerInteractEvent.LeftClickBlock event) {
        refuse(event.getEntity(), event);
    }
}
