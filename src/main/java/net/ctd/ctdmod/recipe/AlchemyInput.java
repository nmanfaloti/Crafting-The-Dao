package net.ctd.ctdmod.recipe;

import java.util.List;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Contents of an alchemy cauldron, as seen by {@link AlchemyRecipe#matches}.
 *
 * @param items the input slots (may contain empty stacks)
 * @param fluid the fluid in the cauldron ({@link FluidStack#EMPTY} until the cauldron gets a tank)
 */
public record AlchemyInput(List<ItemStack> items, FluidStack fluid) implements RecipeInput {
    @Override
    public ItemStack getItem(int index) {
        return items.get(index);
    }

    @Override
    public int size() {
        return items.size();
    }
}
