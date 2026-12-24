package net.ctd.ctdmod.formation.effect;

import java.util.Optional;
import java.util.UUID;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.QiPrice;
import net.ctd.ctdmod.formation.rune.effect.RebirthEffect;
import net.ctd.ctdmod.formation.rune.effect.SavePetsEffect;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * Applies {@link PhoenixNirvanaEffect} to dying players, and to their pets with some runes. Only the strongest
 * formation is used.
 */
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
        LivingEntity dying = event.getEntity();
        if (dying.level().isClientSide() || !(dying instanceof Player) && !(dying instanceof OwnableEntity)
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        FormationManager.strongestAt(dying.level(), dying.position(), formation -> powerOn(formation, dying))
                .ifPresent(formation -> {
                    event.setCanceled(true);
                    save(formation, dying);
                });
    }

    private static Rebirth rebirthOf(LivingEntity entity) {
        return entity.getExistingData(CTDAttachments.REBIRTH).orElse(Rebirth.NONE);
    }

    private static double powerOn(ActiveFormation formation, LivingEntity dying) {
        return formation.formation().effect() instanceof PhoenixNirvanaEffect effect
                && FormationFriends.isFriend(formation, dying)
                && (dying instanceof Player || formation.runes().effects(SavePetsEffect.class).findAny().isPresent())
                && priceOf(formation, effect, dying).filter(QiPrice::isPayable).isPresent()
                ? effect.healthOf(formation) : 0;
    }

    /** The saved player pays, or the owner of the pet. Empty if this one is away. */
    private static Optional<QiPrice> priceOf(ActiveFormation formation, PhoenixNirvanaEffect effect,
            LivingEntity dying) {
        UUID payer = dying instanceof OwnableEntity pet ? pet.getOwnerUUID() : dying.getUUID();
        return Optional.ofNullable(payer).map(dying.getServer().getPlayerList()::getPlayer)
                .map(player -> QiPrice.of(formation, player, effect.qiCost()));
    }

    private static void save(ActiveFormation formation, LivingEntity saved) {
        PhoenixNirvanaEffect effect = (PhoenixNirvanaEffect) formation.formation().effect();
        priceOf(formation, effect, saved).ifPresent(QiPrice::pay);
        saved.setHealth(Math.max(1, saved.getMaxHealth() * effect.healthOf(formation)));
        saved.clearFire();
        saved.setData(CTDAttachments.REBIRTH, effect.rebirthAt(formation, Rebirth.timeOf(saved)));
        tell(saved);
        ServerLevel level = (ServerLevel) saved.level();
        level.sendParticles(ParticleTypes.FLAME, saved.getX(), saved.getY() + 1, saved.getZ(), PARTICLES, SPREAD,
                1, SPREAD, PARTICLE_SPEED);
        level.playSound(null, saved.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1f, 1f);

        formation.runes().effects(RebirthEffect.class).forEach(applied -> applied.effect()
                .onRebirth(formation, saved, applied.strength() * formation.efficiency()));
        formation.onUsed();
        if (level.getRandom().nextFloat() < PhoenixNirvanaEffect.cornerChance(formation)) {
            formation.deactivate();
        } else {
            formation.shatter();
        }
    }

    /** Tells the player who was saved, or whose pet was. */
    private static void tell(LivingEntity saved) {
        if (saved instanceof ServerPlayer player) {
            FormationRunner.tell(player, Component.translatable("message.ctdmod.formation.reborn"));
        } else if (saved instanceof OwnableEntity pet && pet.getOwner() instanceof ServerPlayer owner) {
            FormationRunner.tell(owner,
                    Component.translatable("message.ctdmod.formation.pet_reborn", saved.getDisplayName()));
        }
    }

    @SubscribeEvent
    public static void onInvulnerabilityCheck(EntityInvulnerabilityCheckEvent event) {
        if (event.getEntity() instanceof LivingEntity entity && !entity.level().isClientSide()
                && Rebirth.timeOf(entity) < rebirthOf(entity).protectedUntil()
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setInvulnerable(true);
        }
    }
}
