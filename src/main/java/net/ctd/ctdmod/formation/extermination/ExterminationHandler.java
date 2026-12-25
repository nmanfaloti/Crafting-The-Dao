package net.ctd.ctdmod.formation.extermination;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationRunner;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** What the swords of an {@link ExterminationEffect} change in what happens to the enemies. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class ExterminationHandler {
    private ExterminationHandler() {
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity enemy = event.getEntity();
        if (enemy.level().isClientSide() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        ExterminationEffect.over(enemy, SwordGate.PIERCING).ifPresent(formation -> {
            float ignored = effectOf(formation).armorPiercingOf(formation);
            event.addReductionModifier(DamageContainer.Reduction.ARMOR,
                    (container, reduction) -> reduction * (1 - ignored));
        });
        ExterminationEffect.over(enemy, SwordGate.EXECUTING)
                .filter(formation -> enemy.getHealth() / enemy.getMaxHealth()
                        < effectOf(formation).executionThresholdOf(formation))
                .ifPresent(formation -> event.setAmount(event.getAmount() * effectOf(formation).executionFactor()));
    }

    private static ExterminationEffect effectOf(ActiveFormation formation) {
        return (ExterminationEffect) formation.formation().effect();
    }

    /** Only the commands of the game go through. */
    @SubscribeEvent
    public static void onTeleport(EntityTeleportEvent event) {
        if (!(event instanceof EntityTeleportEvent.TeleportCommand)
                && !(event instanceof EntityTeleportEvent.SpreadPlayersCommand) && isTrapped(event.getEntity())) {
            event.setCanceled(true);
            if (event.getEntity() instanceof ServerPlayer player) {
                FormationRunner.tell(player, refusal());
            }
        }
    }

    @SubscribeEvent
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (isTrapped(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /** Whether a sword keeps an entity, or one it carries, from teleporting. */
    public static boolean isTrapped(Entity traveler) {
        return !traveler.level().isClientSide() && traveler.getSelfAndPassengers()
                .anyMatch(entity -> entity instanceof LivingEntity living
                        && ExterminationEffect.over(living, SwordGate.TRAPPING).isPresent());
    }

    public static Component refusal() {
        return Component.translatable("message.ctdmod.formation.extermination.trapped");
    }
}
