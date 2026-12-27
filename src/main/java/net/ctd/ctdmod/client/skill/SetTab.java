package net.ctd.ctdmod.client.skill;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.BooleanSupplier;
import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.network.chat.Component;

/** The number of a set of skills, that opens it. The one that is open is lit. */
final class SetTab extends UiElement {
    private static final int WIDTH = 14;
    private static final int HEIGHT = 12;

    private final Component number;
    private final BooleanSupplier open;
    private final BooleanSupplier empty;
    private final Runnable onPress;

    SetTab(int set, BooleanSupplier open, BooleanSupplier empty, Runnable onPress) {
        number = UiSkin.titre(Component.literal(Integer.toString(set + 1)));
        this.open = open;
        this.empty = empty;
        this.onPress = onPress;
        size(WIDTH, HEIGHT);
    }

    @Override
    public void render(UiContext context) {
        boolean lit = open.getAsBoolean() || isMouseOver(context.mouseX(), context.mouseY());
        int color = lit ? UiTheme.TEXT_TITLE : empty.getAsBoolean() ? Page.OFF : UiTheme.TEXT;
        context.graphics().drawString(context.font(), number, x() + (WIDTH - context.font().width(number)) / 2, y() + 1, color, true);
        if (open.getAsBoolean()) {
            context.graphics().fill(x() + 2, y() + HEIGHT - 1, x() + WIDTH - 2, y() + HEIGHT, UiTheme.BORDER);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT || !isMouseOver(mouseX, mouseY)) {
            return false;
        }
        onPress.run();
        return true;
    }
}
