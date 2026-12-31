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
 * Only a circle of light is left, and it closes. All that is out of it burns; and where people stand in it, black fire is laid that does not go out.
 *
 * @param from   radius of the light when it comes, and {@code to} when it is as small as it gets, after {@code closes} ticks
 * @param again  ticks from one touch of the dark to the next, and of a fire
 * @param fires  how many are laid, of {@code radius} blocks
 */
public record LastLightShape(float field, float from, float to, int closes, int lasts, int again, int fires, float radius, float high, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "last_light";
    /** The mark of the light itself. The others are the fires. */
    public static final int LIGHT = 100;
    private static final int STAYS = 12;
    public static final MapCodec<LastLightShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("field").forGetter(LastLightShape::field),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("from").forGetter(LastLightShape::from),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("to").forGetter(LastLightShape::to),
            ExtraCodecs.POSITIVE_INT.fieldOf("closes").forGetter(LastLightShape::closes),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(LastLightShape::lasts),
            ExtraCodecs.POSITIVE_INT.fieldOf("again").forGetter(LastLightShape::again),
            ExtraCodecs.POSITIVE_INT.fieldOf("fires").forGetter(LastLightShape::fires),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(LastLightShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 6f).forGetter(LastLightShape::high),
            Timing.CODEC.forGetter(LastLightShape::timing),
            Blow.CODEC.forGetter(LastLightShape::blow)).apply(in, LastLightShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public float range() {
        return field;
    }

    /** @param since ticks since the light came */
    public float light(float since) {
        return Mth.lerp(Mth.clamp(since / closes, 0, 1), from, to);
    }

    /** A place that is in the light when it is at its smallest, near them. */
    private Vec3 inside(Vec3 middle, Vec3 prey) {
        Vec3 off = prey.subtract(middle).multiply(1, 0, 1);
        double most = Math.max(0, to - radius * 0.5);
        return off.length() <= most ? prey : middle.add(off.normalize().scale(most));
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.origin());
        int comes = timing.warn();
        int ends = comes + lasts;
        score.mark(LIGHT, 0, comes, ends + STAYS, middle, score.heading(), from, to);
        int dark = score.newGroup();
        for (int tick = 0; tick <= lasts; tick += again) {
            score.beat(comes + tick, new Zone.Rim(middle, light(tick) + 0.6, field, high), 1, dark, again, null, false, 0);
        }
        int burns = score.newGroup();
        for (int i = 0; i < fires; i++) {
            int strikes = timing.strikes(i);
            Vec3 place = score.ground(inside(middle, score.prey(timing.warns(i))));
            score.mark(i, timing.warns(i), strikes, ends + STAYS, place, score.heading(), radius, high);
            for (int tick = strikes; tick <= ends; tick += again) {
                score.beat(tick, new Zone.Disc(place, radius, high), 1, burns, again, tick == strikes && blow.isFelt() ? Force.away(place, blow.push(), blow.lift()) : null, false, 0);
            }
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", to), Fact.of("qi_art", "count", fires));
    }
}
