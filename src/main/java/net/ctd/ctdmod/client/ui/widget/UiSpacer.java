package net.ctd.ctdmod.client.ui.widget;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;

/** Empty room in a layout. */
public class UiSpacer extends UiElement {
    public UiSpacer(int width, int height) {
        size(width, height);
    }

    @Override
    public void render(UiContext context) {
    }
}
