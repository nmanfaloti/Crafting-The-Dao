package net.ctd.ctdmod.formation.rune.effect;

import java.util.Comparator;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.FormationStrike;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/**
 * Some hits of the formation also hurt the nearest other enemy.
 *
 * @param chance for each hit
 * @param share  of the damage it takes
 * @param blocks how far it can be from the first one
 */
public record StrikeNearbyEffect(float chance, float share, float blocks) implements StrikeEffect {
    private static final Codec<Float> SHARE = Codec.floatRange(0, 1);

    public static final MapCodec<StrikeNearbyEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SHARE.fieldOf("chance").forGetter(StrikeNearbyEffect::chance),
            SHARE.fieldOf("share").forGetter(StrikeNearbyEffect::share),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("blocks").forGetter(StrikeNearbyEffect::blocks)
    ).apply(instance, StrikeNearbyEffect::new));

    @Override
    public MapCodec<StrikeNearbyEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("strike_nearby", RuneEffect.number(chance * strength * 100),
                RuneEffect.number(share * 100));
    }

    @Override
    public void onStrike(ActiveFormation formation, LivingEntity target, float dealt, float power) {
        if (target.getRandom().nextFloat() >= chance * power) {
            return;
        }
        FormationFriends.enemiesAround(formation, target, blocks).stream().filter(enemy -> enemy != target)
                .min(Comparator.comparingDouble(target::distanceToSqr)).ifPresent(enemy -> {
                    enemy.hurt(enemy.damageSources().source(FormationStrike.ECHO), dealt * share);
                    ((ServerLevel) enemy.level()).sendParticles(ParticleTypes.ELECTRIC_SPARK, enemy.getX(),
                            enemy.getY(0.5), enemy.getZ(), 12, 0.3, 0.4, 0.3, 0.1);
                });
    }
}
