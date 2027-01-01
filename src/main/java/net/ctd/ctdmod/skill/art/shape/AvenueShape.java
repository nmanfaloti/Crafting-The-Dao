package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Fighter;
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
 * Two ranks of giant swords fall, pair after pair, and make an avenue from its author to beyond whom it is for; then its author goes through it in
 * one cut. One leaves it between two swords.
 *
 * @param pairs  how many, {@code step} blocks from one to the next, each sword {@code apart} blocks aside of the middle
 * @param radius of what one crushes
 * @param half   of the width of the cut, {@code waits} ticks after the last pair, that takes {@code takes} ticks
 */
public record AvenueShape(float range, int pairs, float step, float apart, float radius, float high, float half, int waits, int takes, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "avenue";
    /** The index of the mark of the cut. Those before are the swords, two by two. */
    public static final int CUT = 100;
    private static final int STAYS = 26;
    /** What the cut does, for one of a sword. */
    private static final float GREAT = 2;
    public static final MapCodec<AvenueShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(AvenueShape::range),
            ExtraCodecs.intRange(2, 12).fieldOf("pairs").forGetter(AvenueShape::pairs),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("step").forGetter(AvenueShape::step),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("apart").forGetter(AvenueShape::apart),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(AvenueShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 6f).forGetter(AvenueShape::high),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("half").forGetter(AvenueShape::half),
            ExtraCodecs.POSITIVE_INT.fieldOf("waits").forGetter(AvenueShape::waits),
            ExtraCodecs.POSITIVE_INT.fieldOf("takes").forGetter(AvenueShape::takes),
            Timing.CODEC.forGetter(AvenueShape::timing),
            Blow.CODEC.forGetter(AvenueShape::blow)).apply(in, AvenueShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    private int cuts() {
        return timing.strikes(pairs - 1) + waits;
    }

    @Override
    public void write(Score score) {
        Vec3 start = score.ground(score.origin());
        Vec3 way = score.toward(score.prey(0));
        Vec3 aside = Score.turned(way, 90);
        int ends = cuts() + STAYS;
        for (int i = 0; i < pairs; i++) {
            for (int side = 0; side < 2; side++) {
                Vec3 place = score.ground(start.add(way.scale(step * (i + 0.8))).add(aside.scale(side == 0 ? -apart : apart)));
                int strikes = timing.strikes(i);
                score.mark(2 * i + side, timing.warns(i), strikes, ends, place, way, radius, high);
                score.beat(strikes, new Zone.Disc(place, radius, high), 1, score.newGroup(), 0, null, false, blow.scar());
            }
        }
        float length = step * (pairs + 0.4f);
        Vec3 to = score.ground(SealedWay.before(score.level(), start, start.add(way.scale(length))));
        score.mark(CUT, timing.warns(0), cuts(), ends, start, way, half, length);
        score.beat(cuts(), new Zone.Strip(start, way, length, half, high), GREAT, score.newGroup(), 0, blow.isFelt() ? Force.along(way, blow.push(), blow.lift()) : null, false, blow.scar());
        List<Vec3> points = new ArrayList<>();
        for (int tick = 0; tick <= takes; tick++) {
            points.add(start.lerp(to, (double) tick / takes));
        }
        score.track(0, cuts() - takes / 2, points, way, half);
    }

    @Override
    public void carry(ArtCast cast, Score score, int age) {
        Track track = score.tracks().getFirst();
        Fighter fighter = Fighter.of(cast.author());
        if (age == timing.warns(0) + 1 && fighter != null && fighter.boon() == null) {
            fighter.grant(new Rushing(track.until() - age));
        }
        if (age <= track.until()) {
            Vec3 at = track.at(Math.max(age, track.from()));
            cast.author().setPos(at.x, at.y, at.z);
            cast.author().resetFallDistance();
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "count", 2 * pairs), Fact.of("qi_art", "radius", radius));
    }
}
