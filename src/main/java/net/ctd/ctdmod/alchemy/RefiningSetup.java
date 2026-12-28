package net.ctd.ctdmod.alchemy;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

import net.ctd.ctdmod.alchemy.flame.FlameInfluence;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;

/**
 * Everything a refining starts from.
 *
 * @param profile        tuning of the game, from the recipe
 * @param requiredTicks  ticks to spend in the green zone (the recipe's craft time)
 * @param rank           pill rank, 1 to 4
 * @param flame          what the flame changes, at any moment
 * @param greenZoneBonus how much wider the cauldron makes the green zone (0.1 = +10 %)
 * @param pos            where the pot is, for the clients to aim at it
 * @param order          the ingredients in the order of the Fusion, with their counts; empty to skip it
 * @param maxPills       pills the alchemist can draw at best; 0 to skip the Opening
 * @param maxGrade       best grade the ingredients allow
 * @param knowsRecipe    which players know the recipe, and so see the order
 */
public record RefiningSetup(RefiningProfile profile, int requiredTicks, int rank, Supplier<FlameInfluence> flame,
        float greenZoneBonus, BlockPos pos, List<ItemStack> order, int maxPills, int maxGrade, Predicate<UUID> knowsRecipe) {
}
