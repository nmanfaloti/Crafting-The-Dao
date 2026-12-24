package net.ctd.ctdmod.alchemy.pill.effect;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Heals a little every second (Healing Pill). */
public class MendingEffect extends MobEffect {
    private static final int PERIOD = 20;

    public MendingEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xE0475B);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % PERIOD == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        entity.heal(CTDMobEffects.toPercent(amplifier) / 100f);
        return true;
    }
}
