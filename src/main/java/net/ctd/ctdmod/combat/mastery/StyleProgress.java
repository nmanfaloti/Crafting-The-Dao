package net.ctd.ctdmod.combat.mastery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;

/**
 * What someone has made of a style.
 *
 * @param points since the beginning; they may go past what a level asks while its trial is not won
 */
public record StyleProgress(MasteryLevel level, int points) {
    public static final StyleProgress NONE = new StyleProgress(MasteryLevel.INITIATE, 0);

    public static final Codec<StyleProgress> CODEC = RecordCodecBuilder.create(in -> in.group(
            MasteryLevel.CODEC.fieldOf("level").forGetter(StyleProgress::level),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("points").forGetter(StyleProgress::points)).apply(in, StyleProgress::new));

    public static final StreamCodec<ByteBuf, StyleProgress> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.idMapper(i -> MasteryLevel.values()[i], MasteryLevel::ordinal), StyleProgress::level, ByteBufCodecs.VAR_INT, StyleProgress::points, StyleProgress::new);
}
