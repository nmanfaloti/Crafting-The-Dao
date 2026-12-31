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
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A ring that closes on whom it is for, with one way out, always as wide; then all of it meets in the middle.
 *
 * @param from   how wide it is at first, in blocks
 * @param closes ticks it takes to close
 * @param gap    width of the way out, in blocks
 * @param heart  how far around the middle its end strikes, in blocks
 * @param finale strength of the end, as many times that of the ring
 */
public record NeedleRingShape(float range, float from, int closes, float gap, float high, float heart, float finale, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "needle_ring";
    /** How thick it is, in blocks. */
    private static final double THICK = 0.7;
    private static final int STAYS = 16;
    public static final MapCodec<NeedleRingShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(NeedleRingShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("from").forGetter(NeedleRingShape::from),
            ExtraCodecs.POSITIVE_INT.fieldOf("closes").forGetter(NeedleRingShape::closes),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("gap").forGetter(NeedleRingShape::gap),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 4f).forGetter(NeedleRingShape::high),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("heart").forGetter(NeedleRingShape::heart),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("finale", 1f).forGetter(NeedleRingShape::finale),
            Timing.CODEC.forGetter(NeedleRingShape::timing),
            Blow.CODEC.forGetter(NeedleRingShape::blow)).apply(in, NeedleRingShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    /** How wide it is. @param time ticks since it left: slowly at first, then faster */
    public static float radius(float from, int closes, float time) {
        float gone = Mth.clamp(time / closes, 0, 1);
        return from * (1 - gone * (0.55f + 0.45f * gone));
    }

    /** Two marks: the ring, as long as it takes to close, whose way is that of the way out; then its end, as long as this is wide. */
    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.prey(timing.warns(0)));
        Vec3 out = Score.turned(score.heading(), score.random().nextDouble() * 360);
        int starts = timing.strikes(0);
        int ends = starts + closes;
        score.mark(0, timing.warns(0), starts, ends, middle, out, from, closes);
        score.mark(1, timing.warns(0), ends, ends + STAYS, middle, out, heart, gap);
        int group = score.newGroup();
        for (int tick = 0; tick < closes; tick++) {
            double far = radius(from, closes, tick);
            score.beat(starts + tick, new Zone.Breached(new Zone.Rim(middle, Math.max(0, far - THICK / 2), far + THICK / 2, high), out, gap / 2), 1, group, 0, null, false, 0);
        }
        score.beat(ends, new Zone.Disc(middle, heart, high), finale, score.newGroup(), 0, blow.isFelt() ? Force.away(middle, blow.push(), blow.lift()) : null, false, blow.scar());
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", from));
    }
}
