package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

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
 * Its author walks on whom they are after, and all that is around them is struck, farther and farther, until they stop.
 *
 * @param from  how far it strikes at first, in blocks, and {@code to} in the end
 * @param speed of its author, in blocks per tick
 * @param legs  how many times they look for their prey, and {@code leg} the ticks they go straight on for
 * @param again ticks from one touch to the next
 */
public record WhirlShape(float range, float from, float to, float high, float speed, int legs, int leg, int again, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "whirl";
    private static final int STAYS = 10;
    /** Nearer than this, they do not turn any more, in blocks. */
    private static final double NEAR = 0.5;
    private static final int TICKS = 20;

    public static final MapCodec<WhirlShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(WhirlShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("from").forGetter(WhirlShape::from),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("to").forGetter(WhirlShape::to),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("high").forGetter(WhirlShape::high),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(WhirlShape::speed),
            ExtraCodecs.intRange(1, 32).fieldOf("legs").forGetter(WhirlShape::legs),
            ExtraCodecs.POSITIVE_INT.fieldOf("leg").forGetter(WhirlShape::leg),
            ExtraCodecs.POSITIVE_INT.fieldOf("again").forGetter(WhirlShape::again),
            Timing.CODEC.forGetter(WhirlShape::timing),
            Blow.CODEC.forGetter(WhirlShape::blow)).apply(in, WhirlShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    private int lasts() {
        return legs * leg;
    }

    /** Its only mark is as wide as it is at first, and as long as it is wide in the end; its track is where its author goes. */
    @Override
    public void write(Score score) {
        int starts = timing.strikes(0);
        Vec3 at = score.ground(score.origin());
        Vec3 way = score.heading();
        score.mark(0, timing.warns(0), starts, starts + lasts() + STAYS, at, way, from, to);
        List<Vec3> points = new ArrayList<>(List.of(at));
        for (int i = 0; i < legs; i++) {
            Vec3 off = score.prey(starts + i * leg).subtract(at).multiply(1, 0, 1);
            way = off.length() < NEAR ? way : off.normalize();
            for (int tick = 0; tick < leg; tick++) {
                Vec3 next = GroundPath.step(score.level(), at, way.scale(speed));
                at = next == null ? at : next;
                points.add(at);
            }
        }
        score.track(0, starts, points, way, from);
        int group = score.newGroup();
        for (int tick = 0; tick < lasts(); tick++) {
            Vec3 middle = points.get(tick);
            score.beat(starts + tick, new Zone.Disc(middle, from + (to - from) * tick / lasts(), high), 1, group, again,
                    blow.isFelt() ? Force.away(middle, blow.push(), blow.lift()) : null, false, tick % leg == 0 ? blow.scar() : 0);
        }
    }

    @Override
    public void carry(ArtCast cast, Score score, int age) {
        Track walk = score.tracks().getFirst();
        if (age > walk.from() && age <= walk.until()) {
            Vec3 at = walk.at(age);
            cast.author().setPos(at.x, at.y, at.z);
            cast.author().resetFallDistance();
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", to), Fact.of("qi_art", "lasts", (float) lasts() / TICKS));
    }
}
