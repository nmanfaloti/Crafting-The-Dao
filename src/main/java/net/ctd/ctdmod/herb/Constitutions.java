package net.ctd.ctdmod.herb;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.Stuns;
import net.ctd.ctdmod.core.definition.CTDParticles;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.tribulation.EpreuveTribulation;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/** The {@link Constitution}s of players and what they do. A player can have them all, and keeps them after death. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class Constitutions {
    /** Effects that have no hold on a Pure Heart. */
    private static final TagKey<MobEffect> REFUSED_BY_PURE_HEART = TagKey.create(Registries.MOB_EFFECT,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "refused_by_pure_heart"));

    private Constitutions() {
    }

    /** On both sides, for the local player on the client. */
    public static Set<Constitution> of(Player player) {
        List<Constitution> known = player.getExistingData(CTDAttachments.CONSTITUTIONS).orElse(List.of());
        return known.isEmpty() ? Set.of() : EnumSet.copyOf(known);
    }

    public static boolean has(Player player, Constitution constitution) {
        return player.getExistingData(CTDAttachments.CONSTITUTIONS).filter(known -> known.contains(constitution)).isPresent();
    }

    public static void give(ServerPlayer player, Constitution constitution) {
        if (has(player, constitution)) {
            return;
        }
        List<Constitution> known = new ArrayList<>(of(player));
        known.add(constitution);
        player.setData(CTDAttachments.CONSTITUTIONS, List.copyOf(known));
        if (constitution == Constitution.PURE_HEART) {
            List.copyOf(player.getActiveEffects()).stream().filter(Constitutions::isRefusedByPureHeart)
                    .forEach(effect -> player.removeEffect(effect.getEffect()));
        }
    }

    public static void clear(ServerPlayer player) {
        player.setData(CTDAttachments.CONSTITUTIONS, List.of());
    }

    /** Gives it, for everyone to see. */
    static void awaken(ServerPlayer player, Constitution constitution) {
        give(player, constitution);
        player.sendSystemMessage(Component.translatable("message.ctdmod.herb.awakened",
                constitution.displayName().copy().withColor(constitution.color())));
        player.sendSystemMessage(constitution.description());
        player.serverLevel().sendParticles(CTDParticles.QI_GLINT.get(), player.getX(), player.getY(0.5), player.getZ(), 60, 0.4, 0.7, 0.4, 0.08);
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 0.7f);
    }

    /** What is left of the toxicity a player should receive. */
    public static float toxicityFactor(Player player) {
        return has(player, Constitution.PURE_HEART) ? HerbSettings.PURE_HEART_TOXICITY : 1;
    }

    private static boolean isRefusedByPureHeart(MobEffectInstance effect) {
        return effect.getEffect().is(REFUSED_BY_PURE_HEART);
    }

    /** The Heavens judge everyone: their lightning is not refused. */
    private static boolean isRefusedLightning(DamageSource source) {
        return source.is(DamageTypeTags.IS_LIGHTNING) && !source.is(EpreuveTribulation.DEGATS);
    }

    /** Neither the fire nor the changes that come with a bolt. */
    @SubscribeEvent
    public static void onStruck(EntityStruckByLightningEvent event) {
        if (event.getEntity() instanceof Player player && has(player, Constitution.LIGHTNING)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (isRefusedLightning(event.getSource()) && has(player, Constitution.LIGHTNING)) {
            event.setCanceled(true);
        } else if (!event.getSource().is(DamageTypeTags.BYPASSES_ARMOR) && has(player, Constitution.INDESTRUCTIBLE)) {
            event.setAmount(event.getAmount() * HerbSettings.PHYSICAL_DAMAGE);
        }
    }

    /** Only blows given by the player's own hand stun, not what they throw nor their techniques. */
    @SubscribeEvent
    public static void onBlow(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0 && event.getSource().getDirectEntity() instanceof ServerPlayer player
                && event.getEntity() != player && has(player, Constitution.LIGHTNING)
                && player.getRandom().nextFloat() < HerbSettings.STUN_CHANCE) {
            Stuns.stun(event.getEntity(), HerbSettings.STUN_TICKS);
        }
    }

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        if (event.getEntity() instanceof Player player && isRefusedByPureHeart(event.getEffectInstance())
                && has(player, Constitution.PURE_HEART)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }
}
