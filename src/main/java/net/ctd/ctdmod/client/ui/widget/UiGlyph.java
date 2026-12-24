package net.ctd.ctdmod.client.ui.widget;

import java.util.function.BooleanSupplier;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;

/** A small sign (flame, frost...), dim until its condition holds. */
public class UiGlyph extends UiElement {
    private static final int DIM = 0x99000000;

    private final UiSkin.Motif motif;
    private final int color;
    private final BooleanSupplier lit;

    public UiGlyph(UiSkin.Motif motif, int side, int color, BooleanSupplier lit) {
        this.motif = motif;
        this.color = color;
        this.lit = lit;
        size(side, side);
    }

    @Override
    public void render(UiContext context) {
        float centerX = x() + width / 2f;
        float centerY = y() + height / 2f;
        boolean on = lit.getAsBoolean();
        if (on) {
            UiSkin.lueur(context.graphics(), (int) centerX, (int) centerY, width * 2, height * 2, color);
        }
        UiSkin.motif(context.graphics(), motif, centerX, centerY, width, height, on ? color : DIM | color & 0xFFFFFF);
    }
}
