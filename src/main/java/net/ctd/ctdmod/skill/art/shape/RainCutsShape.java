package net.ctd.ctdmod.skill.art.shape;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

/**
 * Cuts are drawn in the air one after the other and stay there, thin as rain. Then all of them open: one has to stand where none goes.
 *
 * @param radius of where they are drawn, in blocks
 * @param half   of the width of one
 * @param waits  ticks from the last that is drawn to the moment when they open
 */
public record RainCutsShape(float range, int count, float radius, float half, float high, int waits, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "rain_cuts";
    private static final int LIES = 10;
    public static final MapCodec<RainCutsShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(RainCutsShape::range),
            ExtraCodecs.intRange(1, 24).fieldOf("count").forGetter(RainCutsShape::count),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(RainCutsShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("half").forGetter(RainCutsShape::half),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 4f).forGetter(RainCutsShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("waits").forGetter(RainCutsShape::waits),
            Timing.CODEC.forGetter(RainCutsShape::timing),
            Blow.CODEC.forGetter(RainCutsShape::blow)).apply(in, RainCutsShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    public int opens() {
        return timing.strikes(count - 1) + waits;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.prey(0);
        double turn = score.random().nextDouble() * 180;
        int group = score.newGroup();
        for (int i = 0; i < count; i++) {
            // the first goes through them; the others fan out, each at its own side of the middle
            double angle = turn + 180.0 * i / count;
            double aside = i == 0 ? 0 : (i % 2 == 0 ? 1 : -1) * radius * (0.25 + 0.5 * score.random().nextDouble());
            Vec3 way = Score.turned(score.heading(), angle);
            double reach = Math.sqrt(radius * radius - aside * aside);
            Vec3 from = middle.add(Score.turned(way, 90).scale(aside)).subtract(way.scale(reach));
            score.mark(i, timing.strikes(i), opens(), opens() + LIES, from, way, half, (float) (2 * reach));
            score.beat(opens(), new Zone.Strip(from, way, 2 * reach, half, high), 1, group, 0, null, false, blow.scar());
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "count", count), Fact.of("qi_art", "radius", radius));
    }
}
