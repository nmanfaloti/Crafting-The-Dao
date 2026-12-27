package net.ctd.ctdmod.client.combat.hud;

import java.util.Optional;
import java.util.stream.IntStream;
import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.skill.SkillIcon;
import net.ctd.ctdmod.client.skill.SkillKeys;
import net.ctd.ctdmod.client.skill.SkillOrb;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.skill.PlayerSkills;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillKnowledge;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** The skills at hand and their keys, beside the bar of life as the techniques are beside the one of Qi. Dark when they cannot be cast. */
final class SkillsPart implements HudPart {
    private static final int RADIUS = 8;
    private static final int APART = 27;
    /** Of the last one, from the middle and the bottom of the screen. */
    private static final int BESIDE = 150;
    private static final int UP = 42;
    /** The number of the set has no disc. */
    private static final int SET_NEARER = 7;

    @Override
    public void draw(Frame frame) {
        // Nothing fits there on a small screen: the techniques already went over the bars
        if (frame.middle() < BESIDE + PlayerSkills.SLOTS * APART) {
            return;
        }
        PlayerSkills skills = SkillKnowledge.of(frame.player());
        // Which set it is, for who has several
        if (IntStream.range(0, PlayerSkills.SETS).filter(set -> !skills.isEmpty(set)).count() > 1) {
            int x = frame.middle() - BESIDE - PlayerSkills.SLOTS * APART + SET_NEARER;
            int y = frame.bottom() - UP;
            frame.writeMiddle(UiSkin.titre(Component.literal(Integer.toString(skills.set() + 1))), x, y - 4, UiTheme.TEXT);
            frame.writeMiddle(Page.small(SkillKeys.setKey()), x, y + RADIUS + 2, UiTheme.TEXT_HINT);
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
        SkillOrb.draw(frame.graphics(), Optional.of(skill), x, y, RADIUS, ready ? SkillIcon.color(skill) : SkillIcon.UNKNOWN, ready ? UiTheme.BORDER : UiTheme.BORDER_FAINT, frame.alpha());
        frame.writeMiddle(Page.small(SkillKeys.castKey(slot)), x, y + RADIUS + 2, ready ? UiTheme.TEXT_TITLE : UiTheme.TEXT_HINT);
    }
}
