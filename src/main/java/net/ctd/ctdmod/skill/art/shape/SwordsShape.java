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
 * Giant swords fall one after the other and stay planted. They may then topple, each towards where whom it is for stands.
 *
 * @param spread how far from the first one the others fall, all around; 0 for each to fall right on whom it is for
 * @param stays  ticks they stay planted when they do not topple
 * @param length of what one crushes when it topples, in blocks, 0 if it does not, and {@code half} of its width
 * @param waits  ticks from the last one that falls to the first that topples, and {@code every} from that to the next
 */
public record SwordsShape(float range, int count, float radius, float spread, float high, int stays, float length, float half, int waits, int every, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "swords";
    /** From this index on, a mark is a sword that topples: that of the sword of the same number. */
    public static final int TOPPLES = 100;
    private static final int LIES = 16;
    /** What toppling does, for one of the fall. */
    private static final float WEIGHT = 1.25f;
    private static final Codec<Float> SOME = Codec.floatRange(0, Float.MAX_VALUE);
    public static final MapCodec<SwordsShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(SwordsShape::range),
            ExtraCodecs.intRange(1, 12).fieldOf("count").forGetter(SwordsShape::count),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(SwordsShape::radius),
            SOME.optionalFieldOf("spread", 0f).forGetter(SwordsShape::spread),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 6f).forGetter(SwordsShape::high),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("stays", 40).forGetter(SwordsShape::stays),
            SOME.optionalFieldOf("length", 0f).forGetter(SwordsShape::length),
            SOME.optionalFieldOf("half", 0f).forGetter(SwordsShape::half),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("waits", 0).forGetter(SwordsShape::waits),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("every", 0).forGetter(SwordsShape::every),
            Timing.CODEC.forGetter(SwordsShape::timing),
            Blow.CODEC.forGetter(SwordsShape::blow)).apply(in, SwordsShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    private boolean topples() {
        return length > 0;
    }

    private int falls(int which) {
        return timing.strikes(count - 1) + waits + which * every;
    }

    @Override
    public void write(Score score) {
        double turn = score.random().nextDouble() * 360;
        Vec3 first = null;
        List<Vec3> places = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Vec3 place;
            if (first == null || spread == 0) {
                place = score.prey(timing.warns(i));
                first = first == null ? place : first;
            } else {
                place = score.ground(first.add(Score.turned(score.heading(), turn + 360.0 * i / (count - 1)).scale(spread)));
            }
            places.add(place);
            int strikes = timing.strikes(i);
            score.mark(i, timing.warns(i), strikes, topples() ? falls(i) : timing.strikes(count - 1) + stays, place, Score.turned(score.heading(), turn + 70 * i), radius, high);
            score.beat(strikes, new Zone.Disc(place, radius, high), 1, score.newGroup(), 0, blow.isFelt() ? Force.away(place, blow.push(), blow.lift()) : null, false, blow.scar());
        }
        for (int i = 0; i < count && topples(); i++) {
            int strikes = falls(i);
            Vec3 place = places.get(i);
            Vec3 off = score.prey(strikes - timing.warn()).subtract(place).multiply(1, 0, 1);
            Vec3 way = off.lengthSqr() < 0.25 ? score.heading() : off.normalize();
            score.mark(TOPPLES + i, strikes - timing.warn(), strikes, strikes + LIES, place, way, half, length);
            score.beat(strikes, new Zone.Strip(place, way, length, half, high), WEIGHT, score.newGroup(), 0, blow.isFelt() ? Force.along(way, blow.push(), blow.lift()) : null, false, blow.scar());
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", radius), Fact.of("qi_art", "count", count));
    }
}
