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
 * The sky comes down on a place: as long as it lasts nobody can jump there, it crushes again and again, and the sword that holds it falls in the end.
 *
 * @param lasts  ticks, and {@code every} how many from one touch to the next
 * @param weight how much it holds everyone down, in blocks per tick
 * @param burst  strength of the sword, as many times that of a touch
 */
public record WeightShape(float range, float radius, float high, int lasts, int every, float weight, float burst, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "weight";
    private static final int STAYS = 24;
    private static final int TICKS = 20;
    private static final Codec<Float> SOME = Codec.floatRange(0, Float.MAX_VALUE);
    public static final MapCodec<WeightShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(WeightShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(WeightShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 6f).forGetter(WeightShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(WeightShape::lasts),
            ExtraCodecs.POSITIVE_INT.fieldOf("every").forGetter(WeightShape::every),
            SOME.fieldOf("weight").forGetter(WeightShape::weight),
            SOME.fieldOf("burst").forGetter(WeightShape::burst),
            Timing.CODEC.forGetter(WeightShape::timing),
            Blow.CODEC.forGetter(WeightShape::blow)).apply(in, WeightShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.prey(timing.warns(0));
        int starts = timing.strikes(0);
        int ends = starts + lasts;
        Zone zone = new Zone.Disc(middle, radius, high);
        int group = score.newGroup();
        score.mark(0, timing.warns(0), starts, ends + STAYS, middle, score.heading(), radius, lasts);
        for (int tick = starts; tick < ends; tick++) {
            score.beat(tick, zone, 0, group, 0, Force.weigh(weight), false, 0);
            score.beat(tick, zone, 1, group, every, null, false, 0);
        }
        score.beat(ends, zone, burst, score.newGroup(), 0, blow.isFelt() ? Force.away(middle, blow.push(), blow.lift()) : null, false, blow.scar());
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", radius), Fact.of("qi_art", "lasts", (float) lasts / TICKS));
    }
}
