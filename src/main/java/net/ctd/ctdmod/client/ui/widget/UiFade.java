package net.ctd.ctdmod.client.ui.widget;

import java.util.List;
import java.util.function.BooleanSupplier;

import javax.annotation.Nullable;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Makes an element appear and disappear smoothly. Unlike {@link UiElement#visibleWhen}, it keeps its room while hidden,
 * so that nothing moves around it.
 */
public class UiFade extends UiElement {
    private static final float DURATION_MS = 600f;

    private final UiElement child;
    private final BooleanSupplier shown;
    private float opacity;
    private long lastMillis;

    public UiFade(UiElement child, BooleanSupplier shown) {
        this.child = child;
        this.shown = shown;
    }

    @Override
    public void measure(Font font) {
        child.measure(font);
        size(child.width(), child.height());
    }

    @Override
    public void setPosition(int x, int y) {
        moveTo(x, y);
        child.setPosition(x, y);
    }

    @Override
    public void render(UiContext context) {
        long now = Util.getMillis();
        float step = Math.min(100, now - lastMillis) / DURATION_MS;
        lastMillis = now;
        opacity = Mth.clamp(opacity + (shown.getAsBoolean() ? step : -step), 0f, 1f);
        UiSkin.avecOpacite(context.graphics(), opacity, () -> child.render(context));
    }

    @Nullable
    @Override
    public List<Component> tooltipAt(double mouseX, double mouseY) {
        return opacity > 0.5f ? child.tooltipAt(mouseX, mouseY) : null;
    }
}
