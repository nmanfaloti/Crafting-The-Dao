package net.ctd.ctdmod.skill.art.shape;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;

/**
 * When the parts of a shape strike, in ticks.
 *
 * @param delay before the first one
 * @param gap   from one to the next
 * @param warn  how long before it strikes each is announced; never before it left
 */
public record Timing(int delay, int gap, int warn) {
    static final MapCodec<Timing> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("delay", 0).forGetter(Timing::delay),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("gap", 0).forGetter(Timing::gap),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("warn", 20).forGetter(Timing::warn)).apply(in, Timing::new));

    int strikes(int which) {
        return delay + gap * which;
    }

    int warns(int which) {
        return Math.max(0, strikes(which) - warn);
    }
}
