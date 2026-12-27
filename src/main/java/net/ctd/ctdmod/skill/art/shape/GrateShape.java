package net.ctd.ctdmod.skill.art.shape;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

/**
 * Rays side by side one way, then others across them: one stands between them.
 *
 * @param rows  how many times that happens
 * @param count rays of each: the middle one goes through whom it aims at
 * @param apart from the middle of one to that of the next, in blocks
 */
public record GrateShape(float range, int rows, int count, float apart, float length, float width, float high, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "grate";
    private static final int STAYS = 14;
    /** Each row is turned from the last one by this, in degrees; the first one is not square to where its author looks. */
    private static final double TURN = 90;
    private static final double LEANS = 45;

    public static final MapCodec<GrateShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(GrateShape::range),
            ExtraCodecs.intRange(1, 12).fieldOf("rows").forGetter(GrateShape::rows),
            ExtraCodecs.intRange(1, 25).fieldOf("count").forGetter(GrateShape::count),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("apart").forGetter(GrateShape::apart),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("length").forGetter(GrateShape::length),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("width").forGetter(GrateShape::width),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("high").forGetter(GrateShape::high),
            Timing.CODEC.forGetter(GrateShape::timing),
            Blow.CODEC.forGetter(GrateShape::blow)).apply(in, GrateShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        double first = score.random().nextDouble() * LEANS;
        for (int row = 0; row < rows; row++) {
            Vec3 prey = score.prey(timing.warns(row));
            Vec3 way = score.heading(first + TURN * row);
            Vec3 aside = Score.turned(way, 90);
            int strikes = timing.strikes(row);
            int group = score.newGroup();
            for (int i = 0; i < count; i++) {
                Vec3 from = prey.add(aside.scale((i - (count - 1) / 2) * apart)).subtract(way.scale(length / 2));
                score.mark(i, timing.warns(row), strikes, strikes + STAYS, from, way, width / 2, length);
                score.beat(strikes, new Zone.Strip(from, way, length, width / 2, high), 1, group, 0, blow.isFelt() ? Force.along(way, blow.push(), blow.lift()) : null, false, 0);
            }
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "width", width), Fact.of("qi_art", "count", count * rows));
    }
}
