package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.entity.LivingEntity;

/** How long someone has rested since their last blow: what strikes for them does not tire their arm. */
@Mixin(LivingEntity.class)
public interface AttackStrengthAccessor {
    @Accessor("attackStrengthTicker")
    int ctdmod$attackStrengthTicker();
}
