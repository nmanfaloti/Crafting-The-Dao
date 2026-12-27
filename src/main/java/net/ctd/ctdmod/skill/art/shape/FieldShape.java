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
 * A place that Qi holds for a while, then lets go of at once.
 *
 * @param lasts ticks
 * @param again ticks from one touch to the next
 * @param draw  how fast it draws to its middle, in blocks per tick; it drives away if negative
 * @param burst strength of the end, as many times that of a touch; 0 for none
 */
public record FieldShape(Aim aim, float range, float radius, float high, int lasts, int again, float draw, float burst, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "field";
    private static final int STAYS = 14;
    private static final int TICKS = 20;

    public static final MapCodec<FieldShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Aim.CODEC.optionalFieldOf("aim", Aim.TARGET).forGetter(FieldShape::aim),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(FieldShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(FieldShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 4f).forGetter(FieldShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(FieldShape::lasts),
            ExtraCodecs.POSITIVE_INT.fieldOf("again").forGetter(FieldShape::again),
            Codec.floatRange(-1, 1).optionalFieldOf("draw", 0f).forGetter(FieldShape::draw),
            Codec.floatRange(0, 100).optionalFieldOf("burst", 0f).forGetter(FieldShape::burst),
            Timing.CODEC.forGetter(FieldShape::timing),
            Blow.CODEC.forGetter(FieldShape::blow)).apply(in, FieldShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = aim.at(score, timing.warns(0));
        int starts = timing.strikes(0);
        int ends = starts + lasts;
        Zone zone = new Zone.Disc(middle, radius, high);
        int group = score.newGroup();
        score.mark(0, timing.warns(0), starts, ends + STAYS, middle, score.heading(), radius, lasts);
        for (int tick = starts; tick < ends; tick++) {
            if (draw != 0) {
                score.beat(tick, zone, 0, group, 0, Force.draw(middle, draw), false, 0);
            }
            score.beat(tick, zone, 1, group, again, null, false, 0);
        }
        if (burst > 0) {
            score.beat(ends, zone, burst, score.newGroup(), 0, blow.isFelt() ? Force.away(middle, blow.push(), blow.lift()) : null, false, blow.scar());
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", radius), Fact.of("qi_art", "lasts", (float) lasts / TICKS));
    }
}
