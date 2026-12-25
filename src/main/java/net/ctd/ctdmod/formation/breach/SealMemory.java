package net.ctd.ctdmod.formation.breach;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.RandomSource;

/** The middle of the seal: shows some elements once, one after the other, to choose them again in the same order. */
final class SealMemory {
    static final int NOTHING = -1;
    /** How long an element shows, then nothing. */
    private static final int SHOWN_TICKS = 14;
    private static final int GAP_TICKS = 5;

    private final RandomSource random;
    private final int kinds;
    private final int length;
    private List<Integer> order = List.of();
    private int shownFor;
    private int found;

    /** @param kinds how many different elements there are */
    SealMemory(RandomSource random, int kinds, int length) {
        this.random = random;
        this.kinds = kinds;
        this.length = length;
        restart();
    }

    /** Shows a new order. */
    void restart() {
        List<Integer> drawn = new ArrayList<>();
        for (int i = 0; i < length; i++) {
            drawn.add(random.nextInt(kinds));
        }
        order = List.copyOf(drawn);
        shownFor = 0;
        found = 0;
    }

    void tick() {
        if (isShowing()) {
            shownFor++;
        }
    }

    boolean isShowing() {
        return shownFor < length * (SHOWN_TICKS + GAP_TICKS);
    }

    /** The element that shows now, or {@link #NOTHING}. */
    int shown() {
        return isShowing() && shownFor % (SHOWN_TICKS + GAP_TICKS) < SHOWN_TICKS
                ? order.get(shownFor / (SHOWN_TICKS + GAP_TICKS)) : NOTHING;
    }

    /** Chooses the next element. Returns whether it is the right one. */
    boolean choose(int element) {
        boolean right = order.get(found) == element;
        if (right) {
            found++;
        }
        return right;
    }

    int found() {
        return found;
    }

    int length() {
        return length;
    }

    boolean isComplete() {
        return found >= length;
    }
}
