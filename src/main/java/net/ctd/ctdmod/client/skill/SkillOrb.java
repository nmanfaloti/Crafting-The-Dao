package net.ctd.ctdmod.client.skill;

import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.ctd.ctdmod.client.ui.RoundPainter;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

/** The sign of a skill in a disc of the colour of its sect, or an empty disc. */
public final class SkillOrb extends UiElement {
    private static final int NIGHT = 0xF00A0E26;
    /** How much of the colour the disc takes, in its middle and at its edge. */
    private static final float MIDDLE = 0.42f;
    private static final float EDGE = 0.1f;
    /** Side of the sign, for a radius of 1. */
    private static final float SIGN = 1.3f;
    private static final float LINE = 0.7f;
    private static final float DOT = 2;

    private final float radius;
    private final Supplier<Optional<ResourceLocation>> skill;
    private final BooleanSupplier lit;
    private BooleanSupplier chosen = () -> false;
    private BooleanSupplier atHand = () -> false;
    private IntConsumer onPress = button -> { };

    /** @param side of the square it takes, a little more than the disc */
    SkillOrb(int side, float radius, Supplier<Optional<ResourceLocation>> skill, BooleanSupplier lit) {
        this.radius = radius;
        this.skill = skill;
        this.lit = lit;
        size(side, side);
    }

    SkillOrb chosenWhen(BooleanSupplier condition) {
        chosen = condition;
        return this;
    }

    /** Shows a dot on it. */
    SkillOrb atHandWhen(BooleanSupplier condition) {
        atHand = condition;
        return this;
    }

    /** @param action with the button of the mouse */
    SkillOrb onPress(IntConsumer action) {
        onPress = action;
        return this;
    }

    /** @param color of the sign @param edge of the line around it */
    public static void draw(GuiGraphics graphics, Optional<ResourceLocation> skill, float x, float y, float radius, int color, int edge, float alpha) {
        RoundPainter painter = new RoundPainter(graphics, x, y);
        painter.disc(radius, UiSkin.fade(FastColor.ARGB32.lerp(skill.isPresent() ? MIDDLE : 0, NIGHT, color), alpha), UiSkin.fade(FastColor.ARGB32.lerp(EDGE, NIGHT, color), alpha));
        painter.band(radius, radius + LINE, 0, 1, UiSkin.fade(edge, alpha), UiSkin.fade(edge, alpha));
        painter.finish();
        int side = Math.round(radius * SIGN);
        skill.ifPresent(id -> SkillIcon.draw(graphics, id, Math.round(x - side / 2f), Math.round(y - side / 2f), side, UiSkin.fade(color, alpha)));
    }

    @Override
    public void render(UiContext context) {
        float x = x() + width / 2f, y = y() + height / 2f;
        Optional<ResourceLocation> held = skill.get();
        int color = held.isPresent() && lit.getAsBoolean() ? SkillIcon.color(held.get()) : SkillIcon.UNKNOWN;
        boolean hovered = isMouseOver(context.mouseX(), context.mouseY());
        int edge = hovered ? UiTheme.TEXT_TITLE : atHand.getAsBoolean() ? UiTheme.BORDER : UiSkin.fade(color, 0.45f);
        draw(context.graphics(), held, x, y, radius, color, edge, 1);
        RoundPainter over = new RoundPainter(context.graphics(), x, y);
        if (chosen.getAsBoolean()) {
            over.arc(radius + LINE, 1, 0, 1, UiTheme.TEXT_TITLE);
        }
        if (atHand.getAsBoolean()) {
            float aside = radius * 0.75f;
            RoundPainter dot = new RoundPainter(context.graphics(), x + aside, y - aside);
            dot.disc(DOT + 1, NIGHT, NIGHT);
            dot.disc(DOT, UiTheme.PROGRESS, UiTheme.PROGRESS);
        }
        over.finish();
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
