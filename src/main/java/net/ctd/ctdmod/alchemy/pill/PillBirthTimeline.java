package net.ctd.ctdmod.alchemy.pill;

/**
 * When each thing happens as a pill comes out of the pot, in ticks. All pills start alike: they shrink beat after beat,
 * and every two beats comes a threshold. Either the pill stops there, refined, or it goes on and shows a better grade.
 * Until then nothing may tell the grade, so the ticks before a threshold are the same for all.
 */
public final class PillBirthTimeline {
    /** The pill springs out of the pot. */
    public static final int BURST = 10;
    /** It floats, at its biggest. */
    public static final int RISEN = 26;
    /** Ticks the colour takes to wrap the refined pill. */
    public static final int WRAP = 32;
    /** Ticks it takes to go back into the pot. */
    public static final int LANDING = 22;

    private static final int FIRST_BEAT = RISEN + 6;
    /** Ticks after each beat; longer before a threshold, and once the storm is there to be seen. */
    private static final int[] AFTER_BEAT = {11, 11, 11, 22, 14, 24, 24, 36, 56, 56};

    private PillBirthTimeline() {
    }

    /** Times a pill of this grade shrinks. */
    public static int beats(int grade) {
        return 2 + 2 * grade;
    }

    public static int beatAt(int beat) {
        int at = FIRST_BEAT;
        for (int i = 0; i < beat; i++) {
            at += AFTER_BEAT[i];
        }
        return at;
    }

    /** When a pill shows that it is at least of this grade (from the second one). */
    public static int revealAt(int grade) {
        return beatAt(beats(grade - 1));
    }

    /** When a pill of this grade stops shrinking. */
    public static int refinedAt(int grade) {
        return beatAt(beats(grade));
    }

    /** When the colour that wraps it opens: its grade is known for good. */
    public static int openAt(int grade) {
        return refinedAt(grade) + WRAP - 5;
    }

    public static int length(int grade) {
        return refinedAt(grade) + WRAP + LANDING;
    }
}
