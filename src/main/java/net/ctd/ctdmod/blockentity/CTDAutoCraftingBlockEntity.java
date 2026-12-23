package net.ctd.ctdmod.blockentity;

import java.util.function.Supplier;

import net.ctd.ctdmod.recipe.CTDTimedRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A recipe block that crafts by itself: once the contents match a recipe, it counts the recipe's
 * {@link CTDTimedRecipe#craftTime()} and crafts (machines, drying racks...). Clients run the same
 * timer to animate. Call {@link #tickCrafting()} from {@link #tick()}.
 */
public abstract class CTDAutoCraftingBlockEntity<I extends RecipeInput, R extends CTDTimedRecipe<I>>
        extends CTDRecipeBlockEntity<I, R> {

    protected CTDAutoCraftingBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
            Supplier<RecipeType<R>> recipeType) {
        super(type, pos, state, recipeType);
    }

    /**
     * Called on the server when the craft time is reached and the recipe still matches.
     * Must consume the ingredients and produce the result.
     */
    protected abstract void performCraft(RecipeHolder<R> recipe);

    protected void tickCrafting() {
        RecipeHolder<R> recipe = getCurrentRecipe();
        if (recipe == null) {
            return;
        }
        craftProgress++;

        if (!level.isClientSide() && craftProgress >= recipe.value().craftTime()) {
            if (currentRecipeMatches()) {
                performCraft(recipe);
            }
            resetCrafting();
            updateRecipe(); // Chain the next craft if enough ingredients are left
            setChanged();
        }
    }
}
