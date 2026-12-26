package net.ctd.ctdmod.combat.style;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;

/**
 * A technique that goes through the sky: it lands when its blow starts to cut.
 *
 * @param from   when the feet leave the ground, in ticks; {@code top} when they are up there, {@code dive} when they start to fall
 * @param height in blocks, if nothing is above
 * @param reach  how far it goes to fall on someone, in blocks
 * @param ahead  how far it goes with nobody there; back if negative, and then nobody draws it
 */
public record LeapProfile(int from, int top, int dive, float height, float reach, float ahead) {
    public static final Codec<LeapProfile> CODEC = RecordCodecBuilder.create(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("from").forGetter(LeapProfile::from),
            ExtraCodecs.POSITIVE_INT.fieldOf("top").forGetter(LeapProfile::top),
            ExtraCodecs.POSITIVE_INT.fieldOf("dive").forGetter(LeapProfile::dive),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("height").forGetter(LeapProfile::height),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(LeapProfile::reach),
            Codec.FLOAT.fieldOf("ahead").forGetter(LeapProfile::ahead)).apply(in, LeapProfile::new));
}
