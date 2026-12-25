package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;

/** Each enemy a storm kills gives back a part of the Qi paid for the series, or of the time to gather again. */
public record SoonerPerKillEffect(float share, float max) implements RuneEffect {
    public static final MapCodec<SoonerPerKillEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.floatRange(0, 1).fieldOf("share").forGetter(SoonerPerKillEffect::share),
            Codec.floatRange(0, 1).fieldOf("max").forGetter(SoonerPerKillEffect::max)
    ).apply(instance, SoonerPerKillEffect::new));

    @Override
    public MapCodec<SoonerPerKillEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("sooner_per_kill", RuneEffect.number(share * strength * 100),
                RuneEffect.number(max * 100));
    }
}
