package net.ctd.ctdmod.skill;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;

/**
 * How a skill gets better with use.
 *
 * @param uses    casts that served needed for each rank after the first, in all
 * @param cheaper share of the first cost that each rank takes off
 */
public record SkillMastery(List<Integer> uses, float cheaper) {
    public static final Codec<SkillMastery> CODEC = RecordCodecBuilder.create(in -> in.group(
            ExtraCodecs.POSITIVE_INT.listOf().fieldOf("uses").forGetter(SkillMastery::uses),
            Codec.floatRange(0, 1).fieldOf("cheaper").forGetter(SkillMastery::cheaper)
    ).apply(in, SkillMastery::new));

    public SkillMastery {
        uses = List.copyOf(uses);
    }

    /** From 1 to {@link #ranks}. */
    public int rank(int used) {
        return 1 + (int) uses.stream().filter(needed -> used >= needed).count();
    }

    public int ranks() {
        return uses.size() + 1;
    }

    /** Share of the costs of the first rank that is paid at this one. */
    public float costAt(int rank) {
        return Math.max(0, 1 - cheaper * (rank - 1));
    }
}
