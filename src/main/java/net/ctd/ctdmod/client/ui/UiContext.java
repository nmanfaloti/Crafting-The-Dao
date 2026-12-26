package net.ctd.ctdmod.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Everything an element needs to draw itself during one frame.
 *
 * @param top    the highest place that shows, in a panel that scrolls
 * @param bottom the lowest one
 */
public record UiContext(GuiGraphics graphics, Font font, int mouseX, int mouseY, float partialTick, int top,
        int bottom) {
    /** Letters and frames may go out of their element by a few pixels. */
    private static final int OVERHANG = 4;

    public UiContext(GuiGraphics graphics, Font font, int mouseX, int mouseY, float partialTick) {
        this(graphics, font, mouseX, mouseY, partialTick, Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    /** The same, where only what is between two heights shows. */
    public UiContext between(int top, int bottom) {
        return new UiContext(graphics, font, mouseX, mouseY, partialTick, Math.max(top, this.top),
                Math.min(bottom, this.bottom));
    }

    /** Whether some of an element shows. The others do not need to be drawn. */
    public boolean shows(UiElement element) {
        return element.y() - OVERHANG < bottom && element.y() + element.height() + OVERHANG > top;
    }
}
