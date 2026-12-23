package net.ctd.ctdmod.alchemy;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

import net.neoforged.neoforge.common.crafting.SizedIngredient;

/**
 * Everything a refining starts from.
 *
 * @param profile        tuning of the game, from the recipe
 * @param requiredTicks  ticks to spend in the green zone (the recipe's craft time)
 * @param rank           pill rank, 1 to 4
 * @param greenZoneBonus how much wider the cauldron makes the green zone (0.1 = +10 %)
 * @param order          the ingredients in the order of the Fusion; empty to skip it
 * @param maxPills       pills the alchemist can draw at best; 0 to skip the Opening
 * @param knowsRecipe    which players know the recipe, and so see the order
 */
public record RefiningSetup(RefiningProfile profile, int requiredTicks, int rank, AlchemyFlame flame,
        float greenZoneBonus, List<SizedIngredient> order, int maxPills, Predicate<UUID> knowsRecipe) {
}
