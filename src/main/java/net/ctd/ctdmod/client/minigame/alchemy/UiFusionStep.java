package net.ctd.ctdmod.client.minigame.alchemy;

import java.util.function.Supplier;

import net.ctd.ctdmod.alchemy.FusionOrder.Step;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.gui.GuiGraphics;

/** One ingredient of the Fusion: its stack (or "?" when unknown), framed green once sent back. */
class UiFusionStep extends UiElement {
    private static final int SLOT = 18;

    private final Supplier<Step> step;

    UiFusionStep(Supplier<Step> step) {
        this.step = step;
        size(SLOT + 2, SLOT + 2);
    }

    @Override
    public void render(UiContext context) {
        Step current = step.get();
        GuiGraphics graphics = context.graphics();
        graphics.fill(x(), y(), x() + SLOT + 2, y() + SLOT + 2, current.added() ? UiTheme.GOOD : UiTheme.BORDER_DARK);
        UiTheme.drawSlot(graphics, x() + 1, y() + 1);
        if (current.stack().isEmpty()) {
            graphics.drawCenteredString(context.font(), "?", x() + SLOT / 2 + 1, y() + 6, UiTheme.TEXT_HINT);
            return;
        }
        graphics.renderItem(current.stack(), x() + 2, y() + 2);
        graphics.renderItemDecorations(context.font(), current.stack(), x() + 2, y() + 2);
    }
}
