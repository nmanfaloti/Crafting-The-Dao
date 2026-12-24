package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/**
 * The formation goes on for a while once it has no crystal left.
 *
 * @param seconds how long
 * @param every   seconds from one time to the next, or 0 if each crystal that ends gives it again
 */
public record OutlastEffect(int seconds, int every) implements RuneEffect {
    public static final MapCodec<OutlastEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(OutlastEffect::seconds),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("every").forGetter(OutlastEffect::every)
    ).apply(instance, OutlastEffect::new));

    @Override
    public MapCodec<OutlastEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        String time = RuneEffect.number(seconds * strength);
        return every == 0 ? RuneEffect.line("outlast.always", time)
                : RuneEffect.line("outlast", time, RuneEffect.number(every / 60f));
    }
}
