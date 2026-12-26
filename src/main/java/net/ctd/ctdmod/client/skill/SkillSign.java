package net.ctd.ctdmod.client.skill;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.resources.ResourceLocation;

/** The sign of a skill in a thin frame, dark while it is not learned. */
final class SkillSign extends UiElement {
    static final int SIDE = 18;
    private static final int INSET = 2;

    private final ResourceLocation skill;
    private final boolean known;

    SkillSign(ResourceLocation skill, boolean known) {
        this.skill = skill;
        this.known = known;
        size(SIDE, SIDE);
    }

    @Override
    public void render(UiContext context) {
        UiTheme.drawFrame(context.graphics(), x(), y(), width, height, known ? UiTheme.BORDER_FAINT : UiTheme.SLOT_BORDER, UiTheme.SLOT_BACKGROUND);
        context.graphics().flush(); // The frame may still wait to be drawn
        SkillIcon.draw(context.graphics(), skill, x() + INSET, y() + INSET, SIDE - 2 * INSET, known ? SkillIcon.KNOWN : SkillIcon.UNKNOWN);
    }
}
