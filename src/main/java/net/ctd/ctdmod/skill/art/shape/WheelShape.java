package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

/**
 * Blades that turn low over the ground around their author, like the hands of a clock: one jumps over them.
 *
 * @param inner how far from the middle they start, in blocks: nobody could jump long enough there
 * @param high  whoever has their feet higher is spared, in blocks
 * @param speed degrees per tick, to the right
 * @param lasts ticks
 */
public record WheelShape(int blades, float inner, float radius, float width, float high, float speed, int lasts, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "wheel";
    /** Ticks before the same blade may touch someone again: less than a turn takes. */
    private static final int AGAIN = 12;
    private static final int STAYS = 8;

    public static final MapCodec<WheelShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.intRange(1, 8).fieldOf("blades").forGetter(WheelShape::blades),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("inner").forGetter(WheelShape::inner),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(WheelShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("width").forGetter(WheelShape::width),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("high").forGetter(WheelShape::high),
            Codec.floatRange(-30, 30).fieldOf("speed").forGetter(WheelShape::speed),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(WheelShape::lasts),
            Timing.CODEC.forGetter(WheelShape::timing),
            Blow.CODEC.forGetter(WheelShape::blow)).apply(in, WheelShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public float range() {
        return radius;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.origin());
        int starts = timing.strikes(0);
        for (int blade = 0; blade < blades; blade++) {
            double from = 360.0 * (blade + 0.5) / blades;
            int group = score.newGroup();
            List<Vec3> tips = new ArrayList<>();
            for (int tick = 0; tick < lasts; tick++) {
                Vec3 way = score.heading(from + speed * tick);
                tips.add(middle.add(way.scale(radius)));
                score.beat(starts + tick, new Zone.Strip(middle.add(way.scale(inner)), way, radius - inner, width / 2, high), 1, group, AGAIN,
                        blow.isFelt() ? Force.away(middle, blow.push(), blow.lift()) : null, false, 0);
            }
            Vec3 way = score.heading(from);
            score.mark(blade, timing.warns(0), starts, starts + lasts + STAYS, middle.add(way.scale(inner)), way, width / 2, radius - inner);
            score.track(blade, starts, tips, way, inner);
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", radius), Fact.of("qi_art", "count", blades));
    }
}
