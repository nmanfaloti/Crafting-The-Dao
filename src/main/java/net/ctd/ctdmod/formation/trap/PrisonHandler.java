package net.ctd.ctdmod.formation.trap;

import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.fusion.FusionLink;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.ReapPrisonersEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** What the prisoners of a {@link PrisonEffect} cannot do. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class PrisonHandler {
    private PrisonHandler() {
    }

    /** Only the commands of the game take a prisoner out. */
    @SubscribeEvent
    public static void onTeleport(EntityTeleportEvent event) {
        if (event.getEntity().level().isClientSide() || !(event.getEntity() instanceof LivingEntity entity)) {
            return;
        }
        Optional<ActiveFormation> prison = Confinement.holding(entity);
        if (prison.isEmpty() || prison.get().shape().contains(event.getTarget())) {
            return;
        }
        if (event instanceof EntityTeleportEvent.TeleportCommand
                || event instanceof EntityTeleportEvent.SpreadPlayersCommand) {
            Prison.release(prison.get(), entity);
            return;
        }
        event.setCanceled(true);
        if (entity instanceof ServerPlayer player) {
            FormationRunner.tell(player, Component.translatable("message.ctdmod.formation.prison.held"));
        }
    }

    @SubscribeEvent
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (!event.getEntity().level().isClientSide() && Confinement.around(event.getEntity()).isPresent()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!dead.level().isClientSide()) {
            Confinement.holding(dead).ifPresent(prison -> {
                prison.runes().effects(ReapPrisonersEffect.class)
                        .forEach(applied -> applied.effect().onDeath(prison, applied.strength()));
                FusionLink.tell(prison, (power, level) -> power.onPrisonerDeath(level, dead));
                Prison.release(prison, dead);
            });
        }
    }

    @SubscribeEvent
    public static void onLeaving(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Confinement.holding(player).ifPresent(prison -> Prison.onLeaving(prison, player));
            if (player.hasData(CTDAttachments.CONFINEMENT)) {
                player.removeData(CTDAttachments.CONFINEMENT);
            }
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof LivingEntity attacker && !attacker.level().isClientSide()) {
            Confinement.holding(attacker).ifPresent(prison -> event.setAmount(event.getAmount()
                    * prison.runes().change(RuneValues.PRISONER_DAMAGE, 1, prison.efficiency())));
        }
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (!event.getEntity().level().isClientSide()) {
            Confinement.holding(event.getEntity()).ifPresent(prison -> event.setAmount(event.getAmount()
                    * prison.runes().change(RuneValues.PRISONER_HEALING, 1, prison.efficiency())));
        }
    }
}
