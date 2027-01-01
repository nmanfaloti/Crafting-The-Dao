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
 * A single cut, from one edge of the world to the other. It is either low, and one jumps over it, or high, and one crouches under it.
 *
 * @param field how far it goes from its author, in blocks
 * @param cuts  how many, one after the other, each low or high
 * @param low   a low one spares whoever is higher than this over the ground
 * @param over  a high one spares whoever is no higher than this: less than someone who stands, more than someone who crouches
 */
public record MoonCutShape(float field, int cuts, float low, float over, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "moon_cut";
    private static final float HIGH = 4;
    private static final int LIES = 24;
    public static final MapCodec<MoonCutShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("field").forGetter(MoonCutShape::field),
            ExtraCodecs.intRange(1, 12).optionalFieldOf("cuts", 1).forGetter(MoonCutShape::cuts),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("low").forGetter(MoonCutShape::low),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("over").forGetter(MoonCutShape::over),
            Timing.CODEC.forGetter(MoonCutShape::timing),
            Blow.CODEC.forGetter(MoonCutShape::blow)).apply(in, MoonCutShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public float range() {
        return field;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.origin());
        for (int i = 0; i < cuts; i++) {
            boolean high = score.random().nextBoolean();
            int strikes = timing.strikes(i);
            Zone all = new Zone.Disc(middle, field, high ? HIGH : low);
            // the length of its mark is how high it goes
            score.mark(i, timing.warns(i), strikes, strikes + LIES, middle, score.heading(90 * i), field, high ? over : low / 2);
            score.beat(strikes, high ? new Zone.Over(all, middle.y + over) : all, 1, score.newGroup(), 0, blow.isFelt() ? Force.away(middle, blow.push(), blow.lift()) : null, false, blow.scar());
        }
    }

    /** Whether that cut goes over whoever crouches. */
    public boolean isHigh(float length) {
        return length >= over;
    }

    @Override
    public List<Fact> facts() {
        return cuts > 1 ? List.of(Fact.of("qi_art", "count", cuts)) : List.of();
    }
}
