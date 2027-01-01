package net.ctd.ctdmod.village.murim.folk;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;

/**
 * Of a cultivator in a village.
 *
 * @param post the only one they have, if they do not take turns
 */
public record Duty(long village, Optional<BlockPos> place, Optional<String> post) implements Enrolled {
    public static final Codec<Duty> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.LONG.fieldOf("village").forGetter(Duty::village),
            BlockPos.CODEC.optionalFieldOf("place").forGetter(Duty::place),
            Codec.STRING.optionalFieldOf("post").forGetter(Duty::post)).apply(in, Duty::new));

    /** Only passing by: they do not defend it. */
    public boolean isGuest() {
        return place.isEmpty();
    }
}
