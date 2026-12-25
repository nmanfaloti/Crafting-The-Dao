package net.ctd.ctdmod.client.render.formation;

import net.minecraft.util.Mth;

/**
 * The great circle of a kind of formation, linking its runes. To add one: implement this, list it in
 * {@link FormationCircles} and name it in the {@code "look"} of the formation.
 * <p>
 * Distances are in blocks from the centre. Angles are in turns, clockwise from the east seen from above, so the
 * corner runes are at 1/8, 3/8, 5/8 and 7/8.
 */
interface FormationCircle {
    /** Look of the central rune of these formations. */
    RunePicture centerRune();

    /** The line that shows the edge of the zone, some blocks out of the circle. */
    CirclePainter.Line limitLine();

    /** How far the circle itself goes from the centre at most. */
    default float reach(int radius) {
        return radius * Mth.SQRT_OF_TWO + 1;
    }

    /**
     * How high it goes.
     *
     * @param zoneHeight how many blocks over the centre the zone goes up to
     */
    default float height(int zoneHeight) {
        return CirclePainter.LIGHT_HEIGHT;
    }

    /** @param activation from 0 to 1; the parts appear one after the other, and leave in the opposite order */
    void draw(CirclePainter painter, int radius, float activation);

    /** Draws what warns of a danger, also for those who masked the circle. It comes after the rest. */
    default void drawDangers(CirclePainter painter, int radius, int zoneHeight, float activation) {
    }
}
