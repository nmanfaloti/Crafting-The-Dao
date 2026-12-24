package net.ctd.ctdmod.items;

import java.util.Optional;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** An item whose 3D look depends on the stack. */
public interface LookSource {
    /** The look of this stack, in {@code item_looks/}. Without it, or without its file, the stack has the look of its item. */
    Optional<ResourceLocation> look(ItemStack stack);
}
