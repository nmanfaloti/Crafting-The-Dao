package net.ctd.ctdmod.combat.boon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.minecraft.util.ExtraCodecs;

/**
 * @param ticks   how long they wait for a blow
 * @param turns   ticks whoever gave it takes to go round them, and {@code radius} how far from them, in blocks
 * @param posture what that takes from their posture
 * @param finale  what they are met with
 */
public record ClingProfile(int ticks, int turns, float radius, float posture, TechniqueProfile finale) implements BoonProfile {
    static final MapCodec<ClingProfile> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(ClingProfile::ticks),
            ExtraCodecs.POSITIVE_INT.fieldOf("turns").forGetter(ClingProfile::turns),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(ClingProfile::radius),
            Codec.floatRange(0, 1000).fieldOf("posture").forGetter(ClingProfile::posture),
            Codec.lazyInitialized(() -> TechniqueProfile.CODEC).fieldOf("finale").forGetter(ClingProfile::finale)).apply(in, ClingProfile::new));

    @Override
    public String kind() {
        return Cling.KEY;
    }

    @Override
    public Boon begin() {
        return new Cling(this);
    }

    @Override
    public boolean needsBlow() {
        return true;
    }
}
