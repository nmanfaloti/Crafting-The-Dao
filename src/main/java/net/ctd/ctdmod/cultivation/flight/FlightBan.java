package net.ctd.ctdmod.cultivation.flight;

import net.ctd.ctdmod.meditation.MeditationServerHandler;
import net.ctd.ctdmod.minigame.MiniGameManager;
import net.ctd.ctdmod.tribulation.EpreuveTribulation;
import net.minecraft.server.level.ServerPlayer;

/** When nobody flies, whatever they ride. The formations that hold people down do it by themselves. */
final class FlightBan {
    private FlightBan() {
    }

    static boolean holds(ServerPlayer player) {
        return EpreuveTribulation.estEnCours(player) || MeditationServerHandler.estEnMeditation(player) || MiniGameManager.isPlaying(player);
    }
}
