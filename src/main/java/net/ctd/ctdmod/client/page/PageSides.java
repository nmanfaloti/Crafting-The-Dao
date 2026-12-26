package net.ctd.ctdmod.client.page;

import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.minecraft.client.gui.Font;

/** Something on the left of a line and something else at its right end. */
public final class PageSides extends UiContainer {
    private final int fixedWidth;
    private final UiElement left;
    private final UiElement right;

    public PageSides(int width, UiElement left, UiElement right) {
        super(Direction.ROW, 0);
        fixedWidth = width;
        this.left = left;
        this.right = right;
        add(left, right);
    }

    @Override
    public void measure(Font font) {
        super.measure(font);
        width = fixedWidth;
    }

    @Override
    protected void layoutChildren(int x, int y) {
        left.setPosition(x, y + (height - left.height()) / 2);
        right.setPosition(x + width - right.width(), y + (height - right.height()) / 2);
    }
}
