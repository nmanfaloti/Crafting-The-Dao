package net.ctd.ctdmod.client.minigame.alchemy;

import java.util.function.IntSupplier;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.gui.Font;

/** The pills drawn from the cauldron, and in the shade those that could have been. */
class UiPills extends UiElement {
    private static final int SPACING = 16;
    private static final int SIDE = 14;

    private final IntSupplier drawn;
    private final IntSupplier max;

    UiPills(IntSupplier drawn, IntSupplier max) {
        this.drawn = drawn;
        this.max = max;
    }

    @Override
    public void measure(Font font) {
        size(SPACING * max.getAsInt(), 16);
    }

    @Override
    public void render(UiContext context) {
        for (int i = 0; i < max.getAsInt(); i++) {
            int centerX = x() + SPACING / 2 + i * SPACING;
            int centerY = y() + height / 2;
            boolean out = i < drawn.getAsInt();
            if (out) {
                UiSkin.lueur(context.graphics(), centerX, centerY, 26, 26, UiTheme.PROGRESS);
            }
            UiSkin.motif(context.graphics(), UiSkin.Motif.PILL, centerX, centerY, SIDE, SIDE, out ? UiTheme.PROGRESS : 0x50D8C8A8);
        }
    }
}
