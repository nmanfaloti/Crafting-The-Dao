package net.ctd.ctdmod.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** How long someone has rested since their last blow: the weapons that follow a style have a rhythm of their own. */
@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor("attackStrengthTicker")
    void ctdmod$setAttackStrengthTicker(int ticks);
}
