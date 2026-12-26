package net.ctd.ctdmod.combat.style;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;

/**
 * A blow that has to be gathered: let go too early, it is worth little.
 *
 * @param full  ticks it takes to have all its strength
 * @param most  ticks after which it goes by itself
 * @param least the share of its strength it has if it is not held at all
 */
public record GatherProfile(int full, int most, float least) {
    public static final Codec<GatherProfile> CODEC = RecordCodecBuilder.create(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("full").forGetter(GatherProfile::full),
            ExtraCodecs.POSITIVE_INT.fieldOf("most").forGetter(GatherProfile::most),
            Codec.floatRange(0, 1).fieldOf("least").forGetter(GatherProfile::least)).apply(in, GatherProfile::new));

    /** The share of its strength it has once held for so many ticks. */
    public float share(int held) {
        return least + (1 - least) * Math.min(1, (float) held / full);
    }
}
