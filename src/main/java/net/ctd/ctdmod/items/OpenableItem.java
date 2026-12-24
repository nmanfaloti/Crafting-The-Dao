package net.ctd.ctdmod.items;

import net.minecraft.world.item.ItemStack;

/** An item whose lid opens to show something inside (see the {@code opening} of item looks). */
public interface OpenableItem {
    /**
     * @param time game time, with the part of the tick
     * @return 0 closed, 1 open
     */
    float openness(ItemStack stack, double time);

    /** What is inside, or empty. */
    ItemStack inside(ItemStack stack);
}
