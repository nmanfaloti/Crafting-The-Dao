package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.phys.Vec3;

/**
 * Something great that advances over the ground until a wall stops it: a whirlwind, a wave, a beast.
 *
 * @param range  how far it goes, in blocks
 * @param width  and depth of what it strikes, in blocks
 * @param speed  in blocks per tick
 * @param again  ticks after which it touches the same one again, 0 for never
 * @param draw   how fast it draws those around it, in blocks per tick
 * @param turns  ticks it takes to turn back, once, on whom it was sent at, 0 if it does not; those it has touched are spared then
 * @param spread degrees of the whole fan, or how far around the target they start from, in blocks
 */
public record RollerShape(Pattern pattern, float range, int count, float width, float depth, float high, float speed, int again, float draw, int turns, float spread, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "roller";
    /** It draws from this many times its own size, in blocks. */
    private static final double FARTHER = 2.2;
    /** It starts this far ahead of its author, in blocks. */
    private static final double AHEAD = 1;
    /** Ticks before it comes back when it no longer looks for them, and how far past them it goes, in blocks. */
    private static final int LOCKS = 5;
    private static final double BEYOND = 4;

    public enum Pattern implements StringRepresentable {
        FAN("fan"),
        /** Around the target, each through its place. */
        CONVERGE("converge");

        static final EnumCodec<Pattern> CODEC = StringRepresentable.fromEnum(Pattern::values);
        private final String name;

        Pattern(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final MapCodec<RollerShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Pattern.CODEC.optionalFieldOf("pattern", Pattern.FAN).forGetter(RollerShape::pattern),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(RollerShape::range),
            ExtraCodecs.intRange(1, 16).optionalFieldOf("count", 1).forGetter(RollerShape::count),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("width").forGetter(RollerShape::width),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("depth").forGetter(RollerShape::depth),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 5f).forGetter(RollerShape::high),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(RollerShape::speed),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("again", 0).forGetter(RollerShape::again),
            Codec.floatRange(0, 1).optionalFieldOf("draw", 0f).forGetter(RollerShape::draw),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("turns", 0).forGetter(RollerShape::turns),
            Codec.FLOAT.optionalFieldOf("spread", 0f).forGetter(RollerShape::spread),
            Timing.CODEC.forGetter(RollerShape::timing),
            Blow.CODEC.forGetter(RollerShape::blow)).apply(in, RollerShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        for (int i = 0; i < count; i++) {
            Vec3 way = pattern == Pattern.CONVERGE ? score.heading(count == 1 ? 0 : -110 + 220.0 * ((i * 2L) % count) / (count - 1))
                    : score.heading(count == 1 ? 0 : spread * ((double) i / (count - 1) - 0.5));
            Vec3 from = pattern == Pattern.CONVERGE ? start(score, score.prey(timing.warns(i)), way) : score.origin().add(way.scale(AHEAD));
            int group = score.newGroup();
            int starts = timing.strikes(i);
            List<Vec3> gone = roll(score, i, starts, group, from, way, pattern == Pattern.CONVERGE ? spread * 1.6 : range);
            if (turns > 0) {
                int back = starts + gone.size() - 1 + turns;
                Vec3 end = gone.getLast();
                Vec3 off = score.prey(back - LOCKS).subtract(end).multiply(1, 0, 1);
                roll(score, count + i, back, group, end, off.lengthSqr() < 1 ? way.reverse() : off.normalize(), Math.min(range, off.length() + BEYOND));
            }
        }
    }

    /** This side of the first wall, if there is one between it and its prey. */
    private Vec3 start(Score score, Vec3 prey, Vec3 way) {
        Vec3 from = prey;
        for (double gone = 0; gone < spread; gone += 1) {
            Vec3 next = GroundPath.step(score.level(), from, way.scale(-Math.min(1, spread - gone)));
            if (next == null) {
                break;
            }
            from = next;
        }
        return from;
    }

    /** @return its way, one place for each tick */
    private List<Vec3> roll(Score score, int which, int starts, int group, Vec3 from, Vec3 way, double far) {
        List<Vec3> points = new ArrayList<>(List.of(from));
        Vec3 at = from;
        for (double gone = 0; gone < far && at != null; gone += speed) {
            at = GroundPath.step(score.level(), at, way.scale(speed));
            if (at != null) {
                points.add(at);
            }
        }
        score.track(which, starts, points, way, width / 2);
        for (int i = 0; i < points.size(); i++) {
            Vec3 on = points.get(i);
            if (draw > 0) {
                score.beat(starts + i, new Zone.Disc(on, width / 2 * FARTHER, high), 0, group, 0, Force.draw(on, draw), false, 0);
            }
            boolean ends = i == points.size() - 1;
            score.beat(starts + i, new Zone.Strip(on.subtract(way.scale(depth / 2)), way, depth, width / 2, high), 1, ends && again > 0 ? score.newGroup() : group, again,
                    blow.isFelt() && (again == 0 || ends) ? Force.along(way, blow.push(), blow.lift()) : null, false, i % Math.max(1, (int) (depth / speed / 2)) == 0 ? blow.scar() : 0);
        }
        return points;
    }

    @Override
    public List<Fact> facts() {
        List<Fact> facts = new ArrayList<>(List.of(Fact.of("qi_art", "width", width)));
        if (count > 1) {
            facts.add(Fact.of("qi_art", "count", count));
        }
        return facts;
    }
}
