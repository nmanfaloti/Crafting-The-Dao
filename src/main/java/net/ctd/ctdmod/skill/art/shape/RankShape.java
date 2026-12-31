package net.ctd.ctdmod.skill.art.shape;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

/**
 * A line of blows that runs out of the ground from its author to whom they aim at, waits an instant, and runs back the other way.
 *
 * @param count blows in the line, and {@code apart} how far from each other, in blocks
 * @param width of the line
 * @param pause ticks between the last one and the first that comes back
 */
public record RankShape(float range, int count, float apart, float width, float high, int pause, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "rank";
    /** Room left before its author, in blocks. */
    private static final double BEFORE = 1;
    private static final int STAYS = 14;

    public static final MapCodec<RankShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(RankShape::range),
            ExtraCodecs.intRange(2, 32).fieldOf("count").forGetter(RankShape::count),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("apart").forGetter(RankShape::apart),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("width").forGetter(RankShape::width),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 4f).forGetter(RankShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("pause").forGetter(RankShape::pause),
            Timing.CODEC.forGetter(RankShape::timing),
            Blow.CODEC.forGetter(RankShape::blow)).apply(in, RankShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    /** When the one at this place strikes again on the way back, in ticks. */
    public int returns(int which) {
        return timing.strikes(count - 1) + pause + timing.gap() * (count - 1 - which);
    }

    /** The marks tell the way out, then the way back in the same order of places. */
    @Override
    public void write(Score score) {
        Vec3 way = score.toward(score.prey(timing.warns(0)));
        for (int back = 0; back < 2; back++) {
            int group = score.newGroup();
            Vec3 pushed = back == 0 ? way : way.reverse();
            for (int i = 0; i < count; i++) {
                Vec3 at = score.ground(score.origin().add(way.scale(BEFORE + (i + 0.5) * apart)));
                int strikes = back == 0 ? timing.strikes(i) : returns(i);
                score.mark(back * count + i, timing.warns(0), strikes, strikes + STAYS, at, way, width / 2, apart);
                score.beat(strikes, new Zone.Strip(at.subtract(way.scale(apart / 2)), way, apart, width / 2, high), 1, group, 0,
                        blow.isFelt() ? Force.along(pushed, blow.push(), blow.lift()) : null, false, back == 0 ? blow.scar() : 0);
            }
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "width", width), Fact.of("qi_art", "count", count));
    }
}
