package net.ctd.ctdmod.combat.style;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.network.SyncCombatStylesPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The {@link PlayerStyles} of each player, which their own client knows too. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class StyleKnowledge {
    private StyleKnowledge() {
    }

    public static PlayerStyles of(Player player) {
        return player.getData(CTDAttachments.COMBAT_STYLES);
    }

    public static void set(ServerPlayer player, PlayerStyles styles) {
        if (!styles.equals(of(player))) {
            player.setData(CTDAttachments.COMBAT_STYLES, styles);
            sync(player);
        }
    }

    // the client's player is a new one each time, without the data

    private static void sync(Player player) {
        if (player instanceof ServerPlayer receiver && receiver.connection != null && receiver.connection.hasChannel(SyncCombatStylesPayload.TYPE)) {
            PacketDistributor.sendToPlayer(receiver, new SyncCombatStylesPayload(of(receiver)));
        }
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        sync(event.getEntity());
    }

    @SubscribeEvent
    static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        sync(event.getEntity());
    }

    @SubscribeEvent
    static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        sync(event.getEntity());
    }
}
