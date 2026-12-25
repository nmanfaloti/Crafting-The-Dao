package net.ctd.ctdmod.formation.rune;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;

/**
 * How the ring of a rune turns around the centre of a formation.
 *
 * @param turnTicks for a whole turn
 * @param steps     jumps it makes in a turn, or 0 when it never stops
 */
public record RuneMotion(int turnTicks, int steps) {
    static final RuneMotion DEFAULT = new RuneMotion(700, 0);
    static final Codec<RuneMotion> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("turn_ticks").forGetter(RuneMotion::turnTicks),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("steps", 0).forGetter(RuneMotion::steps)
    ).apply(instance, RuneMotion::new));

    /** Share of a turn it made at a time of the game, from 0 to 1. */
    public float turn(long time, float partialTick) {
        float turn = (time % turnTicks + partialTick) / turnTicks;
        return steps == 0 ? turn : Mth.floor(turn * steps) / (float) steps;
    }
}
