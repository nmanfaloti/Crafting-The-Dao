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
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Rings of Qi that open around their author.
 *
 * @param speed in blocks per tick
 * @param high  whoever jumps higher than this is spared, in blocks
 * @param bare  whether a wall protects from it
 */
public record WaveShape(int count, float radius, float speed, float high, boolean bare, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "wave";

    public static final MapCodec<WaveShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.intRange(1, 16).optionalFieldOf("count", 1).forGetter(WaveShape::count),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(WaveShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(WaveShape::speed),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("high").forGetter(WaveShape::high),
            Codec.BOOL.optionalFieldOf("walls_protect", true).forGetter(WaveShape::bare),
            Timing.CODEC.forGetter(WaveShape::timing),
            Blow.CODEC.forGetter(WaveShape::blow)).apply(in, WaveShape::new));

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
        Vec3 middle = score.origin();
        for (int i = 0; i < count; i++) {
            int starts = timing.strikes(i);
            int ticks = Mth.ceil(radius / speed);
            int group = score.newGroup();
            score.mark(i, timing.warns(i), starts, starts + ticks, middle, score.heading(), radius, speed);
            for (int tick = 0; tick < ticks; tick++) {
                score.beat(starts + tick, new Zone.Rim(middle, tick * speed, Math.min(radius, (tick + 1) * speed), high), 1, group, 0,
                        blow.isFelt() ? Force.away(middle, blow.push(), blow.lift()) : null, bare, 0);
            }
            if (blow.scar() > 0) {
                score.beat(starts, new Zone.Disc(middle, radius / 3, high), 0, score.newGroup(), 0, null, false, blow.scar());
            }
        }
    }

    @Override
    public List<Fact> facts() {
        return count > 1 ? List.of(Fact.of("qi_art", "count", count)) : List.of();
    }
}
