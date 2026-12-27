package net.ctd.ctdmod.skill.art.shape;

import java.util.List;

import com.mojang.serialization.Codec;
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
import net.minecraft.util.Mth;

/**
 * A blade of Qi that runs along the ground, through all those it meets.
 *
 * @param width from one tip to the other, in blocks
 * @param speed in blocks each tick
 * @param spread degrees of the whole fan, if there are several
 * @param gap   ticks from one to the next
 */
public record CrescentShape(float width, float range, float speed, int count, float spread, int gap) implements ArtShape {
    public static final String KIND = "crescent";
    public static final MapCodec<CrescentShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("width").forGetter(CrescentShape::width),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(CrescentShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(CrescentShape::speed),
            ExtraCodecs.intRange(1, 16).optionalFieldOf("count", 1).forGetter(CrescentShape::count),
            Codec.FLOAT.optionalFieldOf("spread", 0f).forGetter(CrescentShape::spread),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("gap", 0).forGetter(CrescentShape::gap)).apply(in, CrescentShape::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, CrescentShape> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, CrescentShape::width, ByteBufCodecs.FLOAT, CrescentShape::range, ByteBufCodecs.FLOAT, CrescentShape::speed, ByteBufCodecs.VAR_INT, CrescentShape::count, ByteBufCodecs.FLOAT, CrescentShape::spread, ByteBufCodecs.VAR_INT, CrescentShape::gap, CrescentShape::new);

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void unleash(ArtCast cast) {
        for (int i = 0; i < count; i++) {
            float aside = count == 1 ? 0 : spread * ((float) i / (count - 1) - 0.5f);
            Loose.add(new FlyingCrescent(cast, this, i, cast.heading().yRot(-aside * Mth.DEG_TO_RAD), gap * i));
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "width", width));
    }
}
