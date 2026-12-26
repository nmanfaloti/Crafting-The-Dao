package net.ctd.ctdmod.combat.foe;

import java.util.List;
import java.util.function.ToIntFunction;

/** Things of which some come more often than others. */
public final class Odds {
    private Odds() {
    }

    /** @param draw from 0 to 1, excluded: the same one always gives the same thing */
    public static <T> T pick(List<T> all, ToIntFunction<T> often, float draw) {
        float left = draw * all.stream().mapToInt(often).sum();
        for (T one : all) {
            left -= often.applyAsInt(one);
            if (left < 0) {
                return one;
            }
        }
        throw new IllegalArgumentException("Nothing can come out of " + all);
    }
}
