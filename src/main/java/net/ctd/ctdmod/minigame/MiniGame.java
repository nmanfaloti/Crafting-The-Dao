package net.ctd.ctdmod.minigame;

import java.util.UUID;

/**
 * Server-side logic of a mini-game (forge, alchemy refining, music...), played by one or more
 * players in a {@link MiniGameSession}.
 * <p>
 * A mini-game only holds its own rules and state. Everything else is handled by the framework:
 * <ul>
 * <li>{@link MiniGameManager} ticks it, forwards the players' inputs, sends each player their
 * {@link #stateFor state} every tick, lets players join and leave, and ends it;</li>
 * <li>a {@link MiniGameHost} (usually a block entity) decides what the result means in the world;</li>
 * <li>on the client, a screen registered for its {@link MiniGameType} draws the state and turns
 * keys and clicks into {@link MiniGameInput}s.</li>
 * </ul>
 * To add a mini-game: implement this interface with a state record, register its type in
 * {@link MiniGameTypes}, register a screen for it in {@code MiniGameScreens}, and start it with
 * {@link MiniGameManager#start}.
 *
 * @param <S> the state sent to the clients every tick (an immutable record with a stream codec)
 */
public interface MiniGame<S> {
    MiniGameType<S> type();

    /** Advances the game by one server tick. */
    MiniGameStatus tick();

    /** Reacts to an input of a participant (key press, release, click...). Never {@code ABORT}. */
    void onInput(UUID player, MiniGameInput input);

    /** Snapshot of what the clients need to draw the game. */
    S state();

    /** What one participant sees; override for games where players see different things. */
    default S stateFor(UUID viewer) {
        return state();
    }

    // PLAYERS

    /** How many players can take part at once. 1 for a solo game. */
    default int maxPlayers() {
        return 1;
    }

    /** Called when a player joins, including the player who started the game. */
    default void onJoin(UUID player) {
    }

    /** Called when a player leaves before the end (gave up, walked away, logged out...). */
    default void onLeave(UUID player) {
    }
}
