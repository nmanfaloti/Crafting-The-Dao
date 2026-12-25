package net.ctd.ctdmod.alchemy.flame;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.data.GainQi;
import net.ctd.ctdmod.meditation.MeditationServerHandler;
import net.ctd.ctdmod.minigame.MiniGameManager;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.FlameChargePayload;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Players attacking with their flame: they hold a key to gather it and release it to let it go around them. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class FlameCaster {
    /** Ticks to gather all the power the player can draw. */
    public static final int FULL_CHARGE = 30;
    /** Share of the power let go by a mere tap. */
    private static final float LEAST_CHARGE = 0.3f;
    /** Ticks of rest after an attack. */
    private static final int REST = 10;
    /** Farther than this, in blocks, nobody sees the flame being gathered. */
    private static final double VISIBLE = 48;

    /** Game time at which each player started to gather their flame. */
    private static final Map<UUID, Long> GATHERING = new HashMap<>();
    /** Game time until which each player rests. */
    private static final Map<UUID, Long> RESTING = new HashMap<>();

    private FlameCaster() {
    }

    public static void onKey(ServerPlayer player, boolean held) {
        if (held) {
            gather(player);
        } else {
            release(player);
        }
    }

    private static boolean isFree(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !Grip.isStunned(player) && !MeditationServerHandler.estEnMeditation(player)
                && MiniGameManager.sessionOf(player) == null;
    }

    private static void gather(ServerPlayer player) {
        long now = player.level().getGameTime();
        Optional<Holder.Reference<AlchemyFlame>> flame = PlayerFlame.of(player);
        if (!isFree(player) || now < RESTING.getOrDefault(player.getUUID(), 0L) || flame.flatMap(FlameCaster::attack).isEmpty()) {
            return;
        }
        Optional<Component> refusal = PlayerFlame.refusal(player, flame.get().value());
        if (refusal.isPresent()) {
            player.displayClientMessage(refusal.get(), true);
            return;
        }
        GATHERING.put(player.getUUID(), now);
        show(player, flame.get(), FlameMastery.of(player, flame.get().value()));
        player.level().playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.4f, 0.6f);
    }

    private static void release(ServerPlayer player) {
        Long start = GATHERING.remove(player.getUUID());
        Optional<Holder.Reference<AlchemyFlame>> flame = PlayerFlame.of(player);
        if (start == null || flame.isEmpty()) {
            return;
        }
        show(player, flame.get(), 0);
        long now = player.level().getGameTime();
        Optional<FlameAttack> attack = attack(flame.get());
        if (attack.isPresent() && isFree(player)) {
            float power = pay(player, attack.get(), FlameMastery.of(player, flame.get().value()) * charge(now - start));
            if (power > 0) {
                RESTING.put(player.getUUID(), now + REST);
                attack.get().launch(player, flame.get(), power);
                player.level().playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8f, Mth.lerp(power, 1.4f, 0.8f));
            }
        }
    }

    private static Optional<FlameAttack> attack(Holder<AlchemyFlame> flame) {
        return flame.value().carried().flatMap(AlchemyFlame.Carried::attack);
    }

    /** Share of the power gathered after this many ticks. */
    static float charge(long ticks) {
        return Mth.clampedLerp(LEAST_CHARGE, 1, (float) ticks / FULL_CHARGE);
    }

    /**
     * Takes the Qi of an attack.
     *
     * @return the power the player could pay for
     */
    private static float pay(ServerPlayer player, FlameAttack attack, float power) {
        CultivationData cultivation = player.getData(CTDAttachments.CULTIVATION);
        float cost = GainQi.pourDuree(cultivation, attack.meditationCost() * power);
        float paid = Math.min(cost, cultivation.qi());
        CultivationUtil.modifyQi(player, -paid);
        return cost > 0 ? power * paid / cost : power;
    }

    private static void show(ServerPlayer player, Holder.Reference<AlchemyFlame> flame, float power) {
        CTDNetworking.sendNear(player.serverLevel(), player.position(), VISIBLE,
                new FlameChargePayload(player.getId(), flame.key().location(), power, FlameMastery.growth(player, flame.value())));
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        GATHERING.remove(event.getEntity().getUUID());
        RESTING.remove(event.getEntity().getUUID());
    }
}
