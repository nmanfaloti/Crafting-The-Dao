package net.ctd.ctdmod.skill.art.shape;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * What a part of a shape does besides hurting.
 *
 * @param push away, in blocks per tick
 * @param lift up, in blocks per tick
 * @param scar how deep the ground breaks, in blocks
 */
public record Blow(float push, float lift, float scar) {
    static final MapCodec<Blow> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Codec.FLOAT.optionalFieldOf("push", 0f).forGetter(Blow::push),
            Codec.FLOAT.optionalFieldOf("lift", 0f).forGetter(Blow::lift),
            Codec.floatRange(0, 8).optionalFieldOf("scar", 0f).forGetter(Blow::scar)).apply(in, Blow::new));

    boolean isFelt() {
        return push != 0 || lift != 0;
    }
}
