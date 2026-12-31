package net.ctd.ctdmod.skill.art.shape;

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

import java.util.ArrayList;
import java.util.List;

/**
 * Threads that fly straight ahead one after the other, wind round whom they reach and bring them back. Narrow: one runs across.
 *
 * @param count  how many of them
 * @param spread degrees between two of them: the middle one goes to whom it is for
 * @param width  in blocks
 * @param speed  in blocks per tick
 * @param hook   how much of the way back they are thrown over
 */
public record ThreadShape(int count, float spread, float range, float width, float speed, float hook, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "thread";
    private static final float HIGH = 3;
    /** Ticks it is still seen once it has gone all its way. */
    private static final int STAYS = 14;

    public static final MapCodec<ThreadShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.intRange(1, 8).optionalFieldOf("count", 1).forGetter(ThreadShape::count),
            Codec.floatRange(0, 90).optionalFieldOf("spread", 0f).forGetter(ThreadShape::spread),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(ThreadShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("width").forGetter(ThreadShape::width),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(ThreadShape::speed),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("hook").forGetter(ThreadShape::hook),
            Timing.CODEC.forGetter(ThreadShape::timing),
            Blow.CODEC.forGetter(ThreadShape::blow)).apply(in, ThreadShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        Vec3 from = score.origin();
        int ticks = Mth.ceil(range / speed);
        for (int i = 0; i < count; i++) {
            int leaves = timing.strikes(i);
            // the first one goes straight to them, the others to either side of it
            Vec3 way = Score.turned(score.toward(score.prey(timing.warns(i))), spread * ((i + 1) / 2) * (i % 2 == 0 ? 1 : -1));
            int group = score.newGroup();
            score.mark(i, timing.warns(i), leaves, leaves + ticks + STAYS, from, way, width / 2, range);
            List<Vec3> points = new ArrayList<>();
            for (int tick = 0; tick <= ticks; tick++) {
                points.add(from.add(way.scale(Math.min(range, tick * speed))));
                if (tick < ticks) {
                    score.beat(leaves + tick, new Zone.Strip(points.get(tick), way, Math.min(speed, range - tick * speed), width / 2, HIGH), 1, group, 0,
                            Force.back(from, hook, blow.lift()), false, 0);
                }
            }
            score.track(i, leaves, points, way, width / 2);
        }
    }

    @Override
    public List<Fact> facts() {
        return count > 1 ? List.of(Fact.of("qi_art", "count", count)) : List.of();
    }
}
