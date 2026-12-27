package net.ctd.ctdmod.skill.art.shape;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.feat.Loose;
import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.skill.art.ArtShape;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;

/**
 * A blade of Qi that runs along the ground, through all those it meets.
 *
 * @param width from one tip to the other, in blocks
 * @param speed in blocks each tick
 */
public record CrescentShape(float width, float range, float speed) implements ArtShape {
    public static final String KIND = "crescent";
    public static final MapCodec<CrescentShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("width").forGetter(CrescentShape::width),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(CrescentShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(CrescentShape::speed)).apply(in, CrescentShape::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, CrescentShape> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, CrescentShape::width, ByteBufCodecs.FLOAT, CrescentShape::range, ByteBufCodecs.FLOAT, CrescentShape::speed, CrescentShape::new);

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void unleash(ArtCast cast) {
        Loose.add(new FlyingCrescent(cast, this));
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "width", width));
    }
}
