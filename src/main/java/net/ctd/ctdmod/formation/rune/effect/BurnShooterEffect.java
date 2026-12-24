package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/**
 * Sets on fire who shot a projectile that the formation repels.
 *
 * @param range the largest distance to the place where the projectile was repelled, in blocks
 */
public record BurnShooterEffect(float seconds, int range) implements RuneEffect {
    public static final MapCodec<BurnShooterEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds").forGetter(BurnShooterEffect::seconds),
            ExtraCodecs.POSITIVE_INT.fieldOf("range").forGetter(BurnShooterEffect::range)
    ).apply(instance, BurnShooterEffect::new));

    @Override
    public MapCodec<BurnShooterEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("burn_shooter", RuneEffect.number(seconds * strength), range);
    }
}
