package net.ctd.ctdmod.combat.style;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.combat.boon.BoonProfile;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;

/**
 * The technique of a style: a rush that cuts all those on its way, and the blows that end it.
 *
 * @param blow     its times and what it does to a posture; the rush lasts as long as the weapon cuts
 * @param distance how far it goes, in blocks
 * @param wide     how far aside of the way it still cuts, in blocks
 * @param through whether it goes through whoever is ahead, or stops against the first one
 * @param delay    ticks after the rush before those it cut feel it
 * @param then     the blows that come by themselves, before or after the rush, their times told from the start of the technique
 * @param tremors  the ground that breaks before them at the end; it spares those that the last blow has touched
 * @param leap     if it goes through the sky rather than on the ground: then only its tremors touch
 * @param boon     what it leaves on whoever does it, from the time its blow starts to cut
 * @param stillness if it waits to be attacked instead of going anywhere: then only its answer touches
 * @param rest     ticks before it can be done again
 * @param qi       what it costs to a cultivator, as a share of all the Qi they can hold
 */
public record TechniqueProfile(StrikeProfile blow, float distance, float wide, boolean through, int delay, List<StrikeProfile> then, List<Tremor> tremors, Optional<LeapProfile> leap, Optional<BoonProfile> boon, Optional<StillnessProfile> stillness, int rest, float qi) {
    public static final Codec<TechniqueProfile> CODEC = RecordCodecBuilder.create(in -> in.group(
            StrikeProfile.CODEC.fieldOf("blow").forGetter(TechniqueProfile::blow),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("distance").forGetter(TechniqueProfile::distance),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("wide").forGetter(TechniqueProfile::wide),
            Codec.BOOL.optionalFieldOf("through", true).forGetter(TechniqueProfile::through),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("delay", 0).forGetter(TechniqueProfile::delay),
            StrikeProfile.CODEC.listOf().optionalFieldOf("then", List.of()).forGetter(TechniqueProfile::then),
            Tremor.CODEC.listOf().optionalFieldOf("tremors", List.of()).forGetter(TechniqueProfile::tremors),
            LeapProfile.CODEC.optionalFieldOf("leap").forGetter(TechniqueProfile::leap),
            BoonProfile.CODEC.optionalFieldOf("boon").forGetter(TechniqueProfile::boon),
            StillnessProfile.CODEC.optionalFieldOf("stillness").forGetter(TechniqueProfile::stillness),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("rest").forGetter(TechniqueProfile::rest),
            Codec.floatRange(0, 1).optionalFieldOf("qi", 0f).forGetter(TechniqueProfile::qi)).apply(in, TechniqueProfile::new));

    /** The same, so many times stronger. */
    public TechniqueProfile times(float power) {
        return new TechniqueProfile(blow.with(blow.posture() * power, blow.force() * power), distance, wide, through, delay,
                then.stream().map(one -> one.with(one.posture() * power, one.force() * power)).toList(),
                tremors.stream().map(one -> new Tremor(one.at(), one.ahead(), one.size(), one.posture() * power, one.force() * power)).toList(), leap, boon,
                stillness.map(one -> one.times(power)), rest, qi);
    }

    /** When those it cut feel it. */
    public int strike() {
        return blow.to() + delay;
    }
}
