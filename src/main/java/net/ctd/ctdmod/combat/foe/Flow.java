package net.ctd.ctdmod.combat.foe;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;

/**
 * The rhythm of someone whose duel is a fight of its own.
 *
 * @param chains   their attacks: for each blow of one, how many ticks it is held back
 * @param rest     ticks between two of them, and up to as many more
 * @param vanishes chance to come from nowhere rather than on foot
 */
public record Flow(List<List<Integer>> chains, int rest, float vanishes, Answers answers) {
    /**
     * What they do of the openings they are given.
     *
     * @param flees   from this far, whoever runs is caught up with, in blocks
     * @param pressed after this many blows in a row, the next one is turned away
     * @param again   ticks before whoever drinks or runs is punished once more
     */
    public record Answers(float flees, int pressed, int again) {
        private static final Codec<Answers> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("flees").forGetter(Answers::flees),
                ExtraCodecs.POSITIVE_INT.fieldOf("pressed").forGetter(Answers::pressed),
                ExtraCodecs.POSITIVE_INT.fieldOf("again").forGetter(Answers::again)).apply(in, Answers::new));
    }

    public static final Codec<Flow> CODEC = RecordCodecBuilder.create(in -> in.group(
            ExtraCodecs.nonEmptyList(ExtraCodecs.nonEmptyList(ExtraCodecs.NON_NEGATIVE_INT.listOf()).listOf()).fieldOf("chains").forGetter(Flow::chains),
            ExtraCodecs.POSITIVE_INT.fieldOf("rest").forGetter(Flow::rest),
            Codec.floatRange(0, 1).fieldOf("vanishes").forGetter(Flow::vanishes),
            Answers.CODEC.fieldOf("answers").forGetter(Flow::answers)).apply(in, Flow::new));

    /** Never the same one twice in a row, if there is another. */
    List<Integer> after(List<Integer> last, RandomSource random) {
        List<List<Integer>> others = chains.stream().filter(chain -> !chain.equals(last)).toList();
        return others.isEmpty() ? last : others.get(random.nextInt(others.size()));
    }

    int breath(RandomSource random) {
        return rest + random.nextInt(rest + 1);
    }
}
