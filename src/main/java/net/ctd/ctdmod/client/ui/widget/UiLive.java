package net.ctd.ctdmod.client.ui.widget;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

/** A part of a screen that is built again each time what it shows changes, such as a list. */
public class UiLive<T> extends UiElement {
    private final Supplier<T> value;
    private final Function<T, UiElement> builder;
    @Nullable
    private T shown;
    private UiElement content = new UiSpacer(0, 0);

    /** @param builder makes the element that shows a value */
    public UiLive(Supplier<T> value, Function<T, UiElement> builder) {
        this.value = value;
        this.builder = builder;
    }

    @Override
    public void measure(Font font) {
        T current = value.get();
        if (!Objects.equals(current, shown)) {
            shown = current;
            content = builder.apply(current);
        }
        content.measure(font);
        size(content.width(), content.height());
    }

    @Override
    public void setPosition(int x, int y) {
        moveTo(x, y);
        content.setPosition(x, y);
    }

    @Override
    public void render(UiContext context) {
        content.render(context);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return content.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return content.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return content.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Nullable
    @Override
    public List<Component> tooltipAt(double mouseX, double mouseY) {
        return content.tooltipAt(mouseX, mouseY);
    }
}
