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
 * They walk towards whom they are after, without haste, and the ground is crushed under each step: wider each time.
 *
 * @param stride how far a step goes, in blocks
 * @param radius of what the first one crushes, and {@code wider} what each other one adds to it
 * @param takes  ticks of a step
 */
public record DemonStepsShape(float range, int steps, float stride, float radius, float wider, float high, int takes, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "demon_steps";
    private static final int STAYS = 16;
    public static final MapCodec<DemonStepsShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(DemonStepsShape::range),
            ExtraCodecs.POSITIVE_INT.fieldOf("steps").forGetter(DemonStepsShape::steps),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("stride").forGetter(DemonStepsShape::stride),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(DemonStepsShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("wider").forGetter(DemonStepsShape::wider),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 3f).forGetter(DemonStepsShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("takes").forGetter(DemonStepsShape::takes),
            Timing.CODEC.forGetter(DemonStepsShape::timing),
            Blow.CODEC.forGetter(DemonStepsShape::blow)).apply(in, DemonStepsShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    public float wide(int step) {
        return radius + wider * step;
    }

    @Override
    public void write(Score score) {
        Vec3 at = score.ground(score.origin());
        for (int i = 0; i < steps; i++) {
            Vec3 off = score.prey(timing.warns(i)).subtract(at).multiply(1, 0, 1);
            Vec3 way = off.lengthSqr() < 0.25 ? score.heading() : off.normalize();
            Vec3 to = score.ground(SealedWay.before(score.level(), at, at.add(way.scale(Math.min(stride, off.length())))));
            int strikes = timing.strikes(i);
            score.mark(i, timing.warns(i), strikes, strikes + STAYS, to, way, wide(i), i % 2 == 0 ? 1 : -1);
            score.beat(strikes, new Zone.Disc(to, wide(i), high), 1 + 0.15f * i, score.newGroup(), 0, blow.isFelt() ? Force.away(to, blow.push(), blow.lift()) : null, false, blow.scar());
            List<Vec3> points = new ArrayList<>();
            for (int tick = 0; tick <= takes; tick++) {
                points.add(at.lerp(to, (double) tick / takes));
            }
            score.track(i, strikes - takes, points, way, wide(i));
            at = to;
        }
    }

    @Override
    public void carry(ArtCast cast, Score score, int age) {
        Fighter fighter = Fighter.of(cast.author());
        if (age == timing.strikes(0) - takes && fighter != null && fighter.boon() == null) {
            fighter.grant(new Rushing(timing.strikes(steps - 1) - age));
        }
        for (Track step : score.tracks()) {
            if (age >= step.from() && age <= step.until()) {
                Vec3 at = step.at(age);
                cast.author().setPos(at.x, at.y, at.z);
                cast.author().resetFallDistance();
            }
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "count", steps), Fact.of("qi_art", "radius", wide(steps - 1)));
    }
}
