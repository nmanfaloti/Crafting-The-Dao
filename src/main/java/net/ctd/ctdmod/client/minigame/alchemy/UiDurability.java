package net.ctd.ctdmod.client.minigame.alchemy;

import java.util.function.IntSupplier;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;

/** The durability of a cauldron, one notch for each point; those just given back shine. */
class UiDurability extends UiElement {
    private static final int NOTCH = 9;
    private static final int GAP = 2;
    private static final int THICKNESS = 5;
    private static final float SHINE_MS = 900f;

    private final IntSupplier left;
    private final IntSupplier max;
    private int shown = -1;
    private int firstNew;
    private long gainedAt;

    UiDurability(IntSupplier left, IntSupplier max) {
        this.left = left;
        this.max = max;
    }

    @Override
    public void measure(Font font) {
        size(max.getAsInt() * (NOTCH + GAP) - GAP, THICKNESS + 2);
    }

    @Override
    public void render(UiContext context) {
        int now = left.getAsInt();
        if (now != shown) {
            firstNew = shown < 0 ? now : shown;
            gainedAt = Util.getMillis();
            shown = now;
        }
        float shine = Math.max(0, 1 - (Util.getMillis() - gainedAt) / SHINE_MS);
        for (int i = 0; i < max.getAsInt(); i++) {
            int left = x() + i * (NOTCH + GAP);
            boolean isNew = i >= firstNew && i < now;
            if (isNew && shine > 0) {
                UiSkin.lueur(context.graphics(), left + NOTCH / 2, y() + 1 + THICKNESS / 2, Math.round(24 * shine), Math.round(18 * shine), UiTheme.PROGRESS);
            }
            context.graphics().fill(left, y() + 1, left + NOTCH, y() + 1 + THICKNESS,
                    i >= now ? UiTheme.RAIL : isNew && shine > 0 ? UiTheme.HIGHLIGHT : UiTheme.PROGRESS);
        }
    }
}
