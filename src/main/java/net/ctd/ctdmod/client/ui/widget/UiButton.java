package net.ctd.ctdmod.client.ui.widget;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** A clickable button in the mod's style, with a label that may change and an optional condition. */
public class UiButton extends UiElement {
    private final Supplier<Component> label;
    private final Runnable onPress;
    private BooleanSupplier enabled = () -> true;
    private BooleanSupplier picked = () -> false;
    private int color = UiTheme.TEXT;

    public UiButton(int width, int height, Supplier<Component> label, Runnable onPress) {
        this.label = label;
        this.onPress = onPress;
        size(width, height);
    }

    public UiButton(int width, int height, Component label, Runnable onPress) {
        this(width, height, () -> label, onPress);
    }

    /** The button only reacts while the condition holds, and looks greyed out otherwise. */
    public UiButton enabledWhen(BooleanSupplier condition) {
        this.enabled = condition;
        return this;
    }

    /** The button looks pressed in while the condition holds: it is what was chosen. */
    public UiButton pickedWhen(BooleanSupplier condition) {
        this.picked = condition;
        return this;
    }

    /** Colour of the label while the button is enabled. */
    public UiButton color(int color) {
        this.color = color;
        return this;
    }

    public boolean isEnabled() {
        return enabled.getAsBoolean();
    }

    @Override
    public void render(UiContext context) {
        boolean active = isEnabled();
        boolean hovered = active && isMouseOver(context.mouseX(), context.mouseY());
        UiTheme.drawButton(context.graphics(), x(), y(), width, height, hovered || picked.getAsBoolean(), active);
        Component text = label.get();
        int textX = x() + (width - context.font().width(text)) / 2;
        int textY = y() + (height - UiTheme.LINE_HEIGHT) / 2 + 1;
        context.graphics().drawString(context.font(), text, textX, textY, active ? color : UiTheme.TEXT_DISABLED, active);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || !isEnabled() || !isMouseOver(mouseX, mouseY)) {
            return false;
        }
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
        onPress.run();
        return true;
    }
}
