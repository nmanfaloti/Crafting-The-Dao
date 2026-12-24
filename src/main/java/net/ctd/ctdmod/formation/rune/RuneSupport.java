package net.ctd.ctdmod.formation.rune;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;

/**
 * What the runes added to a formation do, as the {@code "runes"} of its JSON.
 *
 * @param slots          for each level, how many runes work together
 * @param rareSlots      how many of them may be rare ones
 * @param energyUse      share of the normal energy each of them uses on top of it
 * @param harmonyBonus   strength a rune gets from each rune in harmony with it
 * @param conflictFactor what the strength of a rune in conflict is multiplied by
 * @param limits         how far runes can bring some values
 * @param effects        what each rune does; the others do nothing
 */
public record RuneSupport(Map<FormationLevel, Integer> slots, Map<FormationLevel, Integer> rareSlots, float energyUse,
        float harmonyBonus, float conflictFactor, Map<ResourceLocation, Limit> limits,
        Map<ResourceKey<FormationRune>, List<RuneEffect>> effects) {
    /** For a formation without any use for runes. */
    public static final RuneSupport NONE = new RuneSupport(Map.of(), Map.of(), 0, 0, 1, Map.of(), Map.of());

    public record Limit(float min, float max) {
        static final Limit NONE = new Limit(-Float.MAX_VALUE, Float.MAX_VALUE);

        static final Codec<Limit> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.optionalFieldOf("min", NONE.min()).forGetter(Limit::min),
                Codec.FLOAT.optionalFieldOf("max", NONE.max()).forGetter(Limit::max)
        ).apply(instance, Limit::new));
    }

    private static final Codec<Float> NOT_NEGATIVE = Codec.floatRange(0, Float.MAX_VALUE);

    public static final Codec<RuneSupport> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            FormationLevel.perLevelCodec(ExtraCodecs.NON_NEGATIVE_INT).fieldOf("slots").forGetter(RuneSupport::slots),
            FormationLevel.perLevelCodec(ExtraCodecs.NON_NEGATIVE_INT).optionalFieldOf("rare_slots", Map.of())
                    .forGetter(RuneSupport::rareSlots),
            NOT_NEGATIVE.fieldOf("energy_use").forGetter(RuneSupport::energyUse),
            NOT_NEGATIVE.fieldOf("harmony_bonus").forGetter(RuneSupport::harmonyBonus),
            Codec.floatRange(0, 1).fieldOf("conflict_factor").forGetter(RuneSupport::conflictFactor),
            Codec.unboundedMap(ResourceLocation.CODEC, Limit.CODEC).optionalFieldOf("limits", Map.of())
                    .forGetter(RuneSupport::limits),
            Codec.unboundedMap(FormationRune.KEY_CODEC, RuneEffect.CODEC.listOf()).fieldOf("effects")
                    .forGetter(RuneSupport::effects)
    ).apply(instance, RuneSupport::new));

    /** How many runes act at once at a level. */
    public int slotsAt(FormationLevel level) {
        return slots.getOrDefault(level, 0);
    }

    /** How many of them can be rare. */
    public int rareSlotsAt(FormationLevel level) {
        return rareSlots.getOrDefault(level, 0);
    }

    /** Keeps a value within the limits of the runes. */
    public float limit(ResourceLocation value, float amount) {
        Limit limit = limits.getOrDefault(value, Limit.NONE);
        return Mth.clamp(amount, limit.min(), limit.max());
    }
}
