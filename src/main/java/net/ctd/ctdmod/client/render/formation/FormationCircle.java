package net.ctd.ctdmod.client.render.formation;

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

    /** How far the circle goes from the centre. */
    float reach(int radius);

    /** How high it goes. */
    default float height() {
        return CirclePainter.LIGHT_HEIGHT;
    }

    /** @param activation from 0 to 1; the parts appear one after the other, and leave in the opposite order */
    void draw(CirclePainter painter, int radius, float activation);
}
