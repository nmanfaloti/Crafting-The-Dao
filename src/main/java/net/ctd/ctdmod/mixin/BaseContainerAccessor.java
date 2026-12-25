package net.ctd.ctdmod.mixin;

import net.minecraft.world.LockCode;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Tells whether a chest is locked. The game only offers a check that also warns a player. */
@Mixin(BaseContainerBlockEntity.class)
public interface BaseContainerAccessor {
    @Accessor("lockKey")
    LockCode ctdmod$getLockKey();
}
