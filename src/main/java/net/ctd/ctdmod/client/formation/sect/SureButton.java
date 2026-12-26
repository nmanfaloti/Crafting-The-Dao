package net.ctd.ctdmod.client.formation.sect;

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

    SureButton(int width, int height, Component label, Runnable action) {
        this(width, height, label, action, new long[] {NEVER});
    }

    private SureButton(int width, int height, Component label, Runnable action, long[] askedAt) {
        super(width, height, () -> isAsked(askedAt) ? SectScreen.text("sure") : label, () -> {
            if (isAsked(askedAt)) {
                askedAt[0] = NEVER;
                action.run();
            } else {
                askedAt[0] = Util.getMillis();
            }
        });
        this.askedAt = askedAt;
    }

    private static boolean isAsked(long[] askedAt) {
        return Util.getMillis() - askedAt[0] < TIME;
    }

    @Override
    public void render(UiContext context) {
        color(isAsked(askedAt) ? UiTheme.DANGER_TEXT : UiTheme.TEXT);
        super.render(context);
    }
}
