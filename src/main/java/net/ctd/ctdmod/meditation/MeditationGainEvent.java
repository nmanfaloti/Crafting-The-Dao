package net.ctd.ctdmod.meditation;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;

/**
 * Posted on the game bus each time meditation gives Qi, so that pills, toxicity, formations...
 * can change how much without the meditation knowing about them.
 */
public class MeditationGainEvent extends Event {
    private final ServerPlayer player;
    private float gain;

    public MeditationGainEvent(ServerPlayer player, float gain) {
        this.player = player;
        this.gain = gain;
    }

    public ServerPlayer getPlayer() {
        return player;
    }

    public float getGain() {
        return gain;
    }

    public void multiply(float factor) {
        gain *= factor;
    }
}
