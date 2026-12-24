package net.ctd.ctdmod.mixin;

import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Gives access to the rhythm of a hopper. */
@Mixin(HopperBlockEntity.class)
public interface HopperAccessor {
    /** Ticks before it moves items again, 0 or less if it is waiting for some. */
    @Accessor("cooldownTime")
    int ctdmod$cooldown();

    @Accessor("cooldownTime")
    void ctdmod$setCooldown(int ticks);
}
