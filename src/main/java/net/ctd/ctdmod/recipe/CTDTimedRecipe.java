package net.ctd.ctdmod.recipe;

import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;

/**
 * A recipe that takes a number of ticks to complete inside a crafting block entity.
 *
 * @param <I> the input the recipe is matched against
 */
public interface CTDTimedRecipe<I extends RecipeInput> extends Recipe<I> {
    /** Number of ticks needed to complete the craft. */
    int craftTime();
}
