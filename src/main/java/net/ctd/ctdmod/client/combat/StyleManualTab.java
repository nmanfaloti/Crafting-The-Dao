package net.ctd.ctdmod.client.combat;

import net.ctd.ctdmod.api.CTDCreativeTabIds;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.StyleManualItem;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

/** Shows one manual for each style in the creative tab, instead of a blank one. */
public final class StyleManualTab {
    private StyleManualTab() {
    }

    public static void onBuildTab(BuildCreativeModeTabContentsEvent event) {
        var connection = Minecraft.getInstance().getConnection();
        if (event.getTabKey() != CTDCreativeTabIds.MAIN || connection == null) {
            return;
        }
        event.remove(CTDItems.STYLE_MANUAL.stack(1), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        CombatStyles.learnable(connection.registryAccess()).forEach(style -> event.accept(StyleManualItem.of(style)));
    }
}
