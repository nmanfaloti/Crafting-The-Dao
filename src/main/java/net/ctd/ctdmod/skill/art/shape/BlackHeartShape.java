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
 * A night opens in its author and draws in all that is around. It closes, nothing moves, and then it bursts.
 *
 * @param field  how far it draws from, in blocks, and {@code draw} how fast, in blocks per tick
 * @param radius of what bursts
 * @param lasts  ticks it draws, and {@code still} those from there to the burst
 */
public record BlackHeartShape(float field, float draw, float radius, float high, int lasts, int still, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "black_heart";
    private static final int STAYS = 18;
    public static final MapCodec<BlackHeartShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("field").forGetter(BlackHeartShape::field),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("draw").forGetter(BlackHeartShape::draw),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(BlackHeartShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("high").forGetter(BlackHeartShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(BlackHeartShape::lasts),
            ExtraCodecs.POSITIVE_INT.fieldOf("still").forGetter(BlackHeartShape::still),
            Timing.CODEC.forGetter(BlackHeartShape::timing),
            Blow.CODEC.forGetter(BlackHeartShape::blow)).apply(in, BlackHeartShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public float range() {
        return field;
    }

    /** Ticks before it bursts. */
    public int bursts() {
        return timing.strikes(0) + lasts + still;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.origin());
        int opens = timing.strikes(0);
        score.mark(0, timing.warns(0), bursts(), bursts() + STAYS, middle, score.heading(), radius, field);
        int drawn = score.newGroup();
        Zone around = new Zone.Disc(middle, field, high);
        for (int tick = opens; tick < opens + lasts; tick++) {
            score.beat(tick, around, 0, drawn, 0, Force.draw(middle, draw), false, 0);
        }
        score.beat(bursts(), new Zone.Disc(middle, radius, high), 1, score.newGroup(), 0, blow.isFelt() ? Force.away(middle, blow.push(), blow.lift()) : null, false, blow.scar());
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", radius));
    }
}
