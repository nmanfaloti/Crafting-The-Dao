package net.ctd.ctdmod.skill.art.shape;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Halves;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The two halves of the great ultimate around their author. Only one of them strikes, the one whom it is for stands in, then the other one, and so on.
 *
 * @param turns how many times one of them strikes
 */
public record PrinciplesShape(float range, float radius, float high, int turns, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "principles";
    /** Ticks what comes out of the ground is seen. */
    private static final int STAYS = 14;
    /** Share of the whole that breaks. */
    private static final float BROKEN = 0.4f;

    public static final MapCodec<PrinciplesShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(PrinciplesShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(PrinciplesShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 5f).forGetter(PrinciplesShape::high),
            ExtraCodecs.intRange(1, 12).fieldOf("turns").forGetter(PrinciplesShape::turns),
            Timing.CODEC.forGetter(PrinciplesShape::timing),
            Blow.CODEC.forGetter(PrinciplesShape::blow)).apply(in, PrinciplesShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.origin());
        double turn = Halves.along(score.heading());
        boolean white = Halves.isWhite(middle, radius, turn, score.prey(timing.warns(0)));
        for (int i = 0; i < turns; i++) {
            int strikes = timing.strikes(i);
            boolean struck = white == (i % 2 == 0);
            // its length tells which one strikes
            score.mark(i, timing.warns(i), strikes, strikes + STAYS, middle, score.heading(), radius, struck ? 1 : 0);
            score.beat(strikes, new Halves(middle, radius, turn, struck, high), 1, score.newGroup(), 0, blow.isFelt() ? Force.away(middle, blow.push(), blow.lift()) : null, false, 0);
        }
        if (blow.scar() > 0) {
            score.beat(timing.strikes(turns - 1), new Zone.Disc(middle, radius * BROKEN, high), 0, score.newGroup(), 0, null, false, blow.scar());
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", radius), Fact.of("qi_art", "count", turns));
    }
}
