package net.ctd.ctdmod.client.ui.widget;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * A line of text to write in, in the mod's style. The screen must also give the {@link #box} to {@code addWidget}, so
 * that it gets the keys and the mouse.
 */
public class UiTextField extends UiElement {
    private static final int PADDING_X = 4;
    private static final String CUT = "…";

    private final EditBox box;

    public UiTextField(Font font, int width, int height, Component hint, int maxLength) {
        box = new EditBox(font, 0, 0, width - PADDING_X * 2, UiTheme.LINE_HEIGHT, hint);
        box.setBordered(false);
        box.setMaxLength(maxLength);
        box.setTextColor(UiTheme.TEXT);
        box.setHint(fit(font, hint, width - PADDING_X * 2).copy().withColor(UiTheme.TEXT_HINT));
        size(width, height);
    }

    private static Component fit(Font font, Component hint, int width) {
        return font.width(hint) <= width ? hint : Component.literal(font.plainSubstrByWidth(hint.getString(), width - font.width(CUT)) + CUT);
    }

    public EditBox box() {
        return box;
    }

    @Override
    public void setPosition(int x, int y) {
        moveTo(x, y);
        box.setPosition(x + PADDING_X, y + (height - UiTheme.LINE_HEIGHT) / 2 + 1);
    }

    @Override
    public void render(UiContext context) {
        UiTheme.drawFrame(context.graphics(), x(), y(), width, height,
                box.isFocused() ? UiTheme.BORDER : UiTheme.BORDER_FAINT, UiTheme.SLOT_BACKGROUND);
        box.render(context.graphics(), context.mouseX(), context.mouseY(), context.partialTick());
    }
}
