package net.ctd.ctdmod.recipe;

import java.util.List;

import net.ctd.ctdmod.herb.HerbAge;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/**
 * Contents of an alchemy cauldron, as seen by {@link AlchemyRecipe#matches}.
 *
 * @param items the input slots (may contain empty stacks)
 * @param fluid the fluid in the cauldron ({@link FluidStack#EMPTY} until the cauldron gets a tank)
 */
public record AlchemyInput(List<ItemStack> items, FluidStack fluid) implements RecipeInput {
    /** The contents of a cauldron, with herbs as old as they are by now. */
    public static AlchemyInput today(List<ItemStack> items, @Nullable Level level) {
        return new AlchemyInput(level == null ? items
                : items.stream().map(stack -> HerbAge.settle(stack, HerbAge.today(level))).toList(), FluidStack.EMPTY);
    }

    @Override
    public ItemStack getItem(int index) {
        return items.get(index);
    }

    @Override
    public int size() {
        return items.size();
    }
}
