package net.ctd.ctdmod.formation.rune;

import java.util.List;

import net.ctd.ctdmod.formation.rune.effect.RuneEffect;

/** What a running formation does with a rune in one of its slots. */
public record RuneUse(Status status, float strength, List<RuneEffect> effects) {
    public enum Status {
        ACTIVE,
        /** The formation has no use for it. */
        USELESS,
        /** The same rune already works in another slot. */
        DUPLICATE,
        /** Other runes already take all the slots of this level. */
        TOO_MANY,
        /** It is a rare one, and others already work here. */
        TOO_MANY_RARE
    }

    static RuneUse refused(Status status) {
        return new RuneUse(status, 0, List.of());
    }
}
