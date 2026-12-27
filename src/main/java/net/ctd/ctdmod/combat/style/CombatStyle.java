package net.ctd.ctdmod.combat.style;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.combat.mastery.MasteryProfile;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.ResourceLocation;

import net.minecraft.util.ExtraCodecs;

/**
 * How a kind of weapon fights, from {@code data/<namespace>/ctdmod/combat_style/<style>.json}. {@link CombatStyles} tells who follows it.
 *
 * @param strikes the blows that follow each other
 * @param secret  its second technique, stronger and dearer
 * @param enders  what a heavy blow becomes after so many light ones
 * @param aerial  what it does off the ground
 * @param counter what answers a blow that was just turned away
 * @param mastery what those who go far in it have to do, and get
 * @param sect    the only one that teaches it: nobody finds it by chance
 * @param realm   the realm needed to learn it, 1 for anyone
 */
public record CombatStyle(List<StrikeProfile> strikes, StrikeProfile heavy, GuardProfile guard, ExecutionProfile execution, Optional<TechniqueProfile> technique,
                          Optional<TechniqueProfile> secret, List<Ender> enders, Optional<AerialProfile> aerial, Optional<StrikeProfile> counter, MasteryProfile mastery, int realm, Optional<ResourceLocation> sect) {
    public static final Codec<CombatStyle> CODEC = RecordCodecBuilder.create(in -> in.group(
            ExtraCodecs.nonEmptyList(StrikeProfile.CODEC.listOf()).fieldOf("strikes").forGetter(CombatStyle::strikes),
            StrikeProfile.CODEC.fieldOf("heavy").forGetter(CombatStyle::heavy),
            GuardProfile.CODEC.fieldOf("guard").forGetter(CombatStyle::guard),
            ExecutionProfile.CODEC.fieldOf("execution").forGetter(CombatStyle::execution),
            TechniqueProfile.CODEC.optionalFieldOf("technique").forGetter(CombatStyle::technique),
            TechniqueProfile.CODEC.optionalFieldOf("secret").forGetter(CombatStyle::secret),
            Ender.CODEC.listOf().optionalFieldOf("enders", List.of()).forGetter(CombatStyle::enders),
            AerialProfile.CODEC.optionalFieldOf("aerial").forGetter(CombatStyle::aerial),
            StrikeProfile.CODEC.optionalFieldOf("counter").forGetter(CombatStyle::counter),
            MasteryProfile.CODEC.optionalFieldOf("mastery", MasteryProfile.NONE).forGetter(CombatStyle::mastery),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("realm", 1).forGetter(CombatStyle::realm),
            ResourceLocation.CODEC.optionalFieldOf("sect").forGetter(CombatStyle::sect)).apply(in, CombatStyle::new));

    /** Whether a blow is one of those that are felt. */
    public boolean isGreat(StrikeProfile blow) {
        return isHeavy(blow) || counter.filter(blow::equals).isPresent() || aerial.map(AerialProfile::slam).filter(blow::equals).isPresent();
    }

    /** Whether it is the heavy one, or what it becomes. */
    public boolean isHeavy(StrikeProfile blow) {
        return blow.equals(heavy) || enders.stream().map(Ender::blow).anyMatch(blow::equals);
    }

    /** The great blow that comes after so many light ones. */
    public StrikeProfile ending(int blows) {
        return enders.stream().filter(ender -> ender.after() <= blows).max(Comparator.comparingInt(Ender::after)).map(Ender::blow).orElse(heavy);
    }
}
