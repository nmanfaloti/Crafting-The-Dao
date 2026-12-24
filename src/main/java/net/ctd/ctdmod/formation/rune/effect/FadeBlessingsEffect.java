package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.mixin.MobEffectInstanceAccessor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/**
 * The good effects of the enemies of a formation end sooner.
 *
 * @param share how much faster their time goes
 */
public record FadeBlessingsEffect(float share) implements RuneEffect {
    public static final MapCodec<FadeBlessingsEffect> CODEC = Codec.floatRange(0, 1).fieldOf("share")
            .xmap(FadeBlessingsEffect::new, FadeBlessingsEffect::share);

    @Override
    public MapCodec<FadeBlessingsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("fade_blessings", RuneEffect.number(share * strength * 100));
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        int ticks = CTDMobEffects.ticks(share * strength * formation.efficiency());
        for (LivingEntity enemy : formation.formation().effect().targetsOf(formation)) {
            for (MobEffectInstance blessing : enemy.getActiveEffects()) {
                if (blessing.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) {
                    shorten(blessing, ticks);
                    if (enemy instanceof ServerPlayer player) { // Who sees the time left
                        player.connection.send(new ClientboundUpdateMobEffectPacket(player.getId(), blessing, false));
                    }
                }
            }
        }
    }

    /** The game still ends the effect by itself. */
    private static void shorten(MobEffectInstance blessing, int ticks) {
        MobEffectInstanceAccessor accessor = (MobEffectInstanceAccessor) blessing;
        if (!blessing.isInfiniteDuration()) {
            accessor.ctdmod$setDuration(Math.max(1, blessing.getDuration() - ticks));
        }
        MobEffectInstance hidden = accessor.ctdmod$hiddenEffect();
        if (hidden != null) {
            shorten(hidden, ticks);
        }
    }
}
