package net.ctd.ctdmod.combat.style;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;

/** A great blow that ends a string of light ones, instead of the usual heavy one. @param after how many of them it takes, at least */
public record Ender(int after, StrikeProfile blow) {
    public static final Codec<Ender> CODEC = RecordCodecBuilder.create(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("after").forGetter(Ender::after),
            StrikeProfile.CODEC.fieldOf("blow").forGetter(Ender::blow)).apply(in, Ender::new));
}
