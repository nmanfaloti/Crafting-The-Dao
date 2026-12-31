package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A web over the ground, around whom it is for. Its meshes are wide enough to stand in; whoever touches a thread is drawn to its middle,
 * where all of it closes at the end. A blow cuts a thread, and it is low enough to jump over.
 *
 * @param rays  how many threads leave its middle, and {@code rings} how many turn around it
 * @param pull  how fast it draws someone, in blocks per tick
 * @param again ticks from one touch to the next
 * @param heart how far around its middle its end strikes, in blocks, and {@code finale} its strength, as many times that of a touch
 */
public record WebShape(float range, float radius, int rays, int rings, float half, float high, int lasts, int again, float pull, float heart, float finale, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "web";
    /** The index of the mark that is its middle: all the others are threads, that go from their place along their way. */
    public static final int MIDDLE = -1;
    private static final int STAYS = 14;
    private static final int TICKS = 20;
    private static final double ARM = 5;
    public static final MapCodec<WebShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(WebShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(WebShape::radius),
            ExtraCodecs.intRange(3, 24).fieldOf("rays").forGetter(WebShape::rays),
            ExtraCodecs.intRange(1, 6).fieldOf("rings").forGetter(WebShape::rings),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("half").forGetter(WebShape::half),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("high").forGetter(WebShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(WebShape::lasts),
            ExtraCodecs.POSITIVE_INT.fieldOf("again").forGetter(WebShape::again),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("pull").forGetter(WebShape::pull),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("heart").forGetter(WebShape::heart),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("finale", 1f).forGetter(WebShape::finale),
            Timing.CODEC.forGetter(WebShape::timing),
            Blow.CODEC.forGetter(WebShape::blow)).apply(in, WebShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.prey(timing.warns(0)));
        double turn = score.random().nextDouble() * 360;
        int starts = timing.strikes(0);
        int ends = starts + lasts;
        List<Zone.Thread> threads = threads(score, middle, turn);
        score.mark(MIDDLE, timing.warns(0), ends, ends + STAYS, middle, score.heading(), heart, radius);
        for (int i = 0; i < threads.size(); i++) {
            Vec3 line = threads.get(i).to().subtract(threads.get(i).from()).multiply(1, 0, 1);
            score.mark(i, timing.warns(0), starts, Math.min(ends, score.lostAt(i)), threads.get(i).from(), line.normalize(), half, (float) line.length());
        }
        int group = score.newGroup();
        Force pulls = new Force(middle, null, -pull, 0, true);
        for (int tick = starts; tick < ends; tick++) {
            List<Zone.Thread> tense = new ArrayList<>();
            for (int i = 0; i < threads.size(); i++) {
                if (tick < score.lostAt(i)) {
                    tense.add(threads.get(i));
                }
            }
            if (!tense.isEmpty()) {
                score.beat(tick, new Zone.Threads(tense, middle.y, half, high), 1, group, again, pulls, false, 0);
            }
        }
        score.beat(ends, new Zone.Disc(middle, heart, 4), finale, score.newGroup(), 0, blow.isFelt() ? Force.away(middle, blow.push(), blow.lift()) : null, false, blow.scar());
    }

    /** The rays first, then the pieces of each ring from one ray to the next. All are level with the middle. */
    private List<Zone.Thread> threads(Score score, Vec3 middle, double turn) {
        List<Zone.Thread> threads = new ArrayList<>();
        for (int ray = 0; ray < rays; ray++) {
            threads.add(new Zone.Thread(middle, on(score, middle, turn, ray, rings)));
        }
        for (int ring = 1; ring <= rings; ring++) {
            for (int ray = 0; ray < rays; ray++) {
                threads.add(new Zone.Thread(on(score, middle, turn, ray, ring), on(score, middle, turn, ray + 1, ring)));
            }
        }
        return threads;
    }

    private Vec3 on(Score score, Vec3 middle, double turn, int ray, int ring) {
        return middle.add(Score.turned(score.heading(), turn + 360.0 * ray / rays).scale(radius * ring / rings));
    }

    @Override
    public List<Integer> broken(ArtCast cast, Score score, int age) {
        Map<Integer, Zone.Thread> tense = new TreeMap<>();
        Vec3 middle = null;
        for (Mark mark : score.marks()) {
            if (mark.index() == MIDDLE) {
                middle = mark.place();
            } else if (age >= mark.at() && age < mark.until()) {
                tense.put(mark.index(), new Zone.Thread(mark.place(), mark.place().add(mark.way().scale(mark.length()))));
            }
        }
        return tense.isEmpty() ? List.of() : ThreadCuts.cut(cast, tense, AABB.ofSize(middle, 2 * (radius + ARM), ARM, 2 * (radius + ARM)));
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", radius), Fact.of("qi_art", "lasts", (float) lasts / TICKS));
    }
}
