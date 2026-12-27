package net.ctd.ctdmod.skill.art.shape;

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
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A ring that draws in around its author: less and less of the ground is safe.
 *
 * @param from   how wide it is at first, in blocks, and {@code to} once it has closed
 * @param closes ticks that takes
 * @param lasts  ticks in all
 * @param again  ticks from one touch to the next for those left outside
 * @param back   how fast they are sent back inside, in blocks per tick
 */
public record ClosingShape(float from, float to, int closes, int lasts, int again, float high, float back, Timing timing) implements ScoreShape {
    public static final String KIND = "closing";
    /** How far outside it still hurts, in blocks. */
    private static final double OUTSIDE = 24;
    private static final int STAYS = 16;
    private static final int TICKS = 20;

    public static final MapCodec<ClosingShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("from").forGetter(ClosingShape::from),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("to").forGetter(ClosingShape::to),
            ExtraCodecs.POSITIVE_INT.fieldOf("closes").forGetter(ClosingShape::closes),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(ClosingShape::lasts),
            ExtraCodecs.POSITIVE_INT.fieldOf("again").forGetter(ClosingShape::again),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("high").forGetter(ClosingShape::high),
            Codec.floatRange(0, 2).fieldOf("back").forGetter(ClosingShape::back),
            Timing.CODEC.forGetter(ClosingShape::timing)).apply(in, ClosingShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public float range() {
        return from;
    }

    /** How wide it is. @param time ticks since it started */
    public float radius(float time) {
        return Mth.lerp(Mth.clamp(time / closes, 0, 1), from, to);
    }

    /** Its mark is as wide as it is at first, and as long as it is in the end. */
    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.origin());
        int starts = timing.strikes(0);
        score.mark(0, starts, starts + closes, starts + lasts + STAYS, middle, score.heading(), from, to);
        int group = score.newGroup();
        for (int tick = 0; tick < lasts; tick++) {
            Zone zone = new Zone.Rim(middle, radius(tick) + 0.5, from + OUTSIDE, high);
            score.beat(starts + tick, zone, 1, group, again, null, false, 0);
            score.beat(starts + tick, zone, 0, group, 0, Force.draw(middle, back), false, 0);
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", to), Fact.of("qi_art", "lasts", (float) lasts / TICKS));
    }
}
