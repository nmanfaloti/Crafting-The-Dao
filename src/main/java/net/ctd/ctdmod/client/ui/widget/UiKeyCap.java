package net.ctd.ctdmod.client.ui.widget;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** A key of the keyboard: it throbs when it should be pressed, and lights up while it is held. */
public class UiKeyCap extends UiElement {
    private static final int PADDING = 9;
    private static final int HEIGHT = 16;

    private final Supplier<Component> key;
    private final BooleanSupplier wanted;
    private final BooleanSupplier held;
    private IntSupplier heldColor = () -> UiTheme.PROGRESS;

    public UiKeyCap(Supplier<Component> key, BooleanSupplier wanted, BooleanSupplier held) {
        this.key = key;
        this.wanted = wanted;
        this.held = held;
    }

    /** Colour while held, e.g. red when the key should be let go. */
    public UiKeyCap heldColor(IntSupplier color) {
        this.heldColor = color;
        return this;
    }

    @Override
    public void measure(Font font) {
        size(font.width(UiSkin.texte(key.get())) + 2 * PADDING, HEIGHT);
    }

    @Override
    public void render(UiContext context) {
        GuiGraphics graphics = context.graphics();
        boolean down = held.getAsBoolean();
        if (wanted.getAsBoolean() && !down) {
            float throb = 0.5f + 0.5f * Mth.sin(Util.getMillis() % 900 / 900f * Mth.TWO_PI);
            UiSkin.lueur(graphics, x() + width / 2, y() + height / 2, width + 24, height + 20,
                    (int) (60 + 130 * throb) << 24 | UiTheme.PROGRESS & 0xFFFFFF);
        }
        float centerX = x() + width / 2f;
        float centerY = y() + height / 2f;
        int color = down ? heldColor.getAsInt() : UiTheme.PROGRESS;
        if (down) {
            UiSkin.lueur(graphics, (int) centerX, (int) centerY, width + 24, height + 20, color);
        }
        UiSkin.motif(graphics, UiSkin.Motif.CAPSULE_FILL, centerX, centerY, width, height, down ? color : UiTheme.SLOT_BACKGROUND);
        UiSkin.motif(graphics, UiSkin.Motif.CAPSULE, centerX, centerY, width, height, color);
        graphics.drawString(context.font(), UiSkin.texte(key.get()), x() + PADDING, y() + 4, down ? 0xFF14122A : UiTheme.TEXT, false);
    }
}
