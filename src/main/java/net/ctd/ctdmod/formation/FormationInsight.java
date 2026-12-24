package net.ctd.ctdmod.formation;

import java.util.Optional;

import net.ctd.ctdmod.formation.rune.RuneInsight;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.network.chat.Component;

/**
 * What the centre of a formation tells a player looking at it (see {@code docs/specs/formations-infobulle.md}):
 * whether it runs, what keeps it from starting, and its energy and owner as details. Uses synced data only.
 */
public final class FormationInsight {
    /** Start of the translation keys of the lines. */
    public static final String KEY = "insight.ctdmod.formation.";

    private FormationInsight() {
    }

    public static void fill(FormationRunner runner, FormationHost host, InsightTooltip tooltip,
            InsightContext context) {
        if (runner.isActive()) {
            int side = runner.shape().side();
            tooltip.status(Component.translatable(KEY + "active", runner.displayName(), side, side));
            runner.addEffectInsight(tooltip);
            RuneInsight.addFormation(runner.runes(), context.level(), tooltip);
        } else {
            addStopped(runner, tooltip, context);
        }
        if (runner.protector().isActive()) {
            tooltip.detail(Component.translatable(KEY + "protected"));
        }
        if (runner.needsFuel()) {
            host.addEnergyInsight(tooltip);
        } else {
            tooltip.detail(Component.translatable(KEY + "no_fuel"));
        }
        if (!runner.ownerName().isEmpty()) {
            tooltip.detail(Component.translatable(KEY + "owner", runner.ownerName()));
            tooltip.detail(Component.translatable(KEY + "mastery", runner.ownerLevel().displayName()));
        }
    }

    private static void addStopped(FormationRunner runner, InsightTooltip tooltip, InsightContext context) {
        tooltip.status(Component.translatable(KEY + "off"));
        Optional<Component> problem = runner.problem();
        if (problem.isPresent()) {
            tooltip.problem(problem.get());
        } else if (runner.canBeUsedBy(context.player())) {
            tooltip.nextStep(Component.translatable(KEY + "activate"));
        }
    }
}
