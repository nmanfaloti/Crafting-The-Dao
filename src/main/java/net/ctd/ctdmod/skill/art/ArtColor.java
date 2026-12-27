package net.ctd.ctdmod.skill.art;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.codec.StreamCodec;

/** The colours of the Qi of a sect. @param deep of its body @param bright of its edge */
public record ArtColor(int deep, int bright) {
    private static final Codec<Integer> RGB = TextColor.CODEC.xmap(TextColor::getValue, TextColor::fromRgb);
    public static final Codec<ArtColor> CODEC = RecordCodecBuilder.create(in -> in.group(
            RGB.fieldOf("deep").forGetter(ArtColor::deep),
            RGB.fieldOf("bright").forGetter(ArtColor::bright)).apply(in, ArtColor::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, ArtColor> STREAM_CODEC = StreamCodec.of((buf, color) -> {
        buf.writeInt(color.deep);
        buf.writeInt(color.bright);
    }, buf -> new ArtColor(buf.readInt(), buf.readInt()));
}
