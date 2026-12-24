package net.ctd.ctdmod.client.alchemy;

import net.ctd.ctdmod.alchemy.manual.RecipeManual;
import net.ctd.ctdmod.api.CTDCreativeTabIds;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.recipe.AlchemyRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

/** Shows one scroll for each pill recipe in the alchemy tab, instead of a blank one. */
public final class RecipeScrollTab {
    private static final int LAST_RANK = 4;

    private RecipeScrollTab() {
    }

    public static void onBuildTab(BuildCreativeModeTabContentsEvent event) {
        var connection = Minecraft.getInstance().getConnection();
        if (event.getTabKey() != CTDCreativeTabIds.ALCHEMY || connection == null) {
            return;
        }
        event.remove(CTDItems.RECIPE_SCROLL.stack(1), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        for (RecipeHolder<AlchemyRecipe> recipe : RecipeManual.recipes(connection.getRecipeManager(), 1, LAST_RANK)) {
            event.accept(RecipeManual.scroll(recipe));
        }
    }
}
