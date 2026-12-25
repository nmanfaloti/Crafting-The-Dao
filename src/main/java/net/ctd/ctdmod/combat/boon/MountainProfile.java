package net.ctd.ctdmod.combat.boon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.minecraft.util.ExtraCodecs;

/**
 * @param ticks   how long the body is a mountain, if it is not let go before
 * @param suffers share of the damage that goes through
 * @param most    how many blows it keeps, at most
 * @param gives   what each of them adds to the end, as a share of it
 * @param finale  what gives them all back
 */
public record MountainProfile(int ticks, float suffers, int most, float gives, TechniqueProfile finale) implements BoonProfile {
    static final MapCodec<MountainProfile> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(MountainProfile::ticks),
            Codec.floatRange(0, 1).fieldOf("suffers").forGetter(MountainProfile::suffers),
            ExtraCodecs.POSITIVE_INT.fieldOf("most").forGetter(MountainProfile::most),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("gives").forGetter(MountainProfile::gives),
            // a technique may leave a boon, that ends by a technique
            Codec.lazyInitialized(() -> TechniqueProfile.CODEC).fieldOf("finale").forGetter(MountainProfile::finale)).apply(in, MountainProfile::new));

    @Override
    public String kind() {
        return Mountain.KEY;
    }

    @Override
    public Boon begin() {
        return new Mountain(this);
    }
}
