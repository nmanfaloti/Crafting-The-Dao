package net.ctd.ctdmod.minigame;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.network.MiniGameStatePayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Runs the mini-games on the server. A player is in at most one game at a time; a game can have
 * several players (up to {@link MiniGame#maxPlayers()}).
 * <p>
 * Every server tick it removes the players who may not go on, ticks each game and sends every
 * player their state. It forwards inputs, and ends a game when the game says so, when its last
 * player leaves, or when the server stops.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class MiniGameManager {
    private static final Map<Integer, MiniGameSession> SESSIONS = new HashMap<>();
    private static final Map<UUID, MiniGameSession> BY_PLAYER = new HashMap<>();
    private static int nextSessionId = 1;

    private MiniGameManager() {
    }

    // API

    /**
     * Starts a mini-game with the player as its first participant. The client opens the game's
     * screen on the first state.
     *
     * @return the new session, or {@code null} if the player is already in a game
     */
    @Nullable
    public static MiniGameSession start(ServerPlayer player, MiniGame<?> game, MiniGameHost host) {
        if (isPlaying(player)) {
            return null;
        }
        MiniGameSession session = new MiniGameSession(nextSessionId++, game, host, player);
        SESSIONS.put(session.id(), session);
        addPlayer(session, player);
        return session;
    }

    /**
     * Adds a player to a running game.
     *
     * @return {@code false} if the player is already in a game, the game is full or over, or the
     * host refuses the player
     */
    public static boolean join(ServerPlayer player, MiniGameSession session) {
        if (isPlaying(player) || session.hasEnded() || session.isFull() || !session.host().canContinue(player)) {
            return false;
        }
        addPlayer(session, player);
        return true;
    }

    /** Takes the player out of their game, if any. The game ends if nobody is left. */
    public static void leave(ServerPlayer player) {
        MiniGameSession session = BY_PLAYER.get(player.getUUID());
        if (session == null) {
            return;
        }
        BY_PLAYER.remove(player.getUUID());
        session.removePlayer(player);
        session.game().onLeave(player.getUUID());
        sendEnded(player, session, MiniGameEndReason.ABORTED);
        if (session.players().isEmpty()) {
            end(session, MiniGameEndReason.ABORTED);
        }
    }

    public static boolean isPlaying(Player player) {
        return BY_PLAYER.containsKey(player.getUUID());
    }

    /** The game the player is in, or {@code null}. */
    @Nullable
    public static MiniGameSession sessionOf(Player player) {
        return BY_PLAYER.get(player.getUUID());
    }

    /** Called by the network handler when a player sends an input. */
    public static void handleInput(ServerPlayer player, int sessionId, MiniGameInput input) {
        MiniGameSession session = BY_PLAYER.get(player.getUUID());
        if (session == null || session.id() != sessionId) {
            return; // Late input for a game the player already left
        }
        if (input.action() == MiniGameInput.Action.ABORT) {
            leave(player);
        } else {
            session.game().onInput(player.getUUID(), input);
        }
    }

    // LIFECYCLE

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (SESSIONS.isEmpty()) {
            return;
        }
        for (MiniGameSession session : new ArrayList<>(SESSIONS.values())) {
            for (ServerPlayer player : new ArrayList<>(session.players())) {
                if (player.isRemoved() || !player.isAlive() || !session.host().canContinue(player)) {
                    leave(player);
                }
            }
            if (session.hasEnded()) {
                continue; // Its last player just left
            }
            MiniGameStatus status = session.game().tick();
            if (status == MiniGameStatus.RUNNING) {
                session.players().forEach(player -> sendState(player, session));
            } else {
                end(session, MiniGameEndReason.from(status));
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            leave(player);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (MiniGameSession session : new ArrayList<>(SESSIONS.values())) {
            end(session, MiniGameEndReason.ABORTED);
        }
        SESSIONS.clear();
        BY_PLAYER.clear();
    }

    // INTERNALS

    private static void addPlayer(MiniGameSession session, ServerPlayer player) {
        session.addPlayer(player);
        BY_PLAYER.put(player.getUUID(), session);
        session.game().onJoin(player.getUUID());
        sendState(player, session);
    }

    private static void end(MiniGameSession session, MiniGameEndReason reason) {
        if (session.hasEnded()) {
            return;
        }
        session.markEnded();
        SESSIONS.remove(session.id());
        for (ServerPlayer player : session.players()) {
            BY_PLAYER.remove(player.getUUID());
            sendEnded(player, session, reason);
        }
        try {
            session.host().onMiniGameEnd(session, reason);
        } catch (RuntimeException e) {
            CTDMod.LOGGER.error("Mini-game host failed to handle the end of {}", session.game().type().id(), e);
        }
    }

    private static void sendState(ServerPlayer player, MiniGameSession session) {
        send(player, MiniGameStatePayload.running(session.id(), session.game(), player.getUUID()));
    }

    private static void sendEnded(ServerPlayer player, MiniGameSession session, MiniGameEndReason reason) {
        send(player, MiniGameStatePayload.ended(session.id(), reason));
    }

    /**
     * Sends only to players who can receive it: a client without the mod (or a fake player) has
     * no channel for it, and sending anyway would throw out of the server tick.
     */
    private static void send(ServerPlayer player, MiniGameStatePayload payload) {
        if (!player.hasDisconnected() && player.connection != null && player.connection.hasChannel(payload)) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }
}
