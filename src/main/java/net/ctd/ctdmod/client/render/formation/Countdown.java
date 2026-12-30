package net.ctd.ctdmod.client.render.formation;

import net.ctd.ctdmod.formation.brief.BriefCenter;
import net.minecraft.util.Mth;

/**
 * An edge that goes out clockwise, to show the time that is left.
 *
 * @param front where it begins to, in turns as those of a {@link FormationCircle}
 * @param left  share of it that is still there, 0 to 1
 */
record Countdown(float front, float left) {
    static Countdown of(BriefCenter center, float partialTick) {
        return new Countdown(center.front() / 360 + 0.25f, center.left(partialTick));
    }

    /** Whether the edge is still there at this turn. @param progress how far it is drawn, clockwise from the front */
    boolean has(float turn, float progress) {
        float from = Mth.positiveModulo(turn - front, 1);
        return from >= 1 - left && from <= progress;
    }

    /** Where it is going out now. */
    float head() {
        return front + 1 - left;
    }
}
