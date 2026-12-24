package net.ctd.ctdmod.mixin;

import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Gives access to the progress of a brewing stand. */
@Mixin(BrewingStandBlockEntity.class)
public interface BrewingStandAccessor {
    /** Ticks before the potions are ready, or 0. */
    @Accessor("brewTime")
    int ctdmod$brewTime();

    @Accessor("brewTime")
    void ctdmod$setBrewTime(int ticks);
}
