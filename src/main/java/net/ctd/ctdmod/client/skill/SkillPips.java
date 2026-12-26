package net.ctd.ctdmod.client.skill;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;

/** A short bar for each rank of a skill, lit for those that are reached. */
final class SkillPips extends UiElement {
    private static final int BAR = 12;
    private static final int THICK = 2;
    private static final int GAP = 2;

    private final int reached;
    private final int ranks;

    SkillPips(int reached, int ranks) {
        this.reached = reached;
        this.ranks = ranks;
        size(ranks * (BAR + GAP), UiTheme.LINE_HEIGHT);
    }

    @Override
    public void render(UiContext context) {
        int top = y() + (height - THICK) / 2;
        for (int i = 0; i < ranks; i++) {
            int left = x() + i * (BAR + GAP);
            context.graphics().fill(left, top, left + BAR, top + THICK, i < reached ? UiTheme.PROGRESS : UiTheme.RAIL);
        }
    }
}
