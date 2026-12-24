package net.ctd.ctdmod.items;

import net.minecraft.world.item.ItemStack;

/** An item whose aura depends on the stack. */
public interface AuraSource {
    /** How strong the aura is: the level of an {@link ItemGrade}, or 0 for none. */
    int auraLevel(ItemStack stack);
}
