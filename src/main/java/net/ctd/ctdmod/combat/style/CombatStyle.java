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
 */
public record CombatStyle(List<StrikeProfile> strikes, StrikeProfile heavy, GuardProfile guard, ExecutionProfile execution, Optional<TechniqueProfile> technique) {
    public static final Codec<CombatStyle> CODEC = RecordCodecBuilder.create(in -> in.group(
            ExtraCodecs.nonEmptyList(StrikeProfile.CODEC.listOf()).fieldOf("strikes").forGetter(CombatStyle::strikes),
            StrikeProfile.CODEC.fieldOf("heavy").forGetter(CombatStyle::heavy),
            GuardProfile.CODEC.fieldOf("guard").forGetter(CombatStyle::guard),
            ExecutionProfile.CODEC.fieldOf("execution").forGetter(CombatStyle::execution),
            TechniqueProfile.CODEC.optionalFieldOf("technique").forGetter(CombatStyle::technique)).apply(in, CombatStyle::new));
}
