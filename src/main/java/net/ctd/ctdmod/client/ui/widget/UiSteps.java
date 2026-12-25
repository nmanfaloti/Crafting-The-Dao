package net.ctd.ctdmod.client.ui.widget;

import java.util.List;
import java.util.function.IntSupplier;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** The steps of a task, one sign each: those done, the current one glowing, and the thread to the next one lighting up. */
public class UiSteps extends UiElement {
    private static final int SPACING = 36;
    private static final int HEIGHT = 16;
    /** Share of the way between two signs left empty around each. */
    private static final float ROOM = 0.27f;

    private final List<UiSkin.Motif> signs;
    private final IntSupplier current;
    private final FloatSupplier progress;

    /** @param progress how far the current step is, from 0 to 1 */
    public UiSteps(List<UiSkin.Motif> signs, IntSupplier current, FloatSupplier progress) {
        this.signs = signs;
        this.current = current;
        this.progress = progress;
        size(SPACING * signs.size(), HEIGHT);
    }

    @Override
    public void render(UiContext context) {
        GuiGraphics graphics = context.graphics();
        int now = current.getAsInt();
        float middle = y() + HEIGHT / 2f;
        for (int i = 0; i < signs.size(); i++) {
            float center = x() + SPACING / 2f + i * SPACING;
            if (i < signs.size() - 1) {
                float filled = i < now ? 1f : i == now ? Mth.clamp(progress.get(), 0f, 1f) : 0f;
                float from = center + ROOM * SPACING;
                float length = (1 - 2 * ROOM) * SPACING;
                UiSkin.fil(graphics, from, middle, from + length, middle, 2, UiTheme.RAIL);
                if (filled > 0) {
                    UiSkin.fil(graphics, from, middle, from + length * filled, middle, 2, UiTheme.PROGRESS);
                }
            }
            if (i == now) {
                int halo = 28 + Math.round(3 * UiSkin.onde(2400, 0));
                UiSkin.lueur(graphics, Math.round(center), Math.round(middle), halo, halo, UiSkin.fade(UiTheme.WARNING, 0.8f));
            }
            int side = i == now ? HEIGHT : 12;
            UiSkin.motif(graphics, signs.get(i), center, middle, side, side,
                    i == now ? UiTheme.HIGHLIGHT : i < now ? UiTheme.PROGRESS : 0x80D8C8A8);
        }
    }
}
