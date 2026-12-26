package net.ctd.ctdmod.client.combat.hud;

import net.ctd.ctdmod.client.combat.mastery.MasteryLines;
import net.ctd.ctdmod.combat.style.CombatStyles;

/** What the fight brings to the mastery of the style, over the bar of Qi. */
final class MasteryPart implements HudPart {
    /** Higher where the techniques are already over it. */
    private static final int NARROW_TOP = 78;
    /** Above the toxicity. */
    private static final int TOP = 69;

    @Override
    public void draw(Frame frame) {
        MasteryLines.draw(frame.graphics(), frame.player(), CombatStyles.of(frame.player()), frame.middle() + Frame.SIDE_FAR, frame.bottom() - (frame.narrow() ? NARROW_TOP : TOP), frame.alpha());
    }
}
