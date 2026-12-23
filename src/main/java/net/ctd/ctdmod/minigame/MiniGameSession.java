package net.ctd.ctdmod.minigame;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.server.level.ServerPlayer;

/**
 * One running mini-game: the game, where it is played and who plays it. Created by
 * {@link MiniGameManager#start}; only the manager changes it.
 */
public final class MiniGameSession {
    private final int id;
    private final MiniGame<?> game;
    private final MiniGameHost host;
    private final UUID owner;
    private final List<ServerPlayer> players = new ArrayList<>();
    private boolean ended;

    MiniGameSession(int id, MiniGame<?> game, MiniGameHost host, ServerPlayer owner) {
        this.id = id;
        this.game = game;
        this.host = host;
        this.owner = owner.getUUID();
    }

    /** Network id of the session, unique while the server runs. */
    public int id() {
        return id;
    }

    public MiniGame<?> game() {
        return game;
    }

    public MiniGameHost host() {
        return host;
    }

    /** The player who started the game (who may have left since). */
    public UUID owner() {
        return owner;
    }

    /** The players currently in the game. */
    public List<ServerPlayer> players() {
        return Collections.unmodifiableList(players);
    }

    public boolean isFull() {
        return players.size() >= game.maxPlayers();
    }

    public boolean hasEnded() {
        return ended;
    }

    // Changed by the manager only

    void addPlayer(ServerPlayer player) {
        players.add(player);
    }

    void removePlayer(ServerPlayer player) {
        players.remove(player);
    }

    void markEnded() {
        ended = true;
    }
}
