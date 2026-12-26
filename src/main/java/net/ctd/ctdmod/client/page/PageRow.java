package net.ctd.ctdmod.client.page;

import java.util.function.BooleanSupplier;

import javax.annotation.Nullable;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.gui.Font;

/** A line of a list, lit while it is chosen. It can be something to click on. */
public final class PageRow extends UiContainer {
    @FunctionalInterface
    public interface Press {
        void at(double mouseX, double mouseY);
    }

    public static final int PADDING = 2;
    private static final int GAP = 1;
    private static final int CHOSEN = 0x60344284;
    private static final int HOVERED = 0x30344284;

    private final int fixedWidth;
    private final BooleanSupplier chosen;
    @Nullable
    private final Press onPress;

    /** @param onPress when it is clicked on, or {@code null} if only what is in it can be */
    public PageRow(int width, BooleanSupplier chosen, @Nullable Press onPress, UiElement... children) {
        super(Direction.COLUMN, GAP);
        fixedWidth = width;
        this.chosen = chosen;
        this.onPress = onPress;
        padding(PADDING);
        add(children);
    }

    @Override
    public void measure(Font font) {
        super.measure(font);
        width = fixedWidth;
    }

    @Override
    public void render(UiContext context) {
        boolean isChosen = chosen.getAsBoolean();
        if (isChosen || onPress != null && isMouseOver(context.mouseX(), context.mouseY())) {
            context.graphics().fill(x(), y(), x() + width, y() + height, isChosen ? CHOSEN : HOVERED);
        }
        if (isChosen) {
            context.graphics().fill(x(), y(), x() + 1, y() + height, UiTheme.BORDER);
        }
        super.render(context);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (onPress == null || button != InputConstants.MOUSE_BUTTON_LEFT || !isMouseOver(mouseX, mouseY)) {
            return false;
        }
        onPress.at(mouseX, mouseY);
        return true;
    }
}
