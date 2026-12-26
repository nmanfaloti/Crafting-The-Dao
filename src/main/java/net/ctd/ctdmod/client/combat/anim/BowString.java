package net.ctd.ctdmod.client.combat.anim;

import org.jetbrains.annotations.Nullable;

import net.minecraft.util.Mth;

/**
 * The string of a bow through a movement. It follows the hand that draws it, and trembles once it is let go.
 *
 * @param pull  how far it is drawn at each picture, 0 to 1, an arrow on it; negative when no hand holds it
 * @param shots when it is let go, in seconds
 */
public record BowString(float[] pull, float[] shots) {
    /** Nobody touches it. */
    static final State LOOSE = new State(-1, 0);
    /** Seconds it trembles for, how far aside at first, in blocks, and how fast. */
    private static final float TREMBLES = 0.4f;
    private static final float WIDE = 0.032f;
    private static final float FAST = 95;

    /** What the next bow to be drawn shows: the game does not tell who holds what it draws. */
    private static State shown = LOOSE;

    /** @param pull as above, @param hum how far aside of its place the middle of the string is */
    public record State(float pull, float hum) {
    }

    State at(float time, int before, int after, float part) {
        // from drawn to loose there is nothing in between
        float now = pull[before] < 0 ? -1 : pull[after] < 0 ? pull[before] : Mth.lerp(part, pull[before], pull[after]);
        return now >= 0 ? new State(now, 0) : new State(-1, hum(time));
    }

    private float hum(float time) {
        float hum = 0;
        for (float shot : shots) {
            float since = time - shot;
            hum = since > 0 && since < TREMBLES ? WIDE * (1 - since / TREMBLES) * Mth.cos(FAST * since) : hum;
        }
        return hum;
    }

    @Nullable
    static State mix(@Nullable State from, @Nullable State to, float amount) {
        if (from == null || to == null || from.pull < 0 || to.pull < 0) {
            return amount < 0.5f && from != null ? from : to;
        }
        return new State(Mth.lerp(amount, from.pull, to.pull), 0);
    }

    static void show(@Nullable State now) {
        shown = now == null ? LOOSE : now;
    }

    /** Told once. */
    public static State take() {
        State now = shown;
        shown = LOOSE;
        return now;
    }
}
