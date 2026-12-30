package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.entity.monster.Creeper;

/** To hold back the explosion of a sealed one. */
@Mixin(Creeper.class)
public interface CreeperAccessor {
    @Accessor("swell")
    void ctdmod$setSwell(int swell);
}
