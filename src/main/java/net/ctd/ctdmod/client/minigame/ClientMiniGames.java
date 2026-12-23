package net.ctd.ctdmod.client.minigame;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.ctd.ctdmod.network.MiniGameInputPayload;
import net.ctd.ctdmod.network.MiniGameStatePayload;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

/** Client side of the mini-games: opens, updates and closes their screens from the server's states. */
public final class ClientMiniGames {
    /** Session the player just closed: its late states must not reopen the screen. */
    private static int closedSessionId = -1;

    private ClientMiniGames() {
    }

    static void markClosed(int sessionId) {
        closedSessionId = sessionId;
    }

    @SuppressWarnings("unchecked")
    public static void onState(MiniGameStatePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        MiniGameScreen<Object> open = minecraft.screen instanceof MiniGameScreen<?> screen
                && screen.sessionId() == payload.sessionId() ? (MiniGameScreen<Object>) screen : null;

        if (payload.isEnded()) {
            if (open != null) {
                open.onEnded(payload.reason());
            }
            return;
        }
        if (open != null) {
            open.acceptState(payload.state());
            return;
        }
        if (payload.sessionId() == closedSessionId) {
            return; // Late state of a game the player closed
        }
        MiniGameScreen<?> screen = MiniGameScreens.create(payload.gameType(), payload.sessionId(), payload.state());
        if (screen == null) {
            CTDMod.LOGGER.error("No screen registered for mini-game {}", payload.gameType().id());
            PacketDistributor.sendToServer(new MiniGameInputPayload(payload.sessionId(), MiniGameInput.abort()));
            return;
        }
        minecraft.setScreen(screen);
    }
}
