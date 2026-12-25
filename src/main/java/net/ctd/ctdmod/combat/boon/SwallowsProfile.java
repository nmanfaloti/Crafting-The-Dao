package net.ctd.ctdmod.combat.boon;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.minecraft.util.ExtraCodecs;

/**
 * @param ticks  how long they fly around whoever called them
 * @param flock  how many there are: they all dive at the end
 * @param volley how many answer a blow avoided at the last moment
 * @param reach  how far they find someone, in blocks
 * @param cut    what each of a volley does, and {@code dive} each of the last ones
 */
public record SwallowsProfile(int ticks, int flock, int volley, float reach, StrikeProfile cut, StrikeProfile dive) implements BoonProfile {
    static final MapCodec<SwallowsProfile> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(SwallowsProfile::ticks),
            ExtraCodecs.POSITIVE_INT.fieldOf("flock").forGetter(SwallowsProfile::flock),
            ExtraCodecs.POSITIVE_INT.fieldOf("volley").forGetter(SwallowsProfile::volley),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(SwallowsProfile::reach),
            StrikeProfile.CODEC.fieldOf("cut").forGetter(SwallowsProfile::cut),
            StrikeProfile.CODEC.fieldOf("dive").forGetter(SwallowsProfile::dive)).apply(in, SwallowsProfile::new));

    @Override
    public String kind() {
        return Swallows.KEY;
    }

    @Override
    public Boon begin() {
        return new Swallows(this);
    }
}
