package net.ctd.ctdmod.core;

import net.ctd.ctdmod.api.CTDCreativeTabIds;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.items.formation.FormationManuscriptItem;
import net.ctd.ctdmod.items.formation.FormationPlanItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

/** Adds one plan and one manuscript per formation to the main tab, including the formations of datapacks. */
public final class FormationTabContents {
    private FormationTabContents() {
    }

    public static void addPlansAndManuscripts(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().equals(CTDCreativeTabIds.MAIN)) {
            return;
        }
        event.getParameters().holders().lookup(CTDRegistries.FORMATION).ifPresent(formations -> {
            formations.listElementIds().forEach(key -> event.accept(FormationPlanItem.planOf(key)));
            formations.listElementIds().forEach(key -> event.accept(FormationManuscriptItem.of(key)));
        });
    }
}
