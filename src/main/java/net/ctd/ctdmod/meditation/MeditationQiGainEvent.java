package net.ctd.ctdmod.meditation;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Fired on the server just before a meditating player gains Qi. Anything that changes the gain
 * (formations, spirit veins, pills...) listens to it, so meditation does not have to know them.
 */
public class MeditationQiGainEvent extends PlayerEvent {
    private final float normalAmount;
    private float amount;

    public MeditationQiGainEvent(ServerPlayer player, float amount) {
        super(player);
        this.normalAmount = amount;
        this.amount = amount;
    }

    /** The gain before anything changed it. */
    public float getNormalAmount() {
        return normalAmount;
    }

    public float getAmount() {
        return amount;
    }

    public void setAmount(float amount) {
        this.amount = amount;
    }

    /**
     * Multiplies the gain, without going over a multiple of the normal one. A gain already over it does not change.
     */
    public void multiply(float factor, float maxMultiplier) {
        amount = Math.min(Math.max(amount, normalAmount * maxMultiplier), amount * factor);
    }
}
