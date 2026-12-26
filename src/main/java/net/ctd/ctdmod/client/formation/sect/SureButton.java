package net.ctd.ctdmod.client.formation.sect;

import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiButton;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;

/** A button that has to be clicked twice, for what would be a pity to do by mistake. */
final class SureButton extends UiButton {
    /** How long the second click is waited for, in milliseconds. */
    private static final long TIME = 4000;
    private static final long NEVER = -TIME;

    private final long[] askedAt;
    private int usual = UiTheme.TEXT;

    SureButton(int width, Component label, Runnable action) {
        this(width, Page.small(label), Page.small(SectScreen.text("sure")), action, new long[] {NEVER});
    }

    private SureButton(int width, Component label, Component sure, Runnable action, long[] askedAt) {
        super(width, Page.BUTTON_HEIGHT, () -> isAsked(askedAt) ? sure : label, () -> {
            if (isAsked(askedAt)) {
                askedAt[0] = NEVER;
                action.run();
            } else {
                askedAt[0] = Util.getMillis();
            }
        });
        this.askedAt = askedAt;
    }

    /** Red even before the first click. */
    SureButton red() {
        usual = UiTheme.DANGER_TEXT;
        return this;
    }

    private static boolean isAsked(long[] askedAt) {
        return Util.getMillis() - askedAt[0] < TIME;
    }

    @Override
    public void render(UiContext context) {
        color(isAsked(askedAt) ? UiTheme.DANGER_TEXT : usual);
        super.render(context);
    }
}
