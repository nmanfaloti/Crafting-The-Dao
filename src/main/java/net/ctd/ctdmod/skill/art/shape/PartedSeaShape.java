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
 * Walls of water run over the ground, each cut in two by the blade: one stands where it was cut.
 *
 * @param length how far each runs, {@code speed} blocks in a tick
 * @param half   of its width, {@code parted} that of the way through, and {@code off} how far that is from whom it is for, to a side then to the other
 * @param behind how far behind its author it rises, in blocks
 */
public record PartedSeaShape(float range, int waves, float length, float half, float parted, float off, float behind, float high, float speed, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "parted_sea";
    private static final Codec<Float> SOME = Codec.floatRange(0, Float.MAX_VALUE);
    public static final MapCodec<PartedSeaShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(PartedSeaShape::range),
            ExtraCodecs.intRange(1, 8).optionalFieldOf("waves", 1).forGetter(PartedSeaShape::waves),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("length").forGetter(PartedSeaShape::length),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("half").forGetter(PartedSeaShape::half),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("parted").forGetter(PartedSeaShape::parted),
            SOME.fieldOf("off").forGetter(PartedSeaShape::off),
            SOME.optionalFieldOf("behind", 0f).forGetter(PartedSeaShape::behind),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 6f).forGetter(PartedSeaShape::high),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(PartedSeaShape::speed),
            Timing.CODEC.forGetter(PartedSeaShape::timing),
            Blow.CODEC.forGetter(PartedSeaShape::blow)).apply(in, PartedSeaShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        int first = score.random().nextBoolean() ? 1 : -1;
        for (int i = 0; i < waves; i++) {
            Vec3 prey = score.prey(timing.warns(i));
            Vec3 way = score.toward(prey);
            Vec3 aside = Score.turned(way, 90);
            Vec3 start = score.ground(score.origin().subtract(way.scale(behind)));
            // where the way through is, from the middle of the wall
            double on = Math.max(-half + parted, Math.min(half - parted, prey.subtract(start).dot(aside) + (i % 2 == 0 ? first : -first) * off));
            int ticks = (int) Math.ceil(length / speed);
            int leaves = timing.strikes(i);
            score.mark(i, timing.warns(i), leaves, leaves + ticks, start.add(aside.scale(on)), way, parted, length);
            score.track(i, leaves, List.of(start, start.add(way.scale(length))), way, half);
            double left = on - parted + half;
            double right = half - on - parted;
            int group = score.newGroup();
            for (int tick = 0; tick < ticks; tick++) {
                Vec3 at = start.add(way.scale(tick * speed));
                double thick = Math.max(speed, 1);
                side(score, leaves + tick, at.add(aside.scale(-half + left / 2)), way, thick, left / 2, group);
                side(score, leaves + tick, at.add(aside.scale(half - right / 2)), way, thick, right / 2, group);
            }
        }
    }

    private void side(Score score, int at, Vec3 from, Vec3 way, double thick, double wide, int group) {
        if (wide > 0.1) {
            score.beat(at, new Zone.Strip(from, way, thick, wide, high), 1, group, 0, blow.isFelt() ? Force.along(way, blow.push(), blow.lift()) : null, true, blow.scar());
        }
    }

    @Override
    public List<Fact> facts() {
        return waves > 1 ? List.of(Fact.of("qi_art", "count", waves)) : List.of();
    }
}
