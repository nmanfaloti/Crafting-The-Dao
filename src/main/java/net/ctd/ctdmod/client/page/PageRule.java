package net.ctd.ctdmod.client.page;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;

/** A thin line under a title. */
public final class PageRule extends UiElement {
    private final int color;

    public PageRule(int width, int color) {
        this.color = color;
        size(width, 1);
    }

    @Override
    public void render(UiContext context) {
        context.graphics().fill(x(), y(), x() + width, y() + height, color);
    }
}
