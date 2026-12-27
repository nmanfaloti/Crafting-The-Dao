package net.ctd.ctdmod.skill.art.shape;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.ArtShape;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.minecraft.util.ExtraCodecs;

/** Several shapes in a row, that make one art. */
public record ChainShape(List<Step> steps) implements ScoreShape {
    public static final String KIND = "chain";

    /** @param after ticks since the art left @param share of the strength of the whole */
    public record Step(int after, float share, ScoreShape shape) {
        /** Lazy: a chain is itself one of the shapes. */
        private static final Codec<ScoreShape> SHAPE = Codec.lazyInitialized(() -> ArtShape.CODEC.comapFlatMap(
                shape -> shape instanceof ScoreShape one ? DataResult.success(one) : DataResult.error(() -> shape.kind() + " cannot be a part of a chain"), one -> one));
        static final Codec<Step> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("after", 0).forGetter(Step::after),
                ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("share", 1f).forGetter(Step::share),
                SHAPE.fieldOf("shape").forGetter(Step::shape)).apply(in, Step::new));
    }

    public static final MapCodec<ChainShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.nonEmptyList(Step.CODEC.listOf()).fieldOf("steps").forGetter(ChainShape::steps)).apply(in, ChainShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    /** That of the first one: it is what its author aims with. */
    @Override
    public float range() {
        return steps.getFirst().shape.range();
    }

    @Override
    public void write(Score score) {
        steps.forEach(step -> score.part(step.after, step.share, () -> step.shape.write(score)));
    }

    @Override
    public List<Fact> facts() {
        return steps.getFirst().shape.facts();
    }
}
