package net.ctd.ctdmod.blockentity.formation;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.ctd.ctdmod.blockentity.component.Transition;
import net.ctd.ctdmod.formation.rune.ActiveRunes;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.ctd.ctdmod.formation.rune.RuneCombination;
import net.ctd.ctdmod.formation.rune.RuneSet;
import net.minecraft.resources.ResourceKey;

/**
 * What the runes added to a formation show around it: each part appears and leaves gradually, on its own. Ticked on the
 * client.
 */
public final class RuneSetAnimation {
    private static final int TICKS = 20;

    /** A part linked to one or two slots of the formation. */
    public static final class Part {
        private final Transition shown = new Transition(TICKS);
        private int slot;
        private int otherSlot;

        private Part() {
            shown.restart();
        }

        public int slot() {
            return slot;
        }

        /** Only for the link between two runes. */
        public int otherSlot() {
            return otherSlot;
        }

        /** From 0 to 1. */
        public float shown(float partialTick) {
            return shown.get(partialTick);
        }
    }

    private final Map<ResourceKey<FormationRune>, Part> runes = new HashMap<>();
    private final Map<RuneSet.Pair, Part> harmonies = new HashMap<>();
    private final Map<RuneSet.Pair, Part> conflicts = new HashMap<>();
    private final Map<ResourceKey<RuneCombination>, Part> combinations = new HashMap<>();

    /** @param visible whether the circle is open: the runes come after it */
    void tick(ActiveRunes active, boolean visible) {
        RuneSet set = visible ? active.set() : RuneSet.EMPTY;
        tick(runes, set.strengths().keySet());
        tick(harmonies, set.harmonies());
        tick(conflicts, set.conflicts());
        tick(combinations, visible ? active.combination().stream().toList() : List.of());
        set.strengths().keySet().forEach(rune -> runes.get(rune).slot = active.slotOf(rune));
        set.harmonies().forEach(pair -> place(harmonies.get(pair), pair, active));
        set.conflicts().forEach(pair -> place(conflicts.get(pair), pair, active));
    }

    private static void place(Part link, RuneSet.Pair pair, ActiveRunes active) {
        link.slot = active.slotOf(pair.from());
        link.otherSlot = active.slotOf(pair.to());
    }

    private static <K> void tick(Map<K, Part> parts, Collection<K> present) {
        present.forEach(key -> parts.computeIfAbsent(key, added -> new Part()));
        parts.forEach((key, part) -> part.shown.tick(present.contains(key)));
        parts.values().removeIf(part -> part.shown.isOff());
    }

    public Map<ResourceKey<FormationRune>, Part> runes() {
        return runes;
    }

    /** The links between runes in harmony. */
    public Map<RuneSet.Pair, Part> harmonies() {
        return harmonies;
    }

    /** The links between runes in conflict. */
    public Map<RuneSet.Pair, Part> conflicts() {
        return conflicts;
    }

    public Map<ResourceKey<RuneCombination>, Part> combinations() {
        return combinations;
    }
}
