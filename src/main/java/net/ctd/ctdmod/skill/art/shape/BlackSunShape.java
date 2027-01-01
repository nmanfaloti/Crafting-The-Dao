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
import net.minecraft.world.phys.Vec3;

/**
 * A black sun burns all the ground around, for as long as it hangs there. Pillars come out of the ground first: one is spared in the shadow of
 * one of them, and the shadows turn, for the sun does.
 *
 * @param pillars how many, {@code apart} blocks from the middle
 * @param wide    half of the width of a shadow, and {@code lee} how long it is, in blocks
 * @param away    how far from the middle the sun is, seen from above
 * @param turns   how much it turns, in degrees a tick
 * @param lasts   ticks, and {@code every} how many from one touch to the next
 */
public record BlackSunShape(float field, int pillars, float apart, float wide, float lee, float high, float away, float turns, int lasts, int every, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "black_sun";
    /** From this index on, a mark is a pillar. Mark 0 is all of it, and the only track is the way of the sun over the ground. */
    public static final int PILLARS = 100;
    private static final int STAYS = 14;
    /** Pillars are out of the ground after this share of the warning. */
    private static final float OUT = 0.35f;
    private static final Codec<Float> SOME = Codec.floatRange(0, Float.MAX_VALUE);
    public static final MapCodec<BlackSunShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("field").forGetter(BlackSunShape::field),
            ExtraCodecs.POSITIVE_INT.fieldOf("pillars").forGetter(BlackSunShape::pillars),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("apart").forGetter(BlackSunShape::apart),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("wide").forGetter(BlackSunShape::wide),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("lee").forGetter(BlackSunShape::lee),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 8f).forGetter(BlackSunShape::high),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("away").forGetter(BlackSunShape::away),
            SOME.fieldOf("turns").forGetter(BlackSunShape::turns),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(BlackSunShape::lasts),
            ExtraCodecs.POSITIVE_INT.fieldOf("every").forGetter(BlackSunShape::every),
            Timing.CODEC.forGetter(BlackSunShape::timing),
            Blow.CODEC.forGetter(BlackSunShape::blow)).apply(in, BlackSunShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public float range() {
        return field;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.origin());
        double turn = score.random().nextDouble() * 360;
        int burns = timing.strikes(0);
        int ends = burns + lasts;
        Vec3 way = score.heading(turn);
        int side = score.random().nextBoolean() ? 1 : -1;
        score.mark(0, timing.warns(0), burns, ends + STAYS, middle, way, field, lasts);
        List<Vec3> course = new ArrayList<>();
        for (int tick = 0; tick <= lasts; tick++) {
            course.add(middle.add(Score.turned(way, side * turns * tick).scale(away)));
        }
        score.track(0, burns, course, way, field);
        List<Vec3> places = new ArrayList<>();
        for (int i = 0; i < pillars; i++) {
            Vec3 out = Score.turned(way, 360.0 * (i + 0.5) / pillars);
            Vec3 place = score.ground(middle.add(out.scale(apart)));
            places.add(place);
            score.mark(PILLARS + i, timing.warns(0), timing.warns(0) + Math.round(OUT * timing.warn()), ends + STAYS, place, out, wide, lee);
        }
        int group = score.newGroup();
        for (int tick = 0; tick <= lasts; tick += every) {
            Vec3 sun = course.get(tick);
            List<Zone> shadows = places.stream().<Zone>map(place -> shadow(sun, place)).toList();
            score.beat(burns + tick, new Zone.Sheltered(new Zone.Disc(middle, field, high), shadows), 1, group, every, blow.isFelt() ? Force.away(middle, blow.push(), blow.lift()) : null, false, 0);
        }
    }

    private Zone shadow(Vec3 sun, Vec3 pillar) {
        return new Zone.Strip(pillar, pillar.subtract(sun).multiply(1, 0, 1).normalize(), lee, wide, high);
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", field), Fact.of("qi_art", "count", pillars));
    }
}
