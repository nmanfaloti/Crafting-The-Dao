package net.ctd.ctdmod.formation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Whether a player wants to see what formations draw, see {@link FormationMask}.
 *
 * @param masked whether they do not
 * @param time   when they chose it, on the clock of the overworld
 */
public record DisplayChoice(boolean masked, long time) {
    public static final DisplayChoice NONE = new DisplayChoice(false, 0);

    public static final Codec<DisplayChoice> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf("masked").forGetter(DisplayChoice::masked),
            Codec.LONG.fieldOf("time").forGetter(DisplayChoice::time)
    ).apply(instance, DisplayChoice::new));

    public static final StreamCodec<ByteBuf, DisplayChoice> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, DisplayChoice::masked,
            ByteBufCodecs.VAR_LONG, DisplayChoice::time,
            DisplayChoice::new);
}
