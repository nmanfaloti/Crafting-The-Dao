package net.ctd.ctdmod.cuisine;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** The cold never sets in. */
public class InnerWarmthEffect extends MobEffect {
    public InnerWarmthEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFF9A4A);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity body, int amplifier) {
        body.setTicksFrozen(0);
        return true;
    }
}
