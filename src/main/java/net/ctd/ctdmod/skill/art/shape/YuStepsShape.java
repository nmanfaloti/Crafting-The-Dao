package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Reappear;
import net.ctd.ctdmod.combat.SealedWay;
import net.ctd.ctdmod.combat.boon.Rushing;
import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Track;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

/**
 * Its author walks the stars towards whom they are after, from one side to the other: lightning falls on each step, wider and wider, and the last
 * one is right on their prey. Then the whole walk lights up at once.
 *
 * @param stride how far a step goes, in blocks
 * @param radius of the first bolt, and {@code finale} of the last one
 * @param half   of the width of the walk when it lights up, {@code lights} ticks after the last step
 * @param takes  ticks a step takes, less than the gap between two
 */
public record YuStepsShape(float range, int steps, float stride, float radius, float finale, float high, float half, int lights, int takes, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "yu_steps";
    /** From this index on, a mark is a part of the walk that lights up in the end. */
    public static final int WALK = 100;
    /** How far aside of the straight way a step goes, in degrees. */
    private static final double ASIDE = 48;
    private static final int STAYS = 14;
    public static final MapCodec<YuStepsShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(YuStepsShape::range),
            ExtraCodecs.intRange(2, 12).fieldOf("steps").forGetter(YuStepsShape::steps),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("stride").forGetter(YuStepsShape::stride),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(YuStepsShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("finale").forGetter(YuStepsShape::finale),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 5f).forGetter(YuStepsShape::high),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("half").forGetter(YuStepsShape::half),
            ExtraCodecs.POSITIVE_INT.fieldOf("lights").forGetter(YuStepsShape::lights),
            ExtraCodecs.POSITIVE_INT.fieldOf("takes").forGetter(YuStepsShape::takes),
            Timing.CODEC.forGetter(YuStepsShape::timing),
            Blow.CODEC.forGetter(YuStepsShape::blow)).apply(in, YuStepsShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        int ends = timing.strikes(steps - 1) + lights;
        int walk = score.newGroup();
        Vec3 at = score.ground(score.origin());
        for (int i = 0; i < steps; i++) {
            boolean last = i == steps - 1;
            Vec3 prey = score.prey(timing.warns(i));
            Vec3 to = last ? prey : score.ground(SealedWay.before(score.level(), at, at.add(next(score, at, prey, i))));
            int strikes = timing.strikes(i);
            float wide = last ? finale : radius + (finale - radius) * 0.4f * i / steps;
            Vec3 line = to.subtract(at).multiply(1, 0, 1);
            Vec3 way = line.lengthSqr() < 0.01 ? score.heading() : line.normalize();
            score.mark(i, timing.warns(i), strikes, ends + STAYS, to, way, wide, high);
            score.beat(strikes, new Zone.Disc(to, wide, high), last ? 1.4f : 1, score.newGroup(), 0, blow.isFelt() ? Force.away(to, blow.push(), blow.lift()) : null, false, blow.scar());
            List<Vec3> points = new ArrayList<>();
            for (int tick = 0; tick <= takes; tick++) {
                points.add(at.lerp(to, (double) tick / takes));
            }
            score.track(i, strikes - takes, points, way, half);
            score.mark(WALK + i, strikes, ends, ends + STAYS, at, way, half, (float) line.length());
            score.beat(ends, new Zone.Strip(at, way, line.length(), half, high), 1, walk, 0, null, false, 0);
            at = to;
        }
    }

    private Vec3 next(Score score, Vec3 at, Vec3 prey, int which) {
        Vec3 off = prey.subtract(at).multiply(1, 0, 1);
        Vec3 ahead = off.lengthSqr() < 1 ? score.heading() : off.normalize();
        return Score.turned(ahead, which % 2 == 0 ? ASIDE : -ASIDE).scale(stride);
    }

    @Override
    public void carry(ArtCast cast, Score score, int age) {
        Fighter fighter = Fighter.of(cast.author());
        if (age == timing.strikes(0) - takes && fighter != null && fighter.boon() == null) {
            fighter.grant(new Rushing(timing.strikes(steps - 1) - age));
        }
        for (Track step : score.tracks()) {
            if (age == step.until()) {
                Reappear.near(cast.author(), step.points().getLast(), step.points().getFirst(), step.way());
            }
        }
    }

    @Override
    public List<SkillEffect.Fact> facts() {
        return List.of(SkillEffect.Fact.of("qi_art", "radius", finale), SkillEffect.Fact.of("qi_art", "count", steps));
    }
}
