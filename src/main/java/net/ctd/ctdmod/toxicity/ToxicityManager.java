package net.ctd.ctdmod.toxicity;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.data.GainQi;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.meditation.MeditationGainEvent;
import net.ctd.ctdmod.meditation.MeditationServerHandler;
import net.ctd.ctdmod.network.SyncToxicityPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Pill toxicity: what raises and lowers it, and what it does to the player (see
 * {@link ToxicitySettings}). Server side; the client is told the value for the HUD.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class ToxicityManager {
    private static final float TICKS_PER_MINUTE = 1200f;

    private ToxicityManager() {
    }

    public static Toxicity get(ServerPlayer player) {
        return player.getData(CTDAttachments.TOXICITY);
    }

    /** Adds (or, negative, removes) toxicity, and applies the Qi deviation when it reaches the max. */
    public static void add(ServerPlayer player, float amount) {
        Toxicity before = get(player);
        float value = Mth.clamp(before.value() + amount, 0f, ToxicitySettings.MAX);
        boolean deviated = before.deviated();
        if (!deviated && value >= ToxicitySettings.MAX) {
            deviated = true;
            deviate(player);
        } else if (deviated && value < ToxicitySettings.DEVIATION_END) {
            deviated = false;
            player.displayClientMessage(Component.translatable("message.ctdmod.toxicity.settled"), true);
        }
        set(player, new Toxicity(value, deviated));
    }

    public static void set(ServerPlayer player, Toxicity toxicity) {
        Toxicity before = get(player);
        player.setData(CTDAttachments.TOXICITY, toxicity);
        // The HUD only needs whole points
        if ((int) before.value() != (int) toxicity.value() || before.deviated() != toxicity.deviated()) {
            sync(player);
        }
    }

    public static void sync(ServerPlayer player) {
        if (player.connection != null && player.connection.hasChannel(SyncToxicityPayload.TYPE)) {
            Toxicity toxicity = get(player);
            PacketDistributor.sendToPlayer(player, new SyncToxicityPayload(toxicity.value(), toxicity.deviated()));
        }
    }

    private static void deviate(ServerPlayer player) {
        CultivationData cultivation = player.getData(CTDAttachments.CULTIVATION);
        CultivationUtil.modifyQi(player, -cultivation.maxQi() * ToxicitySettings.DEVIATION_QI_LOSS);
        player.displayClientMessage(Component.translatable("message.ctdmod.toxicity.deviation"), false);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }
        Toxicity toxicity = get(player);
        if (toxicity.value() <= 0f) {
            return;
        }
        float perMinute = MeditationServerHandler.estEnMeditation(player)
                ? ToxicitySettings.MEDITATION_DECAY_PER_MINUTE
                : ToxicitySettings.DECAY_PER_MINUTE;
        add(player, -perMinute / TICKS_PER_MINUTE);

        if (toxicity.deviated() && toxicity.value() >= ToxicitySettings.SLOWER_MEDITATION
                && player.tickCount % ToxicitySettings.DEVIATION_DAMAGE_INTERVAL == 0) {
            player.hurt(player.damageSources().magic(), ToxicitySettings.DEVIATION_DAMAGE);
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, ToxicitySettings.DEVIATION_NAUSEA_TICKS));
        }
    }

    @SubscribeEvent
    public static void onMeditationGain(MeditationGainEvent event) {
        if (get(event.getPlayer()).slowsMeditation()) {
            event.multiply(0.5f);
        }
        if (event.getPlayer().level().getBiome(event.getPlayer().blockPosition()).is(GainQi.BIOMES_CORROMPUS)) {
            add(event.getPlayer(), CultivationSettings.CORRUPTED_BIOME_TOXICITY);
        }
    }

    /** Sleeping through the night washes some toxicity away. Not told by the light: the game wakes players before it is day again. */
    @SubscribeEvent
    public static void onNightSlept(SleepFinishedTimeEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            level.players().stream().filter(ServerPlayer::isSleeping).forEach(player -> add(player, -ToxicitySettings.SLEEP_DECAY));
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }
}
