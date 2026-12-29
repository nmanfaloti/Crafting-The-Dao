package net.ctd.ctdmod.cuisine;

import net.ctd.ctdmod.data.ReserveQi;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Qi comes back little by little: strength = % of the reserve per minute. */
public class QiSpringEffect extends SlowEffect {
    public QiSpringEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x6FE0B8);
    }

    @Override
    void each(LivingEntity body, float strength) {
        if (body instanceof ServerPlayer player) {
            ReserveQi.rendre(player, ReserveQi.max(player) * strength / 100);
        }
    }
}
