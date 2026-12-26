package net.ctd.ctdmod.combat.boon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.minecraft.util.ExtraCodecs;

/**
 * @param ticks  how long the blows leave shadows, if they are not sent before
 * @param most   how many shadows there may be
 * @param reach  how far they look for someone when the one they were left around is dead, in blocks
 * @param cut    what all of them do to the same one: fewer do their share of it
 * @param finale the gesture that sends them; they strike when its blow would
 */
public record ShadowsProfile(int ticks, int most, float reach, StrikeProfile cut, TechniqueProfile finale) implements BoonProfile {
    static final MapCodec<ShadowsProfile> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(ShadowsProfile::ticks),
            ExtraCodecs.POSITIVE_INT.fieldOf("most").forGetter(ShadowsProfile::most),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(ShadowsProfile::reach),
            StrikeProfile.CODEC.fieldOf("cut").forGetter(ShadowsProfile::cut),
            // a technique may leave a boon, that ends by a technique
            Codec.lazyInitialized(() -> TechniqueProfile.CODEC).fieldOf("finale").forGetter(ShadowsProfile::finale)).apply(in, ShadowsProfile::new));

    @Override
    public String kind() {
        return Shadows.KEY;
    }

    @Override
    public Boon begin() {
        return new Shadows(this);
    }
}
