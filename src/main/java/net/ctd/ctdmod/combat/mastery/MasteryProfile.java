package net.ctd.ctdmod.combat.mastery;

import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.style.TechniqueProfile;

/**
 * What is its own in the mastery of a style.
 *
 * @param trials what has to be done once to reach a level; one without a trial is reached with the points alone
 * @param secret the secret technique of who has reached {@link MasteryLevel#UNITY}
 */
public record MasteryProfile(Map<MasteryLevel, Trial> trials, Optional<TechniqueProfile> secret) {
    public static final MasteryProfile NONE = new MasteryProfile(Map.of(), Optional.empty());

    public static final Codec<MasteryProfile> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.unboundedMap(MasteryLevel.CODEC, Trial.CODEC).optionalFieldOf("trials", Map.of()).forGetter(MasteryProfile::trials),
            TechniqueProfile.CODEC.optionalFieldOf("secret").forGetter(MasteryProfile::secret)).apply(in, MasteryProfile::new));
}
