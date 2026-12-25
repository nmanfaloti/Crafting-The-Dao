package net.ctd.ctdmod.combat.style;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;

/**
 * How a kind of weapon fights, from {@code data/<namespace>/ctdmod/combat_style/<style>.json}. {@link CombatStyles} tells who follows it.
 *
 * @param strikes the blows that follow each other
 * @param counter what answers a blow that was just turned away
 * @param realm   the realm needed to learn it, 1 for anyone
 */
public record CombatStyle(List<StrikeProfile> strikes, StrikeProfile heavy, GuardProfile guard, ExecutionProfile execution, Optional<TechniqueProfile> technique, Optional<StrikeProfile> counter, int realm) {
    public static final Codec<CombatStyle> CODEC = RecordCodecBuilder.create(in -> in.group(
            ExtraCodecs.nonEmptyList(StrikeProfile.CODEC.listOf()).fieldOf("strikes").forGetter(CombatStyle::strikes),
            StrikeProfile.CODEC.fieldOf("heavy").forGetter(CombatStyle::heavy),
            GuardProfile.CODEC.fieldOf("guard").forGetter(CombatStyle::guard),
            ExecutionProfile.CODEC.fieldOf("execution").forGetter(CombatStyle::execution),
            TechniqueProfile.CODEC.optionalFieldOf("technique").forGetter(CombatStyle::technique),
            StrikeProfile.CODEC.optionalFieldOf("counter").forGetter(CombatStyle::counter),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("realm", 1).forGetter(CombatStyle::realm)).apply(in, CombatStyle::new));

    /** Whether a blow is one of those that are felt. */
    public boolean isGreat(StrikeProfile blow) {
        return blow.equals(heavy) || counter.filter(blow::equals).isPresent();
    }
}
