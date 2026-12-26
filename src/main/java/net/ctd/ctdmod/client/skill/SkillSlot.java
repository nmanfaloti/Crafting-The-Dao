package net.ctd.ctdmod.client.skill;

import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** A place for a skill at hand, with the key that casts it. */
final class SkillSlot extends UiElement {
    static final int HEIGHT = 40;
    private static final int SIGN = 28;
    private static final int PADDING = 3;
    private static final int KEY_HEIGHT = 12;
    private static final int KEY_MARGIN = 4;
    private static final int TARGET = 0x407BE38F;

    private final KeyMapping key;
    private final Supplier<Optional<ResourceLocation>> skill;
    private final BooleanSupplier awaits;
    private final IntConsumer onPress;

    /** @param awaits whether the player drags a skill @param onPress with the button of the mouse */
    SkillSlot(int width, KeyMapping key, Supplier<Optional<ResourceLocation>> skill, BooleanSupplier awaits, IntConsumer onPress) {
        this.key = key;
        this.skill = skill;
        this.awaits = awaits;
        this.onPress = onPress;
        size(width, HEIGHT);
    }

    @Override
    public void render(UiContext context) {
        GuiGraphics graphics = context.graphics();
        Optional<ResourceLocation> held = skill.get();
        boolean hovered = isMouseOver(context.mouseX(), context.mouseY());
        boolean target = hovered && awaits.getAsBoolean();
        UiTheme.drawFrame(graphics, x(), y(), width, height, target ? UiTheme.GOOD_TEXT : held.isPresent() || hovered ? UiTheme.BORDER : UiTheme.BORDER_FAINT,
                target ? TARGET : UiTheme.SLOT_BACKGROUND);
        held.ifPresentOrElse(
                id -> SkillIcon.draw(graphics, id, x() + (width - SIGN) / 2, y() + (height - SIGN) / 2 + 2, SIGN, SkillIcon.KNOWN),
                () -> {
                    Component empty = Page.small(SkillScreen.text("empty"));
                    graphics.drawString(context.font(), empty, x() + (width - context.font().width(empty)) / 2, y() + (height - UiTheme.LINE_HEIGHT) / 2 + 2, Page.OFF, false);
                });
        Component cap = Page.small(key.getTranslatedKeyMessage());
        UiTheme.drawButton(graphics, x() + PADDING, y() + PADDING, context.font().width(cap) + KEY_MARGIN * 2, KEY_HEIGHT, false, true);
        graphics.drawString(context.font(), cap, x() + PADDING + KEY_MARGIN, y() + PADDING + 2, UiTheme.TEXT_TITLE, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!isMouseOver(mouseX, mouseY)) {
            return false;
        }
        onPress.accept(button);
        return true;
    }
}
