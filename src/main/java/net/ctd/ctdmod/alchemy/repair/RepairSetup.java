package net.ctd.ctdmod.alchemy.repair;

import java.util.function.Supplier;

import net.ctd.ctdmod.alchemy.flame.FlameInfluence;
import net.minecraft.world.item.ItemStack;

/**
 * Everything a repair starts from.
 *
 * @param flame          what the flame changes, at any moment
 * @param greenZoneBonus how much wider the zones are (0.1 = +10 %)
 * @param material       what is in the pot, with how many there are
 * @param durability     points left to the cauldron
 * @param maxDurability  points it has when new
 */
public record RepairSetup(RepairProfile profile, Supplier<FlameInfluence> flame, float greenZoneBonus, ItemStack material,
        int durability, int maxDurability) {
}
