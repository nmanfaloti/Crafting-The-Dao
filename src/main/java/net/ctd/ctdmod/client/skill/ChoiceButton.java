package net.ctd.ctdmod.client.skill;

import java.util.function.BooleanSupplier;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.resources.ResourceLocation;

/** One of the things a skill can do, by its picture. */
final class ChoiceButton extends UiElement {
    static final int SIDE = 24;
    private static final int PICTURE = 20;

    private final ResourceLocation picture;
    private final BooleanSupplier chosen;
    private final Runnable onPress;

    ChoiceButton(ResourceLocation picture, BooleanSupplier chosen, Runnable onPress) {
        this.picture = picture;
        this.chosen = chosen;
        this.onPress = onPress;
        size(SIDE, SIDE);
    }

    @Override
    public void render(UiContext context) {
        boolean open = chosen.getAsBoolean();
        boolean lit = open || isMouseOver(context.mouseX(), context.mouseY());
        if (open) {
            context.graphics().fill(x(), y(), x() + SIDE, y() + SIDE, UiTheme.BUTTON_HOVER);
            context.graphics().renderOutline(x(), y(), SIDE, SIDE, UiTheme.BORDER);
        }
        int margin = (SIDE - PICTURE) / 2;
        RenderSystem.enableBlend();
        context.graphics().setColor(1, 1, 1, lit ? 1 : 0.7f);
        context.graphics().blit(picture, x() + margin, y() + margin, PICTURE, PICTURE, 0, 0, 1, 1, 1, 1);
        context.graphics().setColor(1, 1, 1, 1);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT || !isMouseOver(mouseX, mouseY)) {
            return false;
        }
        onPress.run();
        return true;
    }
}
