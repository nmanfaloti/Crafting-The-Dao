package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/**
 * Slows the enemies the formation hits.
 *
 * @param share of their speed they lose
 */
public record SlowEffect(float share, float seconds) implements StrikeEffect {
    public static final MapCodec<SlowEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.floatRange(0, 1).fieldOf("share").forGetter(SlowEffect::share),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds").forGetter(SlowEffect::seconds)
    ).apply(instance, SlowEffect::new));

    @Override
    public MapCodec<SlowEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("slow", RuneEffect.number(share * strength * 100), RuneEffect.number(seconds));
    }

    @Override
    public void onStrike(ActiveFormation formation, LivingEntity target, float dealt, float power) {
        CTDMobEffects.give(target, CTDMobEffects.SLOWED, share * power, CTDMobEffects.ticks(seconds));
    }
}
