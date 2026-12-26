package net.ctd.ctdmod.client.formation.sect;

import java.util.function.BooleanSupplier;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

/** A line of the list of the formations: it can be clicked on and stays lit once chosen. */
final class SectRow extends UiContainer {
    interface Press {
        void at(double mouseX, double mouseY);
    }

    static final int PADDING = 2;
    private static final int GAP = 1;
    private static final int CHOSEN = 0x60344284;
    private static final int HOVERED = 0x30344284;
    private static final String CUT = "…";

    private final int fixedWidth;
    private final BooleanSupplier chosen;
    private final Press onPress;

    SectRow(int width, BooleanSupplier chosen, Press onPress, UiElement... children) {
        super(Direction.COLUMN, GAP);
        fixedWidth = width;
        this.chosen = chosen;
        this.onPress = onPress;
        padding(PADDING);
        add(children);
    }

    /** A text cut where it would go out of a line. */
    static Component fit(Font font, Component text, int width) {
        if (font.width(UiSkin.texte(text)) <= width) {
            return text;
        }
        String whole = text.getString();
        int end = whole.length();
        while (end > 0 && font.width(UiSkin.texte(Component.literal(whole.substring(0, end) + CUT))) > width) {
            end--;
        }
        return Component.literal(whole.substring(0, end) + CUT).withStyle(text.getStyle());
    }

    @Override
    public void measure(Font font) {
        super.measure(font);
        width = fixedWidth;
    }

    @Override
    public void render(UiContext context) {
        boolean isChosen = chosen.getAsBoolean();
        if (isChosen || isMouseOver(context.mouseX(), context.mouseY())) {
            context.graphics().fill(x(), y(), x() + width, y() + height, isChosen ? CHOSEN : HOVERED);
        }
        if (isChosen) {
            context.graphics().fill(x(), y(), x() + 1, y() + height, UiTheme.BORDER);
        }
        super.render(context);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT || !isMouseOver(mouseX, mouseY)) {
            return false;
        }
        onPress.at(mouseX, mouseY);
        return true;
    }
}
