package net.ctd.ctdmod.cuisine;

import net.ctd.ctdmod.toxicity.ToxicityManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Washes the toxicity of pills away little by little: strength = tenths of a point per minute. */
public class CleansingEffect extends SlowEffect {
    public CleansingEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xF6D77A);
    }

    @Override
    void each(LivingEntity body, float strength) {
        if (body instanceof ServerPlayer player) {
            ToxicityManager.add(player, -strength / 10);
        }
    }
}
