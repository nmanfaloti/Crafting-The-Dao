package net.ctd.ctdmod.client.minigame.alchemy;

import java.util.function.Supplier;

import net.ctd.ctdmod.alchemy.FusionOrder.Step;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.gui.GuiGraphics;

/** One ingredient of the Fusion: its icon (or "?" when unknown), how much was added, framed green once done. */
class UiFusionStep extends UiElement {
    private static final int SLOT = 18;
    private static final int DONE_VEIL = 0x66103018;

    private final Supplier<Step> step;

    UiFusionStep(Supplier<Step> step) {
        this.step = step;
        size(SLOT + 2, SLOT + 2 + UiTheme.LINE_HEIGHT);
    }

    @Override
    public void render(UiContext context) {
        Step current = step.get();
        GuiGraphics graphics = context.graphics();
        graphics.fill(x(), y(), x() + SLOT + 2, y() + SLOT + 2, current.isDone() ? UiTheme.GOOD : UiTheme.BORDER_DARK);
        UiTheme.drawSlot(graphics, x() + 1, y() + 1);
        if (current.icon().isEmpty()) {
            graphics.drawCenteredString(context.font(), "?", x() + SLOT / 2 + 1, y() + 6, UiTheme.TEXT_HINT);
            return;
        }
        graphics.renderItem(current.icon(), x() + 2, y() + 2);
        if (current.isDone()) {
            graphics.fill(x() + 2, y() + 2, x() + SLOT, y() + SLOT, DONE_VEIL);
        }
        graphics.drawCenteredString(context.font(), current.added() + "/" + current.required(), x() + SLOT / 2 + 1,
                y() + SLOT + 4, current.isDone() ? UiTheme.GOOD_TEXT : UiTheme.TEXT);
    }
}
