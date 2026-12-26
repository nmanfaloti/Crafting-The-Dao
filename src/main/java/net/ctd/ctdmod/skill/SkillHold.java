package net.ctd.ctdmod.skill;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;

/**
 * A gesture that waits where it takes effect as long as its key is held, then goes on.
 *
 * @param limit   ticks it can wait
 * @param release ticks from there to what comes of letting go
 */
public record SkillHold(int limit, int release) {
    public static final Codec<SkillHold> CODEC = RecordCodecBuilder.create(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("limit").forGetter(SkillHold::limit),
            ExtraCodecs.POSITIVE_INT.fieldOf("release").forGetter(SkillHold::release)
    ).apply(in, SkillHold::new));
}
