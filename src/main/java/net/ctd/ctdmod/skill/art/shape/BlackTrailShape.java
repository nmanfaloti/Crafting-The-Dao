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
 * The ground takes fire where they walked, again and again, and burns on behind them: one goes on, and does not turn back.
 *
 * @param fires how many, one each {@code gap} ticks, of {@code radius} blocks
 * @param burns ticks each stays, and {@code again} how many from one touch to the next
 * @param ember strength of what still burns, as a share of the flame that comes first
 */
public record BlackTrailShape(float range, int fires, float radius, float high, int burns, int again, float ember, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "black_trail";
    private static final int DIES = 8;
    public static final MapCodec<BlackTrailShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(BlackTrailShape::range),
            ExtraCodecs.POSITIVE_INT.fieldOf("fires").forGetter(BlackTrailShape::fires),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(BlackTrailShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("high").forGetter(BlackTrailShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("burns").forGetter(BlackTrailShape::burns),
            ExtraCodecs.POSITIVE_INT.fieldOf("again").forGetter(BlackTrailShape::again),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("ember").forGetter(BlackTrailShape::ember),
            Timing.CODEC.forGetter(BlackTrailShape::timing),
            Blow.CODEC.forGetter(BlackTrailShape::blow)).apply(in, BlackTrailShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        int first = score.newGroup();
        int after = score.newGroup();
        for (int i = 0; i < fires; i++) {
            int lights = timing.strikes(i);
            Vec3 place = score.ground(score.prey(timing.warns(i)));
            Zone zone = new Zone.Disc(place, radius, high);
            score.mark(i, timing.warns(i), lights, lights + burns + DIES, place, score.heading(), radius, high);
            score.beat(lights, zone, 1, first, 2 * again, blow.isFelt() ? Force.away(place, blow.push(), blow.lift()) : null, false, blow.scar());
            for (int tick = again; tick <= burns; tick += again) {
                score.beat(lights + tick, zone, ember, after, again, null, false, 0);
            }
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "count", fires));
    }
}
