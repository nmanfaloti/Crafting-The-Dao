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
        if (runner.isActive() && HiddenParts.areHiddenFrom(runner, context.player())) {
            return;
        }
        if (runner.isActive()) {
            FormationShape shape = runner.shape();
            tooltip.status(Component.translatable(KEY + "active", runner.nameFor(context.player()), shape.describe(),
                    shape.height()));
            runner.addEffectInsight(tooltip);
            runner.fusion().addInsight(tooltip, context.player());
            RuneInsight.addFormation(runner.runes(), context.level(), tooltip);
        } else if (runner.isBreached()) {
            tooltip.status(Component.translatable(KEY + "breached", runner.nameFor(context.player()),
                    runner.breachedSeconds()));
        } else {
            addStopped(runner, tooltip, context);
        }
        if (FormationMask.isMasked(runner, context.player())) {
            tooltip.detail(Component.translatable(KEY + "masked"));
        }
        if (runner.protector().isActive()) {
            tooltip.detail(Component.translatable(KEY + "protected"));
        }
        addEnergy(runner, host, tooltip);
        if (!runner.ownerName().isEmpty()) {
            tooltip.detail(Component.translatable(KEY + "owner", runner.ownerName()));
            tooltip.detail(Component.translatable(KEY + "mastery", runner.ownerLevel().displayName()));
        }
    }

    /** What gives its energy to a formation, and for how long. */
    static void addEnergy(FormationRunner runner, FormationHost host, InsightTooltip tooltip) {
        if (runner.needsFuel()) {
            if (runner.isFedBySource()) {
                tooltip.detail(Component.translatable(KEY + "fed"));
            }
            host.addEnergyInsight(tooltip);
        } else {
            tooltip.detail(Component.translatable(KEY + "no_fuel"));
        }
    }

    private static void addStopped(FormationRunner runner, InsightTooltip tooltip, InsightContext context) {
        tooltip.status(Component.translatable(KEY + "off"));
        Optional<Component> problem = runner.problem();
        if (problem.isPresent()) {
            tooltip.problem(problem.get());
        } else if (runner.canBeUsedBy(context.player())) {
            tooltip.nextStep(Component.translatable(KEY + "open_screen"));
        }
    }
}
