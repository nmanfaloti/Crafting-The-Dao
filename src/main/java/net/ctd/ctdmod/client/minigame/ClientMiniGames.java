package net.ctd.ctdmod.client.minigame;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.ctd.ctdmod.network.MiniGameInputPayload;
import net.ctd.ctdmod.network.MiniGameStatePayload;
import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Client side of the mini-games: opens, updates and closes their screens from the server's states, and draws the
 * current one over the world while it is played there (see {@link MiniGameScreen#isPlayedInWorld}).
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class ClientMiniGames {
    /** The game being played, whether its screen is open or stepped aside. */
    @Nullable
    private static MiniGameScreen<Object> current;
    /** Session the player just closed: its late states must not reopen the screen. */
    private static int closedSessionId = -1;

    private ClientMiniGames() {
    }

    static void markClosed(int sessionId) {
        closedSessionId = sessionId;
        if (current != null && current.sessionId() == sessionId) {
            current = null;
        }
    }

    @SuppressWarnings("unchecked")
    public static void onState(MiniGameStatePayload payload) {
        boolean known = current != null && current.sessionId() == payload.sessionId();
        if (payload.isEnded()) {
            if (known) {
                MiniGameScreen<Object> ending = current;
                current = null;
                ending.onEnded(payload.reason());
            }
            return;
        }
        if (known) {
            current.acceptState(payload.state());
        } else {
            if (payload.sessionId() == closedSessionId) {
                return; // Late state of a game the player closed
            }
            MiniGameScreen<?> screen = MiniGameScreens.create(payload.gameType(), payload.sessionId(), payload.state());
            if (screen == null) {
                CTDMod.LOGGER.error("No screen registered for mini-game {}", payload.gameType().id());
                PacketDistributor.sendToServer(new MiniGameInputPayload(payload.sessionId(), MiniGameInput.abort()));
                return;
            }
            current = (MiniGameScreen<Object>) screen;
        }
        current.updatePresence(Minecraft.getInstance());
    }

    @SubscribeEvent
    static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (current != null && minecraft.screen == null && !minecraft.options.hideGui && current.isPlayedInWorld()) {
            current.renderInWorld(minecraft, event.getGuiGraphics(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
        }
    }

    @SubscribeEvent
    static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (current != null && current.isPlayedInWorld() && !MiniGameInputGuard.isActive()
                && (event.isUseItem() || event.isAttack()) && current.onWorldClick()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        current = null;
    }
}
