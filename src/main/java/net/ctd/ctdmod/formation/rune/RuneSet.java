package net.ctd.ctdmod.formation.rune;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import net.minecraft.resources.ResourceKey;

/**
 * Runes working together, and what they do to each other. Two runes are in harmony when one nourishes the other, and in
 * conflict when one opposes the other, unless a third one between them settles it: nourished by one of the two, it
 * nourishes the other.
 *
 * @param strengths of each rune, 1 when it is alone
 */
public record RuneSet(Map<ResourceKey<FormationRune>, Float> strengths, List<Pair> harmonies, List<Pair> conflicts) {
    public static final RuneSet EMPTY = new RuneSet(Map.of(), List.of(), List.of());

    /** Two runes, the one that nourishes or opposes first. */
    public record Pair(ResourceKey<FormationRune> from, ResourceKey<FormationRune> to) {
        boolean has(ResourceKey<FormationRune> rune) {
            return from.equals(rune) || to.equals(rune);
        }
    }

    static RuneSet of(Map<ResourceKey<FormationRune>, FormationRune> runes, RuneSupport support) {
        List<Pair> harmonies = new ArrayList<>();
        List<Pair> conflicts = new ArrayList<>();
        runes.forEach((key, rune) -> {
            rune.nourishes().filter(runes::containsKey).ifPresent(other -> harmonies.add(new Pair(key, other)));
            rune.opposes().filter(runes::containsKey).filter(other -> !isSettled(key, other, runes))
                    .ifPresent(other -> conflicts.add(new Pair(key, other)));
        });
        Map<ResourceKey<FormationRune>, Float> strengths = new LinkedHashMap<>();
        for (ResourceKey<FormationRune> key : runes.keySet()) {
            float strength = 1 + support.harmonyBonus() * harmonies.stream().filter(pair -> pair.has(key)).count();
            boolean inConflict = conflicts.stream().anyMatch(pair -> pair.has(key));
            strengths.put(key, inConflict ? strength * support.conflictFactor() : strength);
        }
        return new RuneSet(strengths, harmonies, conflicts);
    }

    private static boolean isSettled(ResourceKey<FormationRune> one, ResourceKey<FormationRune> other,
            Map<ResourceKey<FormationRune>, FormationRune> runes) {
        return leads(one, other, runes) || leads(other, one, runes);
    }

    /** Whether a rune nourishes one of the others that nourishes the last one. */
    private static boolean leads(ResourceKey<FormationRune> from, ResourceKey<FormationRune> to,
            Map<ResourceKey<FormationRune>, FormationRune> runes) {
        Optional<FormationRune> between = runes.get(from).nourishes().map(runes::get);
        return between.flatMap(FormationRune::nourishes).filter(to::equals).isPresent();
    }

    public boolean has(ResourceKey<FormationRune> rune) {
        return strengths.containsKey(rune);
    }

    /** Whether these are its runes, all of them and no other. */
    boolean isExactly(Collection<ResourceKey<FormationRune>> runes) {
        return strengths.keySet().equals(Set.copyOf(runes));
    }
}
