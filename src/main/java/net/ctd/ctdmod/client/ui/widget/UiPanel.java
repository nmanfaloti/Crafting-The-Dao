package net.ctd.ctdmod.client.ui.widget;

import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;

/** A container drawn on the mod's standard panel ({@link UiTheme#drawPanel}). */
public class UiPanel extends UiContainer {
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

    @Override
    public void render(UiContext context) {
        UiTheme.drawPanel(context.graphics(), x(), y(), width(), height());
        super.render(context);
    }
}
