package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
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
 * The tide comes up and draws all to the middle, and cuts go over the water, just above it. Rocks stand out of it, and sink one after the other.
 *
 * @param field  how far the water goes, in blocks
 * @param rocks  how many, {@code apart} blocks from the middle, {@code wide} from their own middle to their edge
 * @param cuts   how many go over the whole of it
 * @param low    whoever jumps higher than this is spared, in blocks
 * @param drags  how much the undertow takes whoever stands in it to the middle, every {@code DRAGGED} ticks
 */
public record HighTideShape(float field, int rocks, float apart, float wide, int cuts, float low, float drags, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "high_tide";
    /** From this index on, a mark is a rock. Those before are the cuts. */
    public static final int ROCKS = 100;
    private static final int DRAGGED = 5;
    /** Ticks from a cut to the moment when a rock is gone. */
    private static final int SINKS = 8;
    private static final int LIES = 14;
    public static final MapCodec<HighTideShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("field").forGetter(HighTideShape::field),
            ExtraCodecs.intRange(1, 16).fieldOf("rocks").forGetter(HighTideShape::rocks),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("apart").forGetter(HighTideShape::apart),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("wide").forGetter(HighTideShape::wide),
            ExtraCodecs.intRange(1, 12).fieldOf("cuts").forGetter(HighTideShape::cuts),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("low").forGetter(HighTideShape::low),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("drags").forGetter(HighTideShape::drags),
            Timing.CODEC.forGetter(HighTideShape::timing),
            Blow.CODEC.forGetter(HighTideShape::blow)).apply(in, HighTideShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public float range() {
        return field;
    }

    /** In what order they sink: those that face each other one after the other, so that one is never far. */
    private int rank(int which, int first) {
        int on = Math.floorMod(which - first, rocks);
        int half = (rocks + 1) / 2;
        return 2 * (on % half) + on / half;
    }

    /** One sinks after each cut, as long as another is left. */
    private int sinks(int which, int first) {
        int rank = rank(which, first);
        return rank < Math.min(cuts - 1, rocks - 1) ? timing.strikes(rank) + SINKS : timing.strikes(cuts - 1) + LIES;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.origin());
        double turn = score.random().nextDouble() * 360;
        int first = score.random().nextInt(rocks);
        List<Vec3> places = new ArrayList<>();
        for (int i = 0; i < rocks; i++) {
            Vec3 place = score.ground(middle.add(Score.turned(score.heading(), turn + 360.0 * i / rocks).scale(apart)));
            places.add(place);
            score.mark(ROCKS + i, 0, timing.warns(0), sinks(i, first), place, score.heading(), wide, 0);
        }
        int held = score.newGroup();
        for (int tick = timing.warns(0); tick <= timing.strikes(cuts - 1); tick += DRAGGED) {
            score.beat(tick, spared(middle, places, tick, first), 0, held, DRAGGED, Force.draw(middle, drags), false, 0);
        }
        for (int i = 0; i < cuts; i++) {
            int strikes = timing.strikes(i);
            Vec3 way = Score.turned(score.heading(), turn + 137.5 * i);
            score.mark(i, timing.warns(i), strikes, strikes + LIES, middle.subtract(way.scale(field)), way, field, 2 * field);
            score.beat(strikes, spared(middle, places, strikes, first), 1, score.newGroup(), 0, blow.isFelt() ? Force.along(way, blow.push(), blow.lift()) : null, false, blow.scar());
        }
    }

    private Zone spared(Vec3 middle, List<Vec3> places, int at, int first) {
        List<Zone> standing = new ArrayList<>();
        for (int i = 0; i < rocks; i++) {
            if (sinks(i, first) > at) {
                standing.add(new Zone.Disc(places.get(i), wide, 4));
            }
        }
        return new Zone.Sheltered(new Zone.Disc(middle, field, low), standing);
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "count", cuts));
    }
}
