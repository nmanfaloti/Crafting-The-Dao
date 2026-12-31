package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Reappear;
import net.ctd.ctdmod.combat.SealedWay;
import net.ctd.ctdmod.combat.boon.Rushing;
import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Track;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

/**
 * Stations around whom its author aims at, that they run through one after the other: first across the middle, then from each to one of
 * those opposite, as a star is drawn in one stroke. Each way is told before they take it. A station never stands past a wall that closes the place.
 *
 * @param radius of the circle of the stations, in blocks
 * @param width  of a way
 * @param takes  ticks to go from one to the next; less than the gap between two
 */
public record StationsShape(float range, int count, float radius, float width, float high, int takes, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "stations";
    /** From one station to the next, as places around the circle. */
    private static final int SKIPS = 3;
    private static final int STAYS = 12;

    public static final MapCodec<StationsShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(StationsShape::range),
            ExtraCodecs.intRange(4, 11).fieldOf("count").forGetter(StationsShape::count),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(StationsShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("width").forGetter(StationsShape::width),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 3f).forGetter(StationsShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("takes").forGetter(StationsShape::takes),
            Timing.CODEC.forGetter(StationsShape::timing),
            Blow.CODEC.forGetter(StationsShape::blow)).apply(in, StationsShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        Vec3 prey = score.prey(0);
        Vec3 toward = score.toward(prey);
        Vec3 from = score.ground(score.origin());
        for (int i = 0; i < count; i++) {
            Vec3 to = score.ground(SealedWay.before(score.level(), prey, prey.add(Score.turned(toward, 360.0 * (i * SKIPS % count) / count).scale(radius))));
            Vec3 off = to.subtract(from).multiply(1, 0, 1);
            Vec3 way = off.normalize();
            float far = (float) off.length();
            int strikes = timing.strikes(i);
            score.mark(i, timing.warns(i), strikes, strikes + STAYS, from, way, width / 2, far);
            List<Vec3> points = new ArrayList<>();
            for (int tick = 0; tick <= takes; tick++) {
                points.add(from.lerp(to, (double) tick / takes));
            }
            score.track(i, strikes, points, way, width / 2);
            score.beat(strikes, new Zone.Strip(from, way, far, width / 2, high), 1, score.newGroup(), 0, blow.isFelt() ? Force.along(way, blow.push(), blow.lift()) : null, false, blow.scar());
            from = to;
        }
    }

    @Override
    public void carry(ArtCast cast, Score score, int age) {
        Fighter fighter = Fighter.of(cast.author());
        int starts = timing.strikes(0);
        if (age == starts && fighter != null && fighter.boon() == null) {
            fighter.grant(new Rushing(timing.strikes(count - 1) + takes - starts));
        }
        for (Track run : score.tracks()) {
            if (age == run.until()) {
                Vec3 to = run.points().getLast();
                Vec3 back = score.tracks().getFirst().points().getFirst().subtract(to).multiply(1, 0, 1);
                Reappear.near(cast.author(), to, run.points().getFirst(), back.lengthSqr() < 0.01 ? run.way() : back.normalize());
            }
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "width", width), Fact.of("qi_art", "count", count));
    }
}
