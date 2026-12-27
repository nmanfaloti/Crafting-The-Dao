package net.ctd.ctdmod.client.ui.widget;

import java.util.List;

import javax.annotation.Nullable;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * A column that shows at most {@code viewportHeight} pixels of its children and scrolls with the
 * mouse wheel or its bar (recipe lists, manuals, sect members...). The bar appears when needed.
 */
public class UiScrollPanel extends UiContainer {
    private static final int SCROLLBAR_WIDTH = 4;
    /** Between the children and the bar. It counts as the bar for the mouse, which is easier to catch. */
    private static final int SCROLLBAR_GAP = 2;
    private static final int MIN_THUMB = 8;
    private static final int SCROLL_STEP = 12;

    private final int viewportHeight;
    private int contentHeight;
    private int scroll;
    private boolean draggingBar;
    /** Where the thumb is held, from its top. */
    private double grip;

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
        width += SCROLLBAR_WIDTH + SCROLLBAR_GAP;
        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    @Override
    public void setPosition(int x, int y) {
        moveTo(x, y);
        layoutChildren(x, y - scroll);
    }

    @Override
    public void render(UiContext context) {
        if (draggingBar && maxScroll() > 0) {
            dragBar(context.mouseY());
            setPosition(x(), y());
        }
        context.graphics().enableScissor(x(), y(), x() + width, y() + height);
        super.render(context.between(y(), y() + height));
        context.graphics().disableScissor();

        if (maxScroll() > 0) {
            int barX = x() + width - SCROLLBAR_WIDTH;
            context.graphics().fill(barX, y(), barX + SCROLLBAR_WIDTH, y() + height, UiTheme.FRAME);
            context.graphics().fill(barX, thumbY(), barX + SCROLLBAR_WIDTH, thumbY() + thumbHeight(),
                    UiTheme.BORDER);
        }
    }

    // SCROLLING

    private int thumbHeight() {
        return Math.max(MIN_THUMB, height * height / contentHeight);
    }

    private int thumbY() {
        return y() + (height - thumbHeight()) * scroll / maxScroll();
    }

    /** @param pixels down, or up if it is negative */
    public void scrollBy(int pixels) {
        scroll = Mth.clamp(scroll + pixels, 0, maxScroll());
    }

    /** Scrolls just enough to show one of the equal parts of what is in it, once it was measured. */
    public void showPart(int index, int count) {
        int top = contentHeight * index / count;
        int bottom = contentHeight * (index + 1) / count;
        scroll = Mth.clamp(Mth.clamp(scroll, bottom - viewportHeight, top), 0, maxScroll());
    }

    /** Scrolls just enough to show something that is in it, once it was placed. @param above what must be seen over it, in pixels */
    public void show(UiElement inside, int above) {
        int top = inside.y() - y() + scroll;
        scroll = Mth.clamp(Mth.clamp(scroll, Math.min(top + inside.height() - viewportHeight, top - above), top - above), 0, maxScroll());
    }

    private boolean isOverBar(double mouseX, double mouseY) {
        return maxScroll() > 0 && isMouseOver(mouseX, mouseY)
                && mouseX >= x() + width - SCROLLBAR_WIDTH - SCROLLBAR_GAP;
    }

    /** Takes the thumb where it is clicked, or brings its middle under the mouse when the click is beside it. */
    private void grabBar(double mouseY) {
        draggingBar = true;
        grip = mouseY - thumbY();
        if (grip < 0 || grip >= thumbHeight()) {
            grip = thumbHeight() / 2.0;
        }
    }

    private void dragBar(double mouseY) {
        double progress = (mouseY - grip - y()) / (height - thumbHeight());
        scroll = (int) Math.round(Mth.clamp(progress, 0, 1) * maxScroll());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isMouseOver(mouseX, mouseY) || maxScroll() == 0) {
            return false;
        }
        scrollBy(-(int) Math.round(scrollY * SCROLL_STEP));
        return true;
    }

    // Children outside the visible part do not react

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT && isOverBar(mouseX, mouseY)) {
            grabBar(mouseY);
            return true;
        }
        return isMouseOver(mouseX, mouseY) && super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingBar && button == InputConstants.MOUSE_BUTTON_LEFT) {
            draggingBar = false;
            return true;
        }
        return isMouseOver(mouseX, mouseY) && super.mouseReleased(mouseX, mouseY, button);
    }

    @Nullable
    @Override
    public List<Component> tooltipAt(double mouseX, double mouseY) {
        return isMouseOver(mouseX, mouseY) ? super.tooltipAt(mouseX, mouseY) : null;
    }
}
