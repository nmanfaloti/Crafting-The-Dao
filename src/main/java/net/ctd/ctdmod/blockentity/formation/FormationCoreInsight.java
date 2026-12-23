package net.ctd.ctdmod.blockentity.formation;

import java.util.Optional;

import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * What a formation core tells a player looking at it (see {@code docs/specs/formations-infobulle.md}):
 * whether it runs, what keeps it from starting, and its fuel and owner as details. Uses synced data only.
 */
public final class FormationCoreInsight {
    private static final String KEY = "insight.ctdmod.formation_core.";

    private FormationCoreInsight() {}

    public static void fill(FormationCoreEntity core, InsightTooltip tooltip, InsightContext context) {
        if (core.shape() != null) {
            int side = core.shape().side();
            tooltip.status(Component.translatable(KEY + "active", core.formationName(), side, side));
        } else {
            addStopped(core, tooltip, context);
        }
        addDetails(core, tooltip);
    }

    private static void addStopped(FormationCoreEntity core, InsightTooltip tooltip, InsightContext context) {
        tooltip.status(Component.translatable(KEY + "off"));
        Optional<Component> problem = core.problem();
        if (problem.isPresent()) {
            tooltip.problem(problem.get());
        } else if (core.canBeUsedBy(context.player())) {
            tooltip.nextStep(Component.translatable(KEY + "activate"));
        }
    }

    private static void addDetails(FormationCoreEntity core, InsightTooltip tooltip) {
        tooltip.detail(Component.translatable(KEY + "time_left", core.minutesLeft()));
        ItemStack fuel = core.fuel();
        if (!fuel.isEmpty()) {
            tooltip.detail(Component.translatable(KEY + "fuel", fuel.getCount(), fuel.getHoverName(),
                    ItemGrade.fromLevel(GradedItemStack.getGradeFromStack(fuel)).displayName()));
        }
        if (!core.ownerName().isEmpty()) {
            tooltip.detail(Component.translatable(KEY + "owner", core.ownerName()));
            tooltip.detail(Component.translatable(KEY + "mastery", core.ownerLevel().displayName()));
        }
    }
}
