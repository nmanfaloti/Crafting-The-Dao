package net.ctd.ctdmod.client.page;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiButton;
import net.minecraft.network.chat.Component;

/** A small square button with a sign instead of a text. */
public final class PageSignButton extends UiButton {
    private static final int MARGIN = 3;

    private final PageSign.Drawing sign;
    private int color = UiTheme.TEXT;

    public PageSignButton(PageSign.Drawing sign, Runnable action) {
        this(sign, Page.BUTTON_HEIGHT, action);
    }

    public PageSignButton(PageSign.Drawing sign, int side, Runnable action) {
        super(side, side, Component.empty(), action);
        this.sign = sign;
    }

    @Override
    public UiButton color(int color) {
        this.color = color;
        return this;
    }

    @Override
    public void render(UiContext context) {
        super.render(context);
        context.graphics().flush();
        sign.draw(context.graphics(), x() + width / 2f, y() + height / 2f, width - MARGIN * 2,
                isEnabled() ? color : UiTheme.TEXT_DISABLED);
    }
}
