package net.ctd.ctdmod.blockentity.component;

import net.minecraft.util.Mth;

/** Gradual change between off (0) and on (1), for animations. Ticked on the client. */
public final class Transition {
    private final float step;
    private float previous;
    private float current;
    private boolean started;

    /** @param duration ticks from fully off to fully on */
    public Transition(int duration) {
        this.step = 1f / duration;
    }

    /** Moves towards on or off. The first call goes straight there: what is already on when loaded does not start again. */
    public void tick(boolean on) {
        float target = on ? 1 : 0;
        previous = started ? current : target;
        current = started ? Mth.approach(current, target, step) : target;
        started = true;
    }

    /** Goes back to off at once, to play the change again. */
    public void restart() {
        previous = 0;
        current = 0;
        started = true;
    }

    public boolean isOff() {
        return current == 0;
    }

    public boolean isOn() {
        return current == 1;
    }

    /** Smoothed value between 0 and 1. */
    public float get(float partialTick) {
        return (float) Mth.smoothstep(Mth.lerp(partialTick, previous, current));
    }
}
