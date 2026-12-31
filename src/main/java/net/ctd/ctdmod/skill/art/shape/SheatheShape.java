package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.combat.SealedWay;
import net.ctd.ctdmod.combat.boon.Rushing;
import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Track;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

/**
 * Its author goes through whom it is for, again and again, and nothing happens. Then the blade goes home, and all the ways they went open at once.
 *
 * @param passes how many
 * @param beyond how far past them each one ends, in blocks
 * @param half   of the width of a cut
 * @param takes  ticks of a pass
 * @param waits  ticks from the end of the last pass to the moment when all of them open
 */
public record SheatheShape(float range, int passes, float beyond, float half, float high, int takes, int waits, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "sheathe";
    /** Longer than this, a pass goes no further: nobody can tell where it leads. */
    private static final double LONGEST = 16;
    private static final int LIES = 12;
    public static final MapCodec<SheatheShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(SheatheShape::range),
            ExtraCodecs.intRange(1, 12).fieldOf("passes").forGetter(SheatheShape::passes),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("beyond").forGetter(SheatheShape::beyond),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("half").forGetter(SheatheShape::half),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 3f).forGetter(SheatheShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("takes").forGetter(SheatheShape::takes),
            ExtraCodecs.POSITIVE_INT.fieldOf("waits").forGetter(SheatheShape::waits),
            Timing.CODEC.forGetter(SheatheShape::timing),
            Blow.CODEC.forGetter(SheatheShape::blow)).apply(in, SheatheShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    /** When all of them open. */
    public int opens() {
        return timing.strikes(passes - 1) + takes + waits;
    }

    @Override
    public void write(Score score) {
        Vec3 from = score.ground(score.origin());
        int group = score.newGroup();
        for (int i = 0; i < passes; i++) {
            int leaves = timing.strikes(i);
            Vec3 off = score.prey(leaves).subtract(from).multiply(1, 0, 1);
            Vec3 way = off.lengthSqr() < 0.25 ? score.heading(70 * i) : off.normalize();
            Vec3 to = score.ground(SealedWay.before(score.level(), from, from.add(way.scale(Math.min(LONGEST, off.length() + beyond)))));
            float length = (float) to.subtract(from).horizontalDistance();
            score.mark(i, leaves, opens(), opens() + LIES, from, way, half, length);
            // whoever stands where two of them cross is only hurt once
            score.beat(opens(), new Zone.Strip(from, way, length, half, high), 1, group, 0, blow.isFelt() ? Force.along(way, blow.push(), blow.lift()) : null, false, blow.scar());
            List<Vec3> points = new ArrayList<>();
            for (int tick = 0; tick <= takes; tick++) {
                points.add(from.lerp(to, (double) tick / takes));
            }
            score.track(i, leaves, points, way, half);
            from = to;
        }
    }

    @Override
    public void carry(ArtCast cast, Score score, int age) {
        Fighter fighter = Fighter.of(cast.author());
        if (age == timing.strikes(0) && fighter != null && fighter.boon() == null) {
            fighter.grant(new Rushing(timing.strikes(passes - 1) + takes - age));
        }
        for (Track track : score.tracks()) {
            if (age >= track.from() && age <= track.until()) {
                Vec3 at = track.at(age);
                cast.author().setPos(at.x, at.y, at.z);
                cast.author().resetFallDistance();
            }
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "count", passes));
    }
}
