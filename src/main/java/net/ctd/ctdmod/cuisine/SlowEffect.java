package net.ctd.ctdmod.cuisine;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Works every few seconds, and counts by the minute. */
abstract class SlowEffect extends MobEffect {
    private static final int PERIOD = 100;
    private static final float MINUTE = 1200;

    SlowEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    /** @param strength the part of what a minute gives for this once */
    abstract void each(LivingEntity body, float strength);

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % PERIOD == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity body, int amplifier) {
        each(body, CTDMobEffects.toPercent(amplifier) * PERIOD / MINUTE);
        return true;
    }
}
