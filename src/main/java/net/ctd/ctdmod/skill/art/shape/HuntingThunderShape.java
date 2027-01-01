package net.ctd.ctdmod.skill.art.shape;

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
 * Lightning that hunts: each time one bolt falls where they are, and another where they would be if they went on the same way. One turns back,
 * or aside. The last one is wider.
 *
 * @param times  how many pairs of them
 * @param radius of a bolt, in blocks, and {@code finale} of the last one
 * @param looks  ticks it watches which way they go, and {@code most} how far ahead it strikes at most, in blocks
 */
public record HuntingThunderShape(float range, int times, float radius, float finale, float high, int looks, float most, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "hunting_thunder";
    /** From this index on, a mark is a bolt that falls ahead of them. */
    public static final int AHEAD = 100;
    private static final int STAYS = 12;
    public static final MapCodec<HuntingThunderShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(HuntingThunderShape::range),
            ExtraCodecs.POSITIVE_INT.fieldOf("times").forGetter(HuntingThunderShape::times),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(HuntingThunderShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("finale").forGetter(HuntingThunderShape::finale),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("high").forGetter(HuntingThunderShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("looks").forGetter(HuntingThunderShape::looks),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("most").forGetter(HuntingThunderShape::most),
            Timing.CODEC.forGetter(HuntingThunderShape::timing),
            Blow.CODEC.forGetter(HuntingThunderShape::blow)).apply(in, HuntingThunderShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        for (int i = 0; i < times; i++) {
            int warns = timing.warns(i);
            Vec3 was = score.prey(Math.max(0, warns - looks));
            Vec3 now = score.prey(warns);
            Vec3 run = now.subtract(was).multiply(1, 0, 1).scale((double) timing.warn() / looks);
            Vec3 on = run.length() > most ? run.normalize().scale(most) : run;
            boolean last = i == times - 1;
            int group = score.newGroup();
            bolt(score, i, i, now, last ? finale : radius, group);
            if (on.length() > radius) {
                bolt(score, AHEAD + i, i, score.ground(now.add(on)), last ? finale : radius, group);
            }
        }
    }

    private void bolt(Score score, int index, int which, Vec3 place, float wide, int group) {
        int strikes = timing.strikes(which);
        score.mark(index, timing.warns(which), strikes, strikes + STAYS, place, score.heading(), wide, high);
        score.beat(strikes, new Zone.Disc(place, wide, high), 1, group, 0, blow.isFelt() ? Force.away(place, blow.push(), blow.lift()) : null, false, blow.scar());
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "count", times));
    }
}
