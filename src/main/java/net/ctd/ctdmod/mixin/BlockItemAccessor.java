package net.ctd.ctdmod.mixin;

import javax.annotation.Nullable;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** How the block of an item would stand once placed, or {@code null} if it cannot. */
@Mixin(BlockItem.class)
public interface BlockItemAccessor {
    @Nullable
    @Invoker("getPlacementState")
    BlockState ctdmod$placementState(BlockPlaceContext context);
}
