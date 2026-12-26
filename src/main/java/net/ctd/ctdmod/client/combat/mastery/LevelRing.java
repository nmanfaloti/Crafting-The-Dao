package net.ctd.ctdmod.client.combat.mastery;

import net.ctd.ctdmod.client.ui.RoundPainter;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.combat.mastery.MasteryRules;
import net.ctd.ctdmod.combat.mastery.StyleProgress;
import net.minecraft.util.Mth;

/** How far someone is in a style, as arcs around its sign: one for each level, clockwise from the top, and the one they are on fills up. */
public final class LevelRing {
    public static final int LIT = 0xFFFFD678;
    private static final int EMPTY = 0xEB1E1E34;
    private static final int COUNT = MasteryLevel.values().length;
    private static final float TOP = -0.25f;
    /** Between two arcs, in turns. */
    private static final float GAP = 0.013f;

    private LevelRing() {
    }

    /** How much of the arc of a level is lit, 0 to 1: whole once the next one is reached, or at the end of the way. */
    public static float share(MasteryRules rules, StyleProgress progress, MasteryLevel arc) {
        MasteryLevel next = arc.next();
        if (arc != progress.level() || next == null) {
            return progress.level().reaches(arc) ? 1 : 0;
        }
        int from = rules.asks(arc);
        return Mth.clamp((progress.points() - from) / (float) Math.max(1, rules.asks(next) - from), 0, 1);
    }

    /** @param radius of the middle of the arcs, in pixels */
    public static void draw(RoundPainter painter, float radius, float width, MasteryRules rules, StyleProgress progress, float alpha) {
        for (MasteryLevel level : MasteryLevel.values()) {
            arc(painter, radius, width, level, 1, UiSkin.fade(EMPTY, alpha));
            float share = share(rules, progress, level);
            if (share > 0) {
                arc(painter, radius, width, level, share, UiSkin.fade(LIT, alpha));
            }
        }
    }

    static void arc(RoundPainter painter, float radius, float width, MasteryLevel level, float share, int color) {
        float from = TOP + (float) level.ordinal() / COUNT + GAP;
        painter.band(radius - width / 2, radius + width / 2, from, from + (1f / COUNT - 2 * GAP) * share, color, color);
    }
}
