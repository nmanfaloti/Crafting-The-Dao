package net.ctd.ctdmod.client.ui.widget;

import net.ctd.ctdmod.client.ui.UiContext;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** A text that does something when it is clicked, underlined while the mouse is over it. */
public class UiLink extends UiLabel {
    private final Runnable onPress;
    private final boolean[] hovered;

    public UiLink(Component text, Runnable onPress) {
        this(text, onPress, new boolean[1]);
    }

    private UiLink(Component text, Runnable onPress, boolean[] hovered) {
        super(() -> hovered[0] ? text.copy().withStyle(ChatFormatting.UNDERLINE) : text);
        this.onPress = onPress;
        this.hovered = hovered;
    }

    @Override
    public void render(UiContext context) {
        hovered[0] = isMouseOver(context.mouseX(), context.mouseY());
        super.render(context);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || !isMouseOver(mouseX, mouseY)) {
            return false;
        }
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
        onPress.run();
        return true;
    }
}
