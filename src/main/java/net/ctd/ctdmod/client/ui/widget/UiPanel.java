package net.ctd.ctdmod.client.ui.widget;

import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;

/** A container drawn on a soft veil ({@link UiSkin#voilePanneau}): no frame, edges that fade out. */
public class UiPanel extends UiContainer {
    private UiSkin.Fond backdrop = UiSkin.Fond.CIEL;

    public UiPanel(Direction direction, int gap) {
        super(direction, gap);
        padding(8);
    }

    public static UiPanel column(int gap, UiElement... children) {
        UiPanel panel = new UiPanel(Direction.COLUMN, gap);
        panel.add(children);
        return panel;
    }

    public static UiPanel row(int gap, UiElement... children) {
        UiPanel panel = new UiPanel(Direction.ROW, gap);
        panel.add(children);
        return panel;
    }

    public UiPanel backdrop(UiSkin.Fond backdrop) {
        this.backdrop = backdrop;
        return this;
    }

    @Override
    public void render(UiContext context) {
        UiSkin.voilePanneau(context.graphics(), backdrop, x(), y(), width(), height());
        super.render(context);
    }
}
