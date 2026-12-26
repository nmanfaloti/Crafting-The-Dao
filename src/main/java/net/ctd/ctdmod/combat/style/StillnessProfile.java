package net.ctd.ctdmod.combat.style;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;

/**
 * A technique that waits to be attacked: as long as its blow is told to cut, whatever a weapon can stop is stopped, and answered.
 *
 * @param reach   how near whoever attacks has to be for the answer to touch them, in blocks
 * @param riposte the answer: nothing guards from it
 */
public record StillnessProfile(float reach, StrikeProfile riposte) {
    public static final Codec<StillnessProfile> CODEC = RecordCodecBuilder.create(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(StillnessProfile::reach),
            StrikeProfile.CODEC.fieldOf("riposte").forGetter(StillnessProfile::riposte)).apply(in, StillnessProfile::new));

    StillnessProfile times(float power) {
        return new StillnessProfile(reach, riposte.with(riposte.posture() * power, riposte.force() * power));
    }
}
