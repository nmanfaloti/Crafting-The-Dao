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
 * A ring that closes around a place: whoever goes through it is hurt and thrown back inside.
 *
 * @param posts how many things stand on it, that make it be seen
 * @param lasts ticks
 * @param again ticks from one touch to the next
 * @param back  how fast it sends back to its middle, in blocks per tick
 */
public record CageShape(Aim aim, float range, float radius, float high, int posts, int lasts, int again, float back, Timing timing) implements ScoreShape {
    public static final String KIND = "cage";
    /** Half of the thickness of the ring, in blocks. */
    private static final double HALF = 0.9;
    private static final int STAYS = 14;
    private static final int TICKS = 20;

    public static final MapCodec<CageShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Aim.CODEC.optionalFieldOf("aim", Aim.TARGET).forGetter(CageShape::aim),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(CageShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(CageShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("high").forGetter(CageShape::high),
            ExtraCodecs.intRange(3, 64).fieldOf("posts").forGetter(CageShape::posts),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(CageShape::lasts),
            ExtraCodecs.POSITIVE_INT.fieldOf("again").forGetter(CageShape::again),
            Codec.floatRange(0, 2).fieldOf("back").forGetter(CageShape::back),
            Timing.CODEC.forGetter(CageShape::timing)).apply(in, CageShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = aim.at(score, timing.warns(0));
        int starts = timing.strikes(0);
        for (int i = 0; i < posts; i++) {
            double angle = Mth.TWO_PI * i / posts;
            Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            score.mark(i, timing.warns(0), starts, starts + lasts + STAYS, score.ground(middle.add(out.scale(radius))), out.reverse(), (float) (Math.PI * radius / posts), lasts);
        }
        Zone ring = new Zone.Rim(middle, radius - HALF, radius + HALF, high);
        int group = score.newGroup();
        for (int tick = starts; tick < starts + lasts; tick++) {
            score.beat(tick, ring, 1, group, again, null, false, 0);
            score.beat(tick, ring, 0, group, 0, Force.draw(middle, back), false, 0);
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", radius), Fact.of("qi_art", "lasts", (float) lasts / TICKS));
    }
}
