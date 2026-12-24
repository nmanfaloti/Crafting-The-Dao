package net.ctd.ctdmod.formation.effect;

import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.meditation.MeditationGainEvent;
import net.ctd.ctdmod.meditation.MeditationServerHandler;
import net.ctd.ctdmod.mixin.MobEffectInstanceAccessor;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Applies {@link SereneHeartEffect} to players. Overlapping zones do not add up: the best one counts. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class SereneHeartHandler {
    private static final TagKey<MobEffect> SHORTENED = TagKey.create(Registries.MOB_EFFECT,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "shortened_by_serenity"));

    /**
     * Effects lose some ticks each time this many have passed: as many without runes, so they last half as long. It
     * has no common factor with the moments when poison and wither hurt: they also hurt half as much.
     */
    private static final int SHORTENING_TICKS = 7;

    private SereneHeartHandler() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        boolean isMeditating = MeditationServerHandler.estEnMeditation(player);
        if (!isMeditating && !player.hasData(CTDAttachments.SERENITY)) {
            return;
        }
        ActiveFormation formation = formationAt(player).orElse(null);
        if (formation == null) {
            player.removeData(CTDAttachments.SERENITY);
            return;
        }
        SereneHeartEffect effect = (SereneHeartEffect) formation.formation().effect();
        Serenity serenity = player.getData(CTDAttachments.SERENITY);
        if (serenity.tick(formation, effect, player.position(), isMeditating)) {
            FormationRunner.tell(player, Component.translatable("message.ctdmod.formation.serenity",
                    Math.round(serenity.bonus() * 100)));
        }
        if (isMeditating) {
            player.getFoodData().setExhaustion(0);
            if (player.level().getGameTime() % SHORTENING_TICKS == 0) {
                shortenEffects(player, Math.round(
                        SHORTENING_TICKS * (SereneHeartEffect.cleansingSpeed(formation) - 1)));
            }
        }
    }

    private static void shortenEffects(ServerPlayer player, int lostTicks) {
        for (MobEffectInstance instance : player.getActiveEffects()) {
            if (instance.getEffect().is(SHORTENED) && !instance.isInfiniteDuration()) {
                for (MobEffectInstance one = instance; one != null; one = accessor(one).ctdmod$hiddenEffect()) {
                    accessor(one).ctdmod$setDuration(
                            one.mapDuration(ticks -> Math.max(1, ticks - lostTicks)));
                }
                player.connection.send(new ClientboundUpdateMobEffectPacket(player.getId(), instance, false));
            }
        }
    }

    private static MobEffectInstanceAccessor accessor(MobEffectInstance instance) {
        return (MobEffectInstanceAccessor) instance;
    }

    /** After the other formations, to keep all of them under the limit. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onMeditationQiGain(MeditationGainEvent event) {
        Player player = event.getPlayer();
        if (!player.hasData(CTDAttachments.SERENITY)) {
            return;
        }
        formationAt(player).ifPresent(formation -> {
            SereneHeartEffect effect = (SereneHeartEffect) formation.formation().effect();
            float bonus = effect.bonusOf(formation, player, player.getData(CTDAttachments.SERENITY).bonus());
            event.multiply(1 + bonus * formation.efficiency(), effect.maxMultiplier());
            formation.onUsed();
        });
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            attacker.getExistingData(CTDAttachments.SERENITY).ifPresent(Serenity::onAttack);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && MeditationServerHandler.estEnMeditation(player)
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            formationAt(player).ifPresent(formation -> event.setAmount(
                    event.getAmount() * SereneHeartEffect.damageFactor(formation)));
        }
    }

    private static Optional<ActiveFormation> formationAt(Player player) {
        return FormationManager.strongestAt(player.level(), player.position(),
                formation -> formation.formation().effect() instanceof SereneHeartEffect effect
                        ? effect.maxBonusOf(formation) * formation.efficiency() : 0);
    }
}
