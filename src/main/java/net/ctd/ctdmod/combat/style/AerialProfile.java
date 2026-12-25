package net.ctd.ctdmod.combat.style;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;

/** What a style does off the ground. @param strikes its light blows up there, each of them once @param slam the one that brings everybody down */
public record AerialProfile(List<StrikeProfile> strikes, StrikeProfile slam) {
    public static final Codec<AerialProfile> CODEC = RecordCodecBuilder.create(in -> in.group(
            ExtraCodecs.nonEmptyList(StrikeProfile.CODEC.listOf()).fieldOf("strikes").forGetter(AerialProfile::strikes),
            StrikeProfile.CODEC.fieldOf("slam").forGetter(AerialProfile::slam)).apply(in, AerialProfile::new));
}
