package net.ctd.ctdmod.alchemy.alchemist;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.network.SyncAlchemistPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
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
