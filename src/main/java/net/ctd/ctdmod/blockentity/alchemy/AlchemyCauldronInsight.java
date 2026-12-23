package net.ctd.ctdmod.blockentity.alchemy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.blockentity.component.WorkstationInventory;
import net.ctd.ctdmod.core.definition.CTDRecipeTypes;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.recipe.AlchemyInput;
import net.ctd.ctdmod.recipe.AlchemyRecipe;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * What the alchemy cauldron tells a player looking at it (see {@code docs/specs/lorgnon-tooltip.md}):
 * its state, what blocks it, the next step and what is missing. Uses synced data only.
 */
public final class AlchemyCauldronInsight {
    private static final String KEY = "insight.ctdmod.alchemy_cauldron.";
    /** Partial recipes listed with what they miss, at most. */
    private static final int MAX_CANDIDATES = 2;

    private AlchemyCauldronInsight() {
    }

    public static void fill(AlchemyCauldronEntity cauldron, InsightTooltip tooltip, InsightContext context) {
        WorkstationInventory inventory = cauldron.getInventory();
        RecipeHolder<AlchemyRecipe> recipe = cauldron.getCurrentRecipe();

        addOutput(inventory, tooltip);
        if (cauldron.isRefining()) {
            addRefining(cauldron, recipe, tooltip);
        } else if (inventory.lastInputSlot() < 0) {
            addEmpty(tooltip);
        } else if (recipe == null) {
            addIncomplete(inventory, context.level(), tooltip);
        } else {
            addReady(recipe.value(), context, tooltip);
        }
        addDetails(inventory, recipe, context, tooltip);
    }

    // STATES

    private static void addOutput(WorkstationInventory inventory, InsightTooltip tooltip) {
        ItemStack output = inventory.firstOutput();
        if (!output.isEmpty()) {
            tooltip.status(Component.translatable(KEY + "output", count(output)));
            tooltip.nextStep(Component.translatable(KEY + "collect"));
        }
    }

    private static void addRefining(AlchemyCauldronEntity cauldron, RecipeHolder<AlchemyRecipe> recipe,
            InsightTooltip tooltip) {
        int percent = recipe == null ? 0
                : Math.min(100, Math.round(100f * cauldron.getCraftProgress() / recipe.value().craftTime()));
        tooltip.status(Component.translatable(KEY + "refining", percent));
    }

    private static void addEmpty(InsightTooltip tooltip) {
        tooltip.status(Component.translatable(KEY + "empty"));
        tooltip.nextStep(Component.translatable(KEY + "add_ingredients"));
    }

    /** The inputs match no recipe yet: say so, and what the closest recipes still need. */
    private static void addIncomplete(WorkstationInventory inventory, Level level, InsightTooltip tooltip) {
        tooltip.problem(Component.translatable(KEY + "no_recipe"));
        AlchemyInput input = new AlchemyInput(inventory.inputList(), FluidStack.EMPTY);
        for (Candidate candidate : closestRecipes(input, level)) {
            tooltip.missing(Component.translatable(KEY + "missing",
                    candidate.recipe().result().getHoverName(), missingList(candidate)));
        }
    }

    private static void addReady(AlchemyRecipe recipe, InsightContext context, InsightTooltip tooltip) {
        Optional<Holder.Reference<AlchemyFlame>> flame = AlchemyFlame.under(context.level(), context.pos());
        if (flame.isEmpty()) {
            tooltip.problem(Component.translatable(KEY + "no_flame"));
        } else if (recipe.rank() > flame.get().value().maxRank()) {
            tooltip.problem(Component.translatable(KEY + "flame_too_weak", recipe.rank()));
        } else {
            tooltip.status(Component.translatable(KEY + "ready", recipe.result().getHoverName()));
            tooltip.nextStep(Component.translatable(KEY + "refine"));
        }
    }

    private static void addDetails(WorkstationInventory inventory, RecipeHolder<AlchemyRecipe> recipe,
            InsightContext context, InsightTooltip tooltip) {
        if (recipe != null) {
            tooltip.detail(Component.translatable(KEY + "rank", recipe.value().rank()));
        }
        tooltip.detail(AlchemyFlame.under(context.level(), context.pos())
                .map(flame -> Component.translatable(KEY + "flame", AlchemyFlame.displayName(flame),
                        flame.value().maxRank()))
                .orElse(Component.translatable(KEY + "flame.none")));
        for (ItemStack stack : inventory.inputList()) {
            if (!stack.isEmpty()) {
                tooltip.detail(count(stack));
            }
        }
    }

    // MISSING INGREDIENTS

    private record Candidate(AlchemyRecipe recipe, int[] missing, int totalMissing) {
    }

    /** The recipes the inputs could still complete, those missing the fewest items first. */
    private static List<Candidate> closestRecipes(AlchemyInput input, Level level) {
        List<Candidate> candidates = new ArrayList<>();
        for (RecipeHolder<AlchemyRecipe> holder : level.getRecipeManager().getAllRecipesFor(CTDRecipeTypes.ALCHEMY_TYPE.get())) {
            int[] missing = holder.value().computeMissing(input);
            if (missing != null) {
                int total = 0;
                for (int count : missing) {
                    total += count;
                }
                candidates.add(new Candidate(holder.value(), missing, total));
            }
        }
        return candidates.stream()
                .sorted(Comparator.comparingInt(Candidate::totalMissing))
                .limit(MAX_CANDIDATES)
                .toList();
    }

    /** "1 × Gold Ingot, 2 × Redstone". */
    private static Component missingList(Candidate candidate) {
        MutableComponent list = Component.empty();
        boolean first = true;
        for (int i = 0; i < candidate.missing().length; i++) {
            if (candidate.missing()[i] <= 0) {
                continue;
            }
            if (!first) {
                list.append(", ");
            }
            list.append(Component.translatable(KEY + "count", candidate.missing()[i],
                    ingredientName(candidate.recipe().ingredients().get(i).ingredient())));
            first = false;
        }
        return list;
    }

    private static Component ingredientName(Ingredient ingredient) {
        ItemStack[] items = ingredient.getItems();
        return items.length > 0 ? items[0].getHoverName() : Component.literal("?");
    }

    private static Component count(ItemStack stack) {
        return Component.translatable(KEY + "count", stack.getCount(), stack.getHoverName());
    }
}
