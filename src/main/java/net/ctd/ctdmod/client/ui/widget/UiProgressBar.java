package net.ctd.ctdmod.client.ui.widget;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.util.Mth;

/** A horizontal bar filled from left to right with a value between 0 and 1. */
public class UiProgressBar extends UiElement {
    private final FloatSupplier value;
    private int colorTop = UiTheme.PROGRESS_TOP;
    private int colorBottom = UiTheme.PROGRESS_BOTTOM;

    public UiProgressBar(int width, int height, FloatSupplier value) {
        this.value = value;
        size(width, height);
    }

    public UiProgressBar colors(int top, int bottom) {
        this.colorTop = top;
        this.colorBottom = bottom;
        return this;
    }

    @Override
    public void render(UiContext context) {
        UiTheme.drawFrame(context.graphics(), x(), y(), width, height, UiTheme.BORDER, UiTheme.FRAME);
        int inner = width - 2;
        int filled = Math.round(inner * Mth.clamp(value.get(), 0f, 1f));
        if (filled > 0) {
            context.graphics().fillGradient(x() + 1, y() + 1, x() + 1 + filled, y() + height - 1, colorTop, colorBottom);
        }
    }
}
