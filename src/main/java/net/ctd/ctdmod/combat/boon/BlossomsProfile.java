package net.ctd.ctdmod.combat.boon;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.minecraft.util.ExtraCodecs;

/**
 * @param ticks how long they are away: as many blows as there is time for, the last one stronger
 * @param reach how far they look for someone, in blocks
 * @param first ticks before the first blow, and {@code every} between two
 */
public record BlossomsProfile(int ticks, float reach, int first, int every, StrikeProfile cut, StrikeProfile last) implements BoonProfile {
    static final MapCodec<BlossomsProfile> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(BlossomsProfile::ticks),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(BlossomsProfile::reach),
            ExtraCodecs.POSITIVE_INT.fieldOf("first").forGetter(BlossomsProfile::first),
            ExtraCodecs.POSITIVE_INT.fieldOf("every").forGetter(BlossomsProfile::every),
            StrikeProfile.CODEC.fieldOf("cut").forGetter(BlossomsProfile::cut),
            StrikeProfile.CODEC.fieldOf("last").forGetter(BlossomsProfile::last)).apply(in, BlossomsProfile::new));

    @Override
    public String kind() {
        return Blossoms.KEY;
    }

    @Override
    public Boon begin() {
        return new Blossoms(this);
    }

    /** How many blows there is time for. */
    int count() {
        return 1 + Math.max(0, ticks - first - 2) / every;
    }
}
