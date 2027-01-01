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
 * It is not its author who cuts, but their reflection, under the water, across from them: each cut comes from the other side of whom it is for.
 *
 * @param far    how far from them the reflection stands, in blocks
 * @param length of a cut, and {@code half} of its width
 */
public record ReflectionShape(float range, int count, float far, float length, float half, float high, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "reflection";
    /** How far each one is turned from the last, to a side then to the other, in degrees. */
    private static final double TURNS = 55;
    private static final int LIES = 12;
    public static final MapCodec<ReflectionShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(ReflectionShape::range),
            ExtraCodecs.intRange(1, 12).fieldOf("count").forGetter(ReflectionShape::count),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("far").forGetter(ReflectionShape::far),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("length").forGetter(ReflectionShape::length),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("half").forGetter(ReflectionShape::half),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 3f).forGetter(ReflectionShape::high),
            Timing.CODEC.forGetter(ReflectionShape::timing),
            Blow.CODEC.forGetter(ReflectionShape::blow)).apply(in, ReflectionShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        int side = score.random().nextBoolean() ? 1 : -1;
        for (int i = 0; i < count; i++) {
            Vec3 prey = score.prey(timing.warns(i));
            // from beyond them, back towards its author
            Vec3 way = Score.turned(score.toward(prey).scale(-1), i == 0 ? 0 : (i % 2 == 0 ? side : -side) * TURNS);
            Vec3 from = score.ground(prey.subtract(way.scale(far)));
            int strikes = timing.strikes(i);
            score.mark(i, timing.warns(i), strikes, strikes + LIES, from, way, half, length);
            score.beat(strikes, new Zone.Strip(from, way, length, half, high), 1, score.newGroup(), 0, blow.isFelt() ? Force.along(way, blow.push(), blow.lift()) : null, false, blow.scar());
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "count", count));
    }
}
