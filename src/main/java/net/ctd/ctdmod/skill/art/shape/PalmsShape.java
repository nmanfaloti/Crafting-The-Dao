package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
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
 * Hands as high as a wall, side by side, that cross the place of whom they are for. One of them is missing: never right before them,
 * always near enough to be reached.
 *
 * @param rows   how many times that happens, each turned from the last one by {@code turn} degrees
 * @param slots  places in a row; if there is one, no hand is missing
 * @param faces  whether each row is two, that come from both sides and meet
 * @param width  of each hand, in blocks
 * @param from   how far from whom they are for they stand up, in blocks
 * @param speed  in blocks per tick
 */
public record PalmsShape(float range, int rows, float turn, int slots, boolean faces, float width, float depth, float high, float from, float speed, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "palms";
    /** The hand that is missing is at most this many places from whom they are for. */
    private static final int REACH = 2;

    public static final MapCodec<PalmsShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(PalmsShape::range),
            ExtraCodecs.intRange(1, 8).optionalFieldOf("rows", 1).forGetter(PalmsShape::rows),
            Codec.FLOAT.optionalFieldOf("turn", 0f).forGetter(PalmsShape::turn),
            ExtraCodecs.intRange(1, 15).fieldOf("slots").forGetter(PalmsShape::slots),
            Codec.BOOL.optionalFieldOf("faces", false).forGetter(PalmsShape::faces),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("width").forGetter(PalmsShape::width),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("depth").forGetter(PalmsShape::depth),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("high").forGetter(PalmsShape::high),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("from").forGetter(PalmsShape::from),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(PalmsShape::speed),
            Timing.CODEC.forGetter(PalmsShape::timing),
            Blow.CODEC.forGetter(PalmsShape::blow)).apply(in, PalmsShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        for (int row = 0; row < rows; row++) {
            int hole = (1 + score.random().nextInt(REACH)) * (score.random().nextBoolean() ? 1 : -1);
            Vec3 prey = score.prey(timing.warns(row));
            Vec3 way = score.heading(turn * row);
            int group = score.newGroup();
            cross(score, row, group, prey, way, hole);
            if (faces) {
                // seen from the other side
                cross(score, row, group, prey, way.reverse(), -hole);
            }
        }
    }

    private void cross(Score score, int row, int group, Vec3 prey, Vec3 way, int hole) {
        Vec3 aside = Score.turned(way, 90);
        // two that meet stop against each other
        float far = faces ? from - depth / 2 : 2 * from;
        int ticks = (int) Math.ceil(far / speed);
        int starts = timing.strikes(row);
        int side = slots / 2;
        for (int slot = -side; slot <= side; slot++) {
            if (slots > 1 && slot == hole) {
                continue;
            }
            Vec3 start = prey.add(aside.scale(slot * width)).subtract(way.scale(from));
            List<Vec3> points = new ArrayList<>();
            for (int tick = 0; tick <= ticks; tick++) {
                points.add(start.add(way.scale(Math.min(far, tick * speed))));
            }
            score.mark(row, timing.warns(row), starts, starts + ticks, start, way, width / 2, far);
            score.track(row, starts, points, way, width / 2);
        }
        for (int tick = 0; tick <= ticks; tick++) {
            Vec3 on = prey.subtract(way.scale(from - Math.min(far, tick * speed) + depth / 2));
            if (slots == 1) {
                wall(score, starts + tick, on, way, aside, -0.5, 0.5, group);
            } else {
                wall(score, starts + tick, on, way, aside, -side - 0.5, hole - 0.5, group);
                wall(score, starts + tick, on, way, aside, hole + 0.5, side + 0.5, group);
            }
        }
    }

    /** From one place of the row to another. */
    private void wall(Score score, int at, Vec3 on, Vec3 way, Vec3 aside, double left, double right, int group) {
        if (right > left) {
            score.beat(at, new Zone.Strip(on.add(aside.scale((left + right) / 2 * width)), way, depth, (right - left) / 2 * width, high), 1, group, 0,
                    blow.isFelt() ? Force.along(way, blow.push(), blow.lift()) : null, false, 0);
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "width", width * slots));
    }
}
