package net.ctd.ctdmod.client.ui.widget;

import java.util.List;

import javax.annotation.Nullable;

import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * A column that shows at most {@code viewportHeight} pixels of its children and scrolls with the
 * mouse wheel (recipe lists, manuals, sect members...). A scroll bar appears when needed.
 */
public class UiScrollPanel extends UiContainer {
    private static final int SCROLLBAR_WIDTH = 4;
    private static final int SCROLL_STEP = 12;

    private final int viewportHeight;
    private int contentHeight;
    private int scroll;

    public UiScrollPanel(int viewportHeight, int gap, UiElement... children) {
        super(Direction.COLUMN, gap);
        this.viewportHeight = viewportHeight;
        add(children);
    }

    private int maxScroll() {
        return Math.max(0, contentHeight - viewportHeight);
    }

    @Override
    public void measure(Font font) {
        super.measure(font);
        contentHeight = height;
        height = viewportHeight;
        width += SCROLLBAR_WIDTH + 2;
        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    @Override
    public void setPosition(int x, int y) {
        moveTo(x, y);
        layoutChildren(x, y - scroll);
    }

    @Override
    public void render(UiContext context) {
        context.graphics().enableScissor(x(), y(), x() + width, y() + height);
        super.render(context);
        context.graphics().disableScissor();

        if (maxScroll() > 0) {
            int barX = x() + width - SCROLLBAR_WIDTH;
            int thumbHeight = Math.max(8, height * height / contentHeight);
            int thumbY = y() + (height - thumbHeight) * scroll / maxScroll();
            context.graphics().fill(barX, y(), barX + SCROLLBAR_WIDTH, y() + height, UiTheme.FRAME);
            context.graphics().fill(barX, thumbY, barX + SCROLLBAR_WIDTH, thumbY + thumbHeight, UiTheme.BORDER);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isMouseOver(mouseX, mouseY) || maxScroll() == 0) {
            return false;
        }
        scroll = Mth.clamp(scroll - (int) Math.round(scrollY * SCROLL_STEP), 0, maxScroll());
        return true;
    }

    // Children outside the visible part do not react

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return isMouseOver(mouseX, mouseY) && super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return isMouseOver(mouseX, mouseY) && super.mouseReleased(mouseX, mouseY, button);
    }

    @Nullable
    @Override
    public List<Component> tooltipAt(double mouseX, double mouseY) {
        return isMouseOver(mouseX, mouseY) ? super.tooltipAt(mouseX, mouseY) : null;
    }
}
