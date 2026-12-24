package net.ctd.ctdmod.formation.effect;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.rune.effect.RebirthEffect;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Applies {@link PhoenixNirvanaEffect} to dying players. Only the strongest formation is used. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class PhoenixNirvanaHandler {
    private static final int PARTICLES = 80;
    private static final double SPREAD = 0.5;
    private static final double PARTICLE_SPEED = 0.15;

    private PhoenixNirvanaHandler() {
    }

    /** Before those who act on a death, as there is none. A totem in hand was already used. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || Rebirth.timeOf(player) < player.getData(CTDAttachments.REBIRTH).readyTime()) {
            return;
        }
        FormationManager.strongestAt(player.level(), player.position(), formation -> powerOn(formation, player))
                .ifPresent(formation -> {
                    event.setCanceled(true);
                    save(formation, player);
                });
    }

    private static double powerOn(ActiveFormation formation, ServerPlayer player) {
        return formation.formation().effect() instanceof PhoenixNirvanaEffect effect
                && FormationFriends.isFriend(formation, player) ? effect.healthOf(formation) : 0;
    }

    private static void save(ActiveFormation formation, ServerPlayer player) {
        PhoenixNirvanaEffect effect = (PhoenixNirvanaEffect) formation.formation().effect();
        player.setHealth(Math.max(1, player.getMaxHealth() * effect.healthOf(formation)));
        player.clearFire();
        player.setData(CTDAttachments.REBIRTH, effect.rebirthAt(formation, Rebirth.timeOf(player)));
        FormationRunner.tell(player, Component.translatable("message.ctdmod.formation.reborn"));
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1, player.getZ(), PARTICLES, SPREAD,
                1, SPREAD, PARTICLE_SPEED);
        level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1f, 1f);

        formation.runes().effects(RebirthEffect.class).forEach(applied -> applied.effect()
                .onRebirth(formation, player, applied.strength() * formation.efficiency()));
        formation.onUsed();
        if (level.getRandom().nextFloat() < PhoenixNirvanaEffect.cornerChance(formation)) {
            formation.deactivate();
        } else {
            formation.shatter();
        }
    }

    @SubscribeEvent
    public static void onInvulnerabilityCheck(EntityInvulnerabilityCheckEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.hasData(CTDAttachments.REBIRTH)
                && Rebirth.timeOf(player) < player.getData(CTDAttachments.REBIRTH).protectedUntil()
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setInvulnerable(true);
        }
    }
}
