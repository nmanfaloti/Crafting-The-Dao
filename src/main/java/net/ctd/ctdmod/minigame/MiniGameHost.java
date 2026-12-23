package net.ctd.ctdmod.minigame;

import net.minecraft.server.level.ServerPlayer;

/**
 * What a mini-game is played on (an alchemy cauldron, an anvil...). The host checks every tick
 * that each player may go on, and turns the end of the game into something in the world.
 */
public interface MiniGameHost {
    /**
     * Whether this player may go on: the block still exists, the player is close enough, the
     * conditions still hold... A player who may not go on leaves the game; the game ends as
     * {@link MiniGameEndReason#ABORTED} once nobody is left. Also checked before a player joins.
     */
    boolean canContinue(ServerPlayer player);

    /**
     * Called once when the game ends, whatever the reason. Read the result from
     * {@link MiniGameSession#game()}; {@link MiniGameSession#players()} are the players still in.
     */
    void onMiniGameEnd(MiniGameSession session, MiniGameEndReason reason);
}
