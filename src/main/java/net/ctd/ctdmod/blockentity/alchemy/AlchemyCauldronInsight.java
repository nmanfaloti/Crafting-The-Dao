package net.ctd.ctdmod.blockentity.alchemy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.herb.HerbItem;
import net.ctd.ctdmod.herb.HerbAge;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.alchemist.Alchemist;
import net.ctd.ctdmod.alchemy.alchemist.Alchemists;
import net.ctd.ctdmod.alchemy.CauldronTier;
import net.ctd.ctdmod.multiblock.MultiblockInsight;
import net.ctd.ctdmod.multiblock.MultiblockPattern;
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
import net.neoforged.neoforge.common.crafting.SizedIngredient;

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

        addCauldron(cauldron, tooltip);
        if (!cauldron.isAssembled()) {
            addStructure(cauldron, context, tooltip);
            return;
        }
        addOutput(inventory, tooltip);
        if (cauldron.isRefining()) {
            addRefining(cauldron, recipe, tooltip);
        } else if (cauldron.cracks().isRepairing()) {
            tooltip.status(Component.translatable(KEY + "repairing"));
        } else if (cauldron.repairing().isReady()) {
            addRepair(context, tooltip);
        } else if (inventory.lastInputSlot() < 0) {
            addEmpty(cauldron, tooltip);
        } else if (recipe == null) {
            addIncomplete(inventory, context.level(), tooltip);
        } else {
            addReady(cauldron.tier(), recipe.value(), context, tooltip);
        }
        addDetails(inventory, recipe, context, tooltip);
    }

    // CAULDRON

    /** Highest rank, durability and (sneaking) green zone bonus of the cauldron's tier. */
    private static void addCauldron(AlchemyCauldronEntity cauldron, InsightTooltip tooltip) {
        CauldronTier tier = cauldron.tier();
        tooltip.status(Component.translatable(KEY + "max_rank", tier.maxRank()));
        if (tier.wears()) {
            tooltip.status(Component.translatable(KEY + "durability", cauldron.durabilityLeft(), tier.durability()));
            if (cauldron.isWorn()) {
                tier.repair().map(repair -> repair.material().getItems()).filter(items -> items.length > 0)
                        .ifPresent(items -> tooltip.detail(Component.translatable(KEY + "repair_with", items[0].getHoverName())));
            }
        }
        if (tier.greenZoneBonus() > 0) {
            tooltip.detail(Component.translatable(KEY + "green_zone_bonus", Math.round(tier.greenZoneBonus() * 100)));
        }
    }

    /** The structure is not formed: say so, and which block to place next. */
    private static void addStructure(AlchemyCauldronEntity cauldron, InsightContext context, InsightTooltip tooltip) {
        tooltip.problem(Component.translatable(KEY + "structure_incomplete"));
        List<MultiblockPattern.Missing> missing = cauldron.structure().missing(context.level(), context.pos());
        if (!missing.isEmpty()) {
            tooltip.nextStep(MultiblockInsight.missing(missing.get(0)));
            tooltip.nextStep(MultiblockInsight.hologramHint());
            tooltip.nextStep(MultiblockInsight.buildHint());
            if (missing.size() > 1) {
                tooltip.detail(Component.translatable(KEY + "structure_missing_count", missing.size()));
            }
        }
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
        if (cauldron.isFusing()) {
            tooltip.status(Component.translatable(KEY + "fusing"));
            tooltip.nextStep(Component.translatable(KEY + "fuse"));
        } else {
            tooltip.status(Component.translatable(KEY + "refining", percent));
        }
    }

    /** Worn, with the right metal in the pot. */
    private static void addRepair(InsightContext context, InsightTooltip tooltip) {
        if (CauldronRepair.hasFlame(context.level(), context.pos())) {
            tooltip.status(Component.translatable(KEY + "repair_ready"));
            tooltip.nextStep(Component.translatable(KEY + "repair"));
        } else {
            tooltip.problem(Component.translatable("alchemy.ctdmod.repair.no_flame"));
        }
    }

    private static void addEmpty(AlchemyCauldronEntity cauldron, InsightTooltip tooltip) {
        tooltip.status(Component.translatable(KEY + "empty"));
        tooltip.nextStep(Component.translatable(KEY + "add_ingredients"));
        if (cauldron.tier().formedModel().flatMap(CauldronTier.FormedModel::lid).isPresent() && cauldron.getInventory().firstOutput().isEmpty()) {
            tooltip.detail(Component.translatable(KEY + (cauldron.isLidClosed() ? "open_lid" : "close_lid")));
        }
    }

    /** The inputs match no recipe yet: say so, and what the closest recipes still need. */
    private static void addIncomplete(WorkstationInventory inventory, Level level, InsightTooltip tooltip) {
        tooltip.problem(Component.translatable(KEY + "no_recipe"));
        AlchemyInput input = AlchemyInput.today(inventory.inputList(), level);
        List<Candidate> candidates = closestRecipes(input, level);
        for (Candidate candidate : candidates) {
            tooltip.missing(Component.translatable(KEY + "missing",
                    candidate.recipe().result().getHoverName(), missingList(candidate)));
        }
        if (candidates.isEmpty() && input.items().stream().anyMatch(stack -> stack.getItem() instanceof HerbItem
                && HerbAge.of(stack).stage() != HerbStage.ANCESTRAL)) {
            tooltip.nextStep(Component.translatable(KEY + "older_herbs"));
        }
    }

    private static void addReady(CauldronTier tier, AlchemyRecipe recipe, InsightContext context,
            InsightTooltip tooltip) {
        Optional<Holder.Reference<AlchemyFlame>> flame = AlchemyFlame.under(context.level(), context.pos());
        if (recipe.rank() > tier.maxRank()) {
            tooltip.problem(Component.translatable(KEY + "cauldron_too_weak", recipe.rank()));
        } else if (recipe.rank() > Alchemists.of(context.player()).maxRank()) {
            tooltip.problem(Component.translatable("alchemy.ctdmod.alchemist_too_weak", recipe.rank(), Alchemist.levelForRank(recipe.rank())));
        } else if (flame.isEmpty()) {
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
        Alchemist alchemist = Alchemists.of(context.player());
        tooltip.detail(alchemist.xpToNext() > 0
                ? Component.translatable(KEY + "alchemist", alchemist.level(), alchemist.xp(), alchemist.xpToNext())
                : Component.translatable(KEY + "alchemist.max", alchemist.level()));
        if (recipe != null) {
            tooltip.detail(Component.translatable(KEY + "rank", recipe.value().rank()));
            if (alchemist.knows(recipe.id())) {
                tooltip.detail(Component.translatable(KEY + "order", order(recipe.value())));
            }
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

    /** "1 × Gold Ingot, 2 × Redstone"; an ingredient that comes several times in the recipe is counted once. */
    private static Component missingList(Candidate candidate) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        Map<String, Component> names = new HashMap<>();
        for (int i = 0; i < candidate.missing().length; i++) {
            if (candidate.missing()[i] > 0) {
                Component name = ingredientName(candidate.recipe().ingredients().get(i).ingredient());
                counts.merge(name.getString(), candidate.missing()[i], Integer::sum);
                names.put(name.getString(), name);
            }
        }
        MutableComponent list = Component.empty();
        counts.forEach((key, count) -> list.append(list.getSiblings().isEmpty() ? "" : ", ")
                .append(Component.translatable(KEY + "count", count, names.get(key))));
        return list;
    }

    /** "Glowstone > Honeycomb > Lapis", the order of the Fusion. */
    private static Component order(AlchemyRecipe recipe) {
        MutableComponent list = Component.empty();
        for (int i = 0; i < recipe.ingredients().size(); i++) {
            SizedIngredient step = recipe.ingredients().get(i);
            Component name = ingredientName(step.ingredient());
            list.append(i > 0 ? " > " : "")
                    .append(step.count() > 1 ? Component.translatable(KEY + "count", step.count(), name) : name);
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
