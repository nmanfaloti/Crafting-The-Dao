package net.ctd.ctdmod.client.combat.hud;

import java.util.Optional;
import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.skill.SkillIcon;
import net.ctd.ctdmod.client.skill.SkillKeys;
import net.ctd.ctdmod.client.ui.RoundPainter;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.skill.PlayerSkills;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillKnowledge;
import net.minecraft.resources.ResourceLocation;

/** The skills at hand and their keys, beside the bar of life as the techniques are beside the one of Qi. Dark when they cannot be cast. */
final class SkillsPart implements HudPart {
    private static final int RADIUS = 8;
    private static final int SIDE = 11;
    private static final int APART = 27;
    /** Of the last one, from the middle and the bottom of the screen. */
    private static final int BESIDE = 150;
    private static final int UP = 42;

    @Override
    public void draw(Frame frame) {
        // Nothing fits there on a small screen: the techniques already went over the bars
        if (frame.middle() < BESIDE + (PlayerSkills.SLOTS - 1) * APART + RADIUS) {
            return;
        }
        for (int slot = 0; slot < PlayerSkills.SLOTS; slot++) {
            if (SkillCaster.inSlot(frame.player(), slot).isPresent()) {
                draw(frame, slot, SkillKnowledge.of(frame.player()).at(slot).orElseThrow());
            }
        }
    }

    private static void draw(Frame frame, int slot, ResourceLocation skill) {
        int x = frame.middle() - BESIDE - (PlayerSkills.SLOTS - 1 - slot) * APART;
        int y = frame.bottom() - UP;
        // Being busy lasts an instant: the sign must not blink at each blow
        Optional<SkillCaster.Refusal> refusal = SkillCaster.of(frame.player()).refusal(slot);
        boolean ready = refusal.isEmpty() || refusal.get() == SkillCaster.Refusal.BUSY;
        RoundPainter painter = new RoundPainter(frame.graphics(), x, y);
        int ground = UiSkin.fade(SignPart.GROUND, frame.alpha());
        int edge = UiSkin.fade(ready ? UiTheme.BORDER : UiTheme.BORDER_FAINT, frame.alpha());
        painter.disc(RADIUS, ground, ground);
        painter.band(RADIUS, RADIUS + 0.7f, 0, 1, edge, edge);
        painter.finish();
        SkillIcon.draw(frame.graphics(), skill, x - SIDE / 2, y - SIDE / 2, SIDE, UiSkin.fade(ready ? SkillIcon.KNOWN : SkillIcon.UNKNOWN, frame.alpha()));
        frame.writeMiddle(Page.small(SkillKeys.castKey(slot)), x, y + RADIUS + 2, ready ? UiTheme.TEXT_TITLE : UiTheme.TEXT_HINT);
    }
}
