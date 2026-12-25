package net.ctd.ctdmod.formation.sect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A group a player made to sort their formations. It changes nothing for the formations.
 *
 * @param id never used again for another group of the same player
 */
public record SectGroup(int id, String name) {
    /** Id of the place of the formations that are in no group. */
    public static final int NONE = 0;

    static final Codec<SectGroup> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("id").forGetter(SectGroup::id),
            Codec.STRING.fieldOf("name").forGetter(SectGroup::name)
    ).apply(instance, SectGroup::new));

    public static final StreamCodec<ByteBuf, SectGroup> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SectGroup::id,
            ByteBufCodecs.STRING_UTF8, SectGroup::name,
            SectGroup::new);
}
