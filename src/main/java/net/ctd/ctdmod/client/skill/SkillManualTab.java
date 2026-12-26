package net.ctd.ctdmod.client.skill;

import net.ctd.ctdmod.api.CTDCreativeTabIds;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.skill.SkillManualItem;
import net.ctd.ctdmod.skill.Skills;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

/** Shows one manual for each skill in the creative tab, instead of a blank one. */
public final class SkillManualTab {
    private SkillManualTab() {
    }

    public static void onBuildTab(BuildCreativeModeTabContentsEvent event) {
        var connection = Minecraft.getInstance().getConnection();
        if (event.getTabKey() != CTDCreativeTabIds.MAIN || connection == null) {
            return;
        }
        event.remove(CTDItems.SKILL_MANUAL.stack(1), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        Skills.all(connection.registryAccess()).forEach(skill -> event.accept(SkillManualItem.of(skill)));
    }
}
