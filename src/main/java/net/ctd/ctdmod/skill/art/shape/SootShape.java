package net.ctd.ctdmod.skill.art.shape;

import java.util.List;

import com.mojang.serialization.Codec;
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
 * A trail of soot runs over the ground to whom it is for, and past them. Then it takes fire, and goes on burning for a while.
 *
 * @param trails how many leave together, {@code spread} degrees from each other
 * @param burns  ticks it stays, and {@code every} how many from one touch to the next
 * @param ember  strength of what still burns, as a share of the flame that comes first
 */
public record SootShape(float range, int trails, float spread, float half, float high, int burns, int every, float ember, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "soot";
    private static final int DIES = 8;
    private static final Codec<Float> SOME = Codec.floatRange(0, Float.MAX_VALUE);
    public static final MapCodec<SootShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(SootShape::range),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("trails", 1).forGetter(SootShape::trails),
            SOME.optionalFieldOf("spread", 0f).forGetter(SootShape::spread),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("half").forGetter(SootShape::half),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 3f).forGetter(SootShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("burns").forGetter(SootShape::burns),
            ExtraCodecs.POSITIVE_INT.fieldOf("every").forGetter(SootShape::every),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("ember").forGetter(SootShape::ember),
            Timing.CODEC.forGetter(SootShape::timing),
            Blow.CODEC.forGetter(SootShape::blow)).apply(in, SootShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        Vec3 from = score.ground(score.origin());
        Vec3 way = score.toward(score.prey(timing.warns(0)));
        int lights = timing.strikes(0);
        int first = score.newGroup();
        int after = score.newGroup();
        for (int i = 0; i < trails; i++) {
            Vec3 along = Score.turned(way, spread * (i - (trails - 1) / 2.0));
            Vec3 foot = from.add(along.scale(1.2));
            Zone zone = new Zone.Strip(foot, along, range, half, high);
            score.mark(i, timing.warns(0), lights, lights + burns + DIES, foot, along, half, range);
            score.beat(lights, zone, 1, first, 0, blow.isFelt() ? Force.away(from, blow.push(), blow.lift()) : null, false, blow.scar());
            for (int tick = every; tick <= burns; tick += every) {
                score.beat(lights + tick, zone, ember, after, every, null, false, 0);
            }
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "count", trails));
    }
}
