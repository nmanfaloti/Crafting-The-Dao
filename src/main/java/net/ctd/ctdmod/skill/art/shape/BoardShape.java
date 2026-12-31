package net.ctd.ctdmod.skill.art.shape;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Squares;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * A board of black and white squares around their author. One ink strikes, then the other one, sooner and sooner: one goes from square to square.
 *
 * @param many  squares from the middle to the edge
 * @param turns how many times one of them strikes
 * @param gap   ticks from the first time to the second, and {@code last} from the last but one to the last
 * @param delay ticks before the first time
 */
public record BoardShape(float radius, int many, int turns, int delay, int gap, int last, float high, Blow blow) implements ScoreShape {
    public static final String KIND = "board";
    private static final int STAYS = 12;

    public static final MapCodec<BoardShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(BoardShape::radius),
            ExtraCodecs.intRange(1, 63).fieldOf("many").forGetter(BoardShape::many),
            ExtraCodecs.intRange(2, 64).fieldOf("turns").forGetter(BoardShape::turns),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("delay").forGetter(BoardShape::delay),
            ExtraCodecs.POSITIVE_INT.fieldOf("gap").forGetter(BoardShape::gap),
            ExtraCodecs.POSITIVE_INT.fieldOf("last").forGetter(BoardShape::last),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 1.2f).forGetter(BoardShape::high),
            Blow.CODEC.forGetter(BoardShape::blow)).apply(in, BoardShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public float range() {
        return radius;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.origin());
        // the first one is the one under whom it is for: they learn at once what it is about
        boolean white = Squares.isWhite(middle, radius, many, score.prey(0));
        int from = 0;
        int strikes = delay;
        for (int i = 0; i < turns; i++) {
            boolean struck = white == (i % 2 == 0);
            // its length tells how many squares there are, under 0 if the white ones strike
            score.mark(i, from, strikes, strikes + STAYS, middle, score.heading(), radius, struck ? -many : many);
            score.beat(strikes, new Squares(middle, radius, many, struck, high), 1, score.newGroup(), 0, blow.isFelt() ? Force.along(new Vec3(0, 0, 1), blow.push(), blow.lift()) : null, false, 0);
            from = strikes;
            strikes += Math.round(Mth.lerp(turns < 3 ? 0 : (float) i / (turns - 2), gap, last));
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", radius), Fact.of("qi_art", "count", turns));
    }
}
