package net.ctd.ctdmod.combat.boon;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.minecraft.util.ExtraCodecs;

/**
 * @param ticks how long it stands
 * @param gains for how many each blow it takes counts, and {@code most} how many it can hold
 * @param power how much stronger what it gives back is for each of them, as a share of {@code back}
 */
public record CircleProfile(int ticks, int gains, int most, float power, StrikeProfile back) implements BoonProfile {
    static final MapCodec<CircleProfile> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(CircleProfile::ticks),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("gains", 1).forGetter(CircleProfile::gains),
            ExtraCodecs.POSITIVE_INT.fieldOf("most").forGetter(CircleProfile::most),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("power").forGetter(CircleProfile::power),
            StrikeProfile.CODEC.fieldOf("back").forGetter(CircleProfile::back)).apply(in, CircleProfile::new));

    @Override
    public String kind() {
        return Circle.KEY;
    }

    @Override
    public Boon begin() {
        return new Circle(this);
    }
}
