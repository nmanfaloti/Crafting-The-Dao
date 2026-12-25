package net.ctd.ctdmod.meditation;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;

/**
 * Posted on the game bus each time meditation gives Qi, so that pills, toxicity, formations...
 * can change how much without the meditation knowing about them.
 */
public class MeditationGainEvent extends Event {
    private final ServerPlayer player;
    private final float normalGain;
    private float gain;

    public MeditationGainEvent(ServerPlayer player, float gain) {
        this.player = player;
        this.normalGain = gain;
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

    /**
     * Multiplies the gain, without going over a multiple of what it was before anything changed it. A gain already
     * over it does not change.
     */
    public void multiply(float factor, float maxMultiplier) {
        gain = Math.min(Math.max(gain, normalGain * maxMultiplier), gain * factor);
    }
}
