package net.ctd.ctdmod.mixin;

import javax.annotation.Nullable;

import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Gives access to the time an effect lasts. */
@Mixin(MobEffectInstance.class)
public interface MobEffectInstanceAccessor {
    @Accessor("duration")
    void ctdmod$setDuration(int ticks);

    /** A weaker effect of the same kind, which comes back at the end of this one. */
    @Nullable
    @Accessor("hiddenEffect")
    MobEffectInstance ctdmod$hiddenEffect();
}
