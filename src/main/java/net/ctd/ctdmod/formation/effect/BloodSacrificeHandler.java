package net.ctd.ctdmod.formation.effect;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.QiOnKillEffect;
import net.ctd.ctdmod.formation.rune.effect.StrikeOnHitEffect;
import net.ctd.ctdmod.formation.rune.effect.VanishEffect;
import net.ctd.ctdmod.meditation.MeditationQiGainEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Gives the owner of a {@link BloodSacrificeEffect} what they pay for. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class BloodSacrificeHandler {
    private BloodSacrificeHandler() {
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer attacker && attacker != event.getEntity()) {
            BloodSacrificeEffect.of(attacker).ifPresent(formation -> strengthen(event, formation));
        }
        if (event.getEntity() instanceof ServerPlayer owner
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            BloodSacrificeEffect.of(owner).ifPresent(formation -> event.setAmount(
                    event.getAmount() * formation.runes().change(RuneValues.DAMAGE_TAKEN, 1, 1)));
        }
    }

    private static void strengthen(LivingIncomingDamageEvent event, ActiveFormation formation) {
        BloodSacrificeEffect effect = (BloodSacrificeEffect) formation.formation().effect();
        event.setAmount(event.getAmount() * (1 + effect.damageBonusOf(formation)));
        float ignored = formation.runes().change(RuneValues.ARMOR_PIERCING, 0, 1);
        if (ignored > 0) {
            event.addReductionModifier(DamageContainer.Reduction.ARMOR,
                    (container, reduction) -> reduction * (1 - ignored));
        }
    }

    /** Next to the Serene Heart, after the formations without a limit. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onMeditationQiGain(MeditationQiGainEvent event) {
        BloodSacrificeEffect.of(event.getEntity()).ifPresent(formation -> {
            BloodSacrificeEffect effect = (BloodSacrificeEffect) formation.formation().effect();
            event.multiply(1 + effect.qiBonusOf(formation), effect.maxQiMultiplier());
        });
    }

    /** Whoever killed the enemy. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide()) {
            return;
        }
        for (ActiveFormation formation : FormationManager.at(dead.level(), dead.position())) {
            if (formation.formation().effect() instanceof BloodSacrificeEffect effect
                    && FormationFriends.isEnemyEvenDead(formation, dead)) {
                formation.onlineOwner().filter(owner -> BloodSacrificeEffect.of(owner)
                                .filter(feeding -> feeding == formation).isPresent())
                        .ifPresent(owner -> reward(formation, effect, owner));
            }
        }
    }

    private static void reward(ActiveFormation formation, BloodSacrificeEffect effect, ServerPlayer owner) {
        owner.heal(effect.killHealthOf(formation));
        VanishEffect.apply(formation, VanishEffect.Occasion.KILL, owner);
        float share = (float) formation.runes().effects(QiOnKillEffect.class)
                .mapToDouble(applied -> applied.effect().share() * applied.strength()).sum() * formation.efficiency();
        if (share > 0) {
            CultivationUtil.modifyQi(owner, owner.getData(CTDAttachments.CULTIVATION).maxQi() * share);
        }
    }

    /** The hits of the owner may bring a lightning. */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        LivingEntity enemy = event.getEntity();
        if (event.getSource().getEntity() instanceof ServerPlayer owner && owner != enemy && enemy.isAlive()) {
            BloodSacrificeEffect.of(owner).filter(formation -> FormationFriends.isEnemy(formation, enemy))
                    .ifPresent(formation -> formation.runes().effects(StrikeOnHitEffect.class)
                            .filter(applied -> Cooldowns.start(formation, owner, "strike_on_hit",
                                    CTDMobEffects.ticks(applied.effect().seconds())))
                            .forEach(applied -> FormationBolt.strike(formation, enemy,
                                    applied.effect().damage() * applied.strength())));
        }
    }
}
