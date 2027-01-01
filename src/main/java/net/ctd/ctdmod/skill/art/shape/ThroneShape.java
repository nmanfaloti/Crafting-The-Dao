package net.ctd.ctdmod.skill.art.shape;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.SealedWay;
import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Black fires take on the ground around whom it is for; then their master claims them, and each of them runs back to them in a straight line.
 *
 * @param fires  how many, {@code near} to {@code far} blocks from their master
 * @param radius of a fire
 * @param half   of the width of what runs back
 * @param burns  ticks from the moment they take to the moment they are claimed
 * @param runs   ticks they take to come back
 */
public record ThroneShape(float range, int fires, float near, float far, float radius, float half, float high, int burns, int runs, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "throne";
    /** From this index on, a mark is the way a fire takes back. The others are the fires. */
    public static final int WAYS = 100;
    private static final int STAYS = 10;
    public static final MapCodec<ThroneShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(ThroneShape::range),
            ExtraCodecs.POSITIVE_INT.fieldOf("fires").forGetter(ThroneShape::fires),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("near").forGetter(ThroneShape::near),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("far").forGetter(ThroneShape::far),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(ThroneShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("half").forGetter(ThroneShape::half),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 3f).forGetter(ThroneShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("burns").forGetter(ThroneShape::burns),
            ExtraCodecs.POSITIVE_INT.fieldOf("runs").forGetter(ThroneShape::runs),
            Timing.CODEC.forGetter(ThroneShape::timing),
            Blow.CODEC.forGetter(ThroneShape::blow)).apply(in, ThroneShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        Vec3 master = score.ground(score.origin());
        Vec3 prey = score.prey(timing.warns(0));
        Vec3 way = score.toward(prey);
        int takes = timing.strikes(0);
        int claimed = takes + burns;
        int group = score.newGroup();
        int back = score.newGroup();
        for (int i = 0; i < fires; i++) {
            // the first one is right behind them; the others all around their master
            double far = i == 0 ? Mth.clamp(prey.subtract(master).horizontalDistance() + 4, near, this.far) : near + (this.far - near) * score.random().nextDouble();
            Vec3 out = Score.turned(way, 360.0 * i / fires);
            Vec3 place = score.ground(SealedWay.before(score.level(), master, master.add(out.scale(far))));
            float length = (float) place.subtract(master).horizontalDistance();
            score.mark(i, timing.warns(0), takes, claimed + runs, place, out, radius, high);
            score.beat(takes, new Zone.Disc(place, radius, high), 0.5f, group, 0, null, false, 0);
            score.mark(WAYS + i, takes, claimed, claimed + runs + STAYS, place, out.scale(-1), half, length);
            score.beat(claimed, new Zone.Strip(place, out.scale(-1), length, half, high), 1, back, 0, blow.isFelt() ? Force.along(out.scale(-1), blow.push(), blow.lift()) : null, false, blow.scar());
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "count", fires));
    }
}
