package net.ctd.ctdmod.blockentity.formation;

import net.ctd.ctdmod.blockentity.component.Transition;

/** How a rune appears while it is drawn, and whether it glows. Ticked on the client. */
public final class RuneAnimation {
    private final Transition drawing;
    private boolean glowing;

    /** @param drawingTicks how long drawing the rune takes */
    RuneAnimation(int drawingTicks) {
        this.drawing = new Transition(drawingTicks);
    }

    void tick(boolean glowing) {
        drawing.tick(true);
        this.glowing = glowing;
    }

    /** Shows the rune being drawn. Without this call, it is there at once. */
    void startDrawing() {
        drawing.restart();
    }

    /** The part of the rune already drawn, from 0 to 1. */
    public float drawn(float partialTick) {
        return drawing.get(partialTick);
    }

    public boolean isGlowing() {
        return glowing;
    }
}
