package net.ctd.ctdmod.client.guide;

import java.util.List;

import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.items.formation.FormationPlanItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

/** Finds how to craft the plans, in the recipes the client knows. */
final class PlanRecipes {
    private PlanRecipes() {
    }

    /** What the plan of a formation is made of, or nothing if it cannot be crafted. */
    static List<Ingredient> ingredientsOf(ResourceKey<Formation> formation) {
        ClientLevel level = Minecraft.getInstance().level;
        return level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream().map(RecipeHolder::value)
                .filter(recipe -> formation.equals(
                        FormationPlanItem.formationOf(recipe.getResultItem(level.registryAccess()))))
                .findFirst()
                .map(recipe -> recipe.getIngredients().stream().filter(ingredient -> !ingredient.isEmpty()).toList())
                .orElse(List.of());
    }
}
