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
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Water that turns, and carries round whoever is in it. The way out is with it.
 *
 * @param lasts ticks
 * @param again ticks from one touch to the next
 * @param heart how far from the middle it hurts, in blocks
 * @param turn  how much it carries round, in blocks per tick; {@code draw} how much it draws to its middle
 * @param burst strength of the end, as many times that of a touch; 0 for none
 */
public record EddyShape(Aim aim, float range, float radius, float heart, float high, int lasts, int again, float turn, float draw, float burst, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "eddy";
    private static final int STAYS = 14;
    private static final int TICKS = 20;

    public static final MapCodec<EddyShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Aim.CODEC.optionalFieldOf("aim", Aim.TARGET).forGetter(EddyShape::aim),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(EddyShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(EddyShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("heart").forGetter(EddyShape::heart),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 3f).forGetter(EddyShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(EddyShape::lasts),
            ExtraCodecs.POSITIVE_INT.fieldOf("again").forGetter(EddyShape::again),
            Codec.floatRange(0, 1).fieldOf("turn").forGetter(EddyShape::turn),
            Codec.floatRange(0, 1).fieldOf("draw").forGetter(EddyShape::draw),
            Codec.floatRange(0, 100).optionalFieldOf("burst", 0f).forGetter(EddyShape::burst),
            Timing.CODEC.forGetter(EddyShape::timing),
            Blow.CODEC.forGetter(EddyShape::blow)).apply(in, EddyShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(aim.at(score, timing.warns(0)));
        int starts = timing.strikes(0);
        int ends = starts + lasts;
        Zone all = new Zone.Disc(middle, radius, high);
        Zone hurts = new Zone.Disc(middle, heart, high);
        int group = score.newGroup();
        score.mark(0, timing.warns(0), starts, ends + STAYS, middle, score.heading(), radius, lasts);
        for (int tick = starts; tick < ends; tick++) {
            score.beat(tick, all, 0, group, 0, Force.round(middle, turn, 0), false, 0);
            score.beat(tick, all, 0, group, 0, Force.draw(middle, draw), false, 0);
            score.beat(tick, hurts, 1, group, again, null, false, 0);
        }
        if (burst > 0) {
            score.beat(ends, all, burst, score.newGroup(), 0, blow.isFelt() ? Force.away(middle, blow.push(), blow.lift()) : null, false, blow.scar());
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", radius), Fact.of("qi_art", "lasts", (float) lasts / TICKS));
    }
}
