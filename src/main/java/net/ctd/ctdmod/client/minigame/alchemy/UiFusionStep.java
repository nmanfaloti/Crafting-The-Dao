package net.ctd.ctdmod.client.minigame.alchemy;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import net.ctd.ctdmod.alchemy.FusionOrder.Step;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.gui.GuiGraphics;

/** One ingredient of the Fusion in the mouth of a small pot: its stack (or "?" when unknown), glowing while it is the next one, green once sent back. */
class UiFusionStep extends UiElement {
    private static final int SIDE = 24;

    private final Supplier<Step> step;
    private final BooleanSupplier next;

    UiFusionStep(Supplier<Step> step, BooleanSupplier next) {
        this.step = step;
        this.next = next;
        size(SIDE, SIDE);
    }

    @Override
    public void render(UiContext context) {
        Step current = step.get();
        GuiGraphics graphics = context.graphics();
        boolean isNext = next.getAsBoolean();
        float centerX = x() + SIDE / 2f;
        float centerY = y() + SIDE / 2f;
        if (isNext) {
            UiSkin.lueur(graphics, (int) centerX, (int) centerY, SIDE + 18, SIDE + 18, UiTheme.WARNING);
        }
        if (current.added()) {
            UiSkin.lueur(graphics, (int) centerX, (int) centerY, SIDE + 8, SIDE + 8, UiTheme.GOOD);
        }
        UiSkin.motif(graphics, UiSkin.Motif.POT, centerX, centerY, SIDE, SIDE,
                current.added() ? UiTheme.GOOD_TEXT : isNext ? UiTheme.PROGRESS : UiTheme.BORDER_FAINT);
        if (current.stack().isEmpty()) {
            graphics.drawCenteredString(context.font(), "?", x() + SIDE / 2, y() + 8, UiTheme.TEXT_HINT);
        } else {
            graphics.renderItem(current.stack(), x() + 4, y() + 4);
            graphics.renderItemDecorations(context.font(), current.stack(), x() + 4, y() + 4);
        }
    }
}
