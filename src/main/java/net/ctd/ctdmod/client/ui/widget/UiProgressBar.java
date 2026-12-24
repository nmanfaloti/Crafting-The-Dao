package net.ctd.ctdmod.client.ui.widget;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;

/** A thin horizontal line filled from left to right with a value between 0 and 1. */
public class UiProgressBar extends UiElement {
    private final FloatSupplier value;
    private static final int THICKNESS = 2;

    private int color = UiTheme.PROGRESS;
    private UiSkin.Pointe tip = UiSkin.Motif.STAR;

    public UiProgressBar(int width, int height, FloatSupplier value) {
        this.value = value;
        size(width, height);
    }

    public UiProgressBar color(int color) {
        this.color = color;
        return this;
    }

    /** What shines at the end of the filled part. */
    public UiProgressBar tip(UiSkin.Pointe tip) {
        this.tip = tip;
        return this;
    }

    @Override
    public void render(UiContext context) {
        UiSkin.trait(context.graphics(), tip, x(), y() + (height - THICKNESS) / 2, width, THICKNESS, value.get(), color);
    }
}
