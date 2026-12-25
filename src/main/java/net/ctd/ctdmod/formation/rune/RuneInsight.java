package net.ctd.ctdmod.formation.rune;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.rune.RuneSet.Pair;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** What the tooltips tell about the runes added to a formation. Works on the client. */
public final class RuneInsight {
    private static final String KEY = "insight.ctdmod.rune.";
    /** Runes in a combination that is not a trio. */
    private static final int PAIR = 2;

    private RuneInsight() {
    }

    /** Adds the runes of a formation, for its centre. */
    public static void addFormation(ActiveRunes runes, Level level, InsightTooltip tooltip) {
        runes.combination().ifPresent(combination -> addCombination(combination, level, tooltip));
        RuneSet set = runes.set();
        set.strengths().forEach((rune, strength) -> tooltip.detail(
                Component.translatable(KEY + "strength", name(rune, level), percent(strength))));
        addPairs("harmony", set.harmonies(), level, tooltip);
        addPairs("conflict", set.conflicts(), level, tooltip);
        if (runes.freeSlots() > 0) {
            tooltip.detail(Component.translatable(KEY + "free_slots", runes.freeSlots()));
        }
    }

    private static void addCombination(ResourceKey<RuneCombination> key, Level level, InsightTooltip tooltip) {
        RuneCombination combination = level.registryAccess().registryOrThrow(CTDRegistries.RUNE_COMBINATION).get(key);
        boolean isPair = combination != null && combination.runes().size() == PAIR;
        tooltip.status(Component.translatable(KEY + (isPair ? "perfect_pair" : "combination"),
                RuneCombination.displayName(key)));
        if (combination != null) {
            combination.describe().forEach(tooltip::detail);
        }
    }

    private static void addPairs(String key, List<Pair> pairs, Level level, InsightTooltip tooltip) {
        for (Pair pair : pairs) {
            tooltip.detail(Component.translatable(KEY + key, name(pair.from(), level), name(pair.to(), level)));
        }
    }

    /**
     * Adds what a rune does.
     *
     * @param use what a running formation does with it, or {@code null} if there is none
     */
    public static void addRune(ResourceKey<FormationRune> rune, @Nullable RuneUse use, Level level,
            InsightTooltip tooltip) {
        if (use == null) {
            tooltip.status(name(rune, level));
            tooltip.nextStep(Component.translatable(KEY + "unused"));
        } else if (use.status() == RuneUse.Status.ACTIVE) {
            tooltip.status(Component.translatable(KEY + "strength", name(rune, level), percent(use.strength())));
            use.effects().forEach(effect -> tooltip.detail(effect.describe(use.strength())));
        } else {
            tooltip.status(name(rune, level));
            tooltip.problem(problemOf(use));
        }
    }

    /** Why a formation does not use a rune. */
    public static Component problemOf(RuneUse use) {
        return Component.translatable(KEY + use.status().name().toLowerCase(Locale.ROOT));
    }

    private static int percent(float strength) {
        return Math.round(strength * 100);
    }

    public static Component name(ResourceKey<FormationRune> key, Level level) {
        FormationRune rune = level.registryAccess().registryOrThrow(CTDRegistries.FORMATION_RUNE).get(key);
        return rune == null ? FormationRune.nameOf("formation_rune", key) : rune.displayName(key);
    }
}
