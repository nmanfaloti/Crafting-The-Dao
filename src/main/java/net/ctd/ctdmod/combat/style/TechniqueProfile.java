package net.ctd.ctdmod.combat.style;

import java.util.List;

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
 * @param rest     ticks before it can be done again
 * @param qi       what it costs to a cultivator, as a share of all the Qi they can hold
 */
public record TechniqueProfile(StrikeProfile blow, float distance, float wide, boolean through, int delay, List<StrikeProfile> then, List<Tremor> tremors, int rest, float qi) {
    public static final Codec<TechniqueProfile> CODEC = RecordCodecBuilder.create(in -> in.group(
            StrikeProfile.CODEC.fieldOf("blow").forGetter(TechniqueProfile::blow),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("distance").forGetter(TechniqueProfile::distance),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("wide").forGetter(TechniqueProfile::wide),
            Codec.BOOL.optionalFieldOf("through", true).forGetter(TechniqueProfile::through),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("delay", 0).forGetter(TechniqueProfile::delay),
            StrikeProfile.CODEC.listOf().optionalFieldOf("then", List.of()).forGetter(TechniqueProfile::then),
            Tremor.CODEC.listOf().optionalFieldOf("tremors", List.of()).forGetter(TechniqueProfile::tremors),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("rest").forGetter(TechniqueProfile::rest),
            Codec.floatRange(0, 1).optionalFieldOf("qi", 0f).forGetter(TechniqueProfile::qi)).apply(in, TechniqueProfile::new));

    /** When those it cut feel it. */
    public int strike() {
        return blow.to() + delay;
    }
}
