package net.ctd.ctdmod.alchemy.alchemist;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.network.SyncAlchemistPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Reads (on both sides) and changes (on the server) the {@link Alchemist} of a player. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class Alchemists {
    private Alchemists() {
    }

    /** On the client, only the local player's is known. */
    public static Alchemist of(Player player) {
        return player.getData(CTDAttachments.ALCHEMIST);
    }

    public static void set(ServerPlayer player, Alchemist alchemist) {
        if (!alchemist.equals(of(player))) {
            player.setData(CTDAttachments.ALCHEMIST, alchemist);
            sync(player);
        }
    }

    /** @return whether the recipe is new to them */
    public static boolean learn(ServerPlayer player, ResourceLocation recipe) {
        Alchemist alchemist = of(player);
        if (alchemist.knows(recipe)) {
            return false;
        }
        set(player, alchemist.with(recipe));
        return true;
    }

    /**
     * Rewards a refining, and celebrates the levels it brings. Cultivation helps a little.
     *
     * @param grade of the pill, 0 for a failure
     * @param flame how much more the flame teaches (1 = no more)
     * @return the experience gained, 0 at the last level
     */
    public static int reward(ServerPlayer player, int rank, int grade, float flame) {
        if (of(player).level() >= Alchemist.MAX_LEVEL) {
            return 0;
        }
        int realm = CultivationTier.getTierIndexFromSublevel(player.getData(CTDAttachments.CULTIVATION).level());
        int xp = Math.round(AlchemistSettings.xpOf(rank, grade) * (1 + (realm - 1) * AlchemistSettings.REALM_BONUS) * flame);
        gain(player, xp);
        return xp;
    }

    /** Gives raw experience, and celebrates the levels it brings. */
    public static void gain(ServerPlayer player, int xp) {
        Alchemist before = of(player);
        Alchemist after = before.gain(xp);
        set(player, after);
        if (after.level() > before.level()) {
            celebrate(player, before, after);
        }
    }

    /** Tells the new level and what it unlocks. */
    private static void celebrate(ServerPlayer player, Alchemist before, Alchemist after) {
        player.sendSystemMessage(Component.translatable("alchemy.ctdmod.level_up", after.level()).withStyle(ChatFormatting.GOLD));
        if (after.maxRank() > before.maxRank()) {
            player.sendSystemMessage(Component.translatable("alchemy.ctdmod.level_up.rank", after.maxRank()).withStyle(ChatFormatting.AQUA));
        }
        if (after.maxPills() > before.maxPills()) {
            player.sendSystemMessage(Component.translatable("alchemy.ctdmod.level_up.pills", after.maxPills()).withStyle(ChatFormatting.AQUA));
        }
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 0.8f);
        player.playNotifySound(SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.8f, 1.2f);
    }

    private static void sync(ServerPlayer player) {
        if (player.connection != null && player.connection.hasChannel(SyncAlchemistPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, new SyncAlchemistPayload(of(player)));
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        syncTo(event);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        syncTo(event);
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        syncTo(event);
    }

    /** The client's player is a new one each time, without the data. */
    private static void syncTo(PlayerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }
}
