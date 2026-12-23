package net.ctd.ctdmod.blockentity.formation;

import net.ctd.ctdmod.blockentity.component.Transition;

/** How a rune appears while it is drawn, and lights up. Ticked on the client. */
public final class RuneAnimation {
    /** How long the great circle takes to open or close. */
    private static final int ACTIVATION_TICKS = 40;

    private final Transition drawing;
    private final Transition activation = new Transition(ACTIVATION_TICKS);

    /** @param drawingTicks how long drawing the rune takes */
    RuneAnimation(int drawingTicks) {
        this.drawing = new Transition(drawingTicks);
    }

    void tick(boolean lit) {
        drawing.tick(true);
        activation.tick(lit);
    }

    /** Shows the rune being drawn. Without this call, it is there at once. */
    void startDrawing() {
        drawing.restart();
    }

    /** The part of the rune already drawn, from 0 to 1. */
    public float drawn(float partialTick) {
        return drawing.get(partialTick);
    }

    /** Whether the rune glows. It goes out last, once the great circle is closed. */
    public boolean isGlowing(float partialTick) {
        return activation(partialTick) > 0;
    }

    /** How much of the running formation shows, from 0 to 1. */
    public float activation(float partialTick) {
        return activation.get(partialTick);
    }
}
