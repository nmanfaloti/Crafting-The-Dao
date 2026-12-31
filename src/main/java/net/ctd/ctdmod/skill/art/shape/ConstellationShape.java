package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

/**
 * Constellations are drawn on the ground, one after the other, and each of their lines becomes a wall of lightning. One of them is always
 * drawn right under whom it is for; the next is told while the walls of the one before still stand.
 *
 * @param size  how far their stars are from the middle, in blocks
 * @param half  of the thickness of a wall, in blocks, and {@code high} its height
 * @param lasts ticks the walls of each stand, and {@code again} from one touch to the next
 */
public record ConstellationShape(List<Figure> figures, Aim aim, float range, float size, float half, float high, int lasts, int again, Timing timing) implements ScoreShape {
    public static final String KIND = "constellation";
    /** Room between the numbers of the lines of two figures. */
    public static final int FIGURE = 100;
    private static final int STAYS = 6;
    private static final int TICKS = 20;
    public static final MapCodec<ConstellationShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.nonEmptyList(Figure.CODEC.listOf()).fieldOf("figures").forGetter(ConstellationShape::figures),
            Aim.CODEC.optionalFieldOf("aim", Aim.TARGET).forGetter(ConstellationShape::aim),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(ConstellationShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("size").forGetter(ConstellationShape::size),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("half").forGetter(ConstellationShape::half),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("high").forGetter(ConstellationShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(ConstellationShape::lasts),
            Codec.INT.optionalFieldOf("again", 12).forGetter(ConstellationShape::again),
            Timing.CODEC.forGetter(ConstellationShape::timing)).apply(in, ConstellationShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        for (int i = 0; i < figures.size(); i++) {
            Figure figure = figures.get(i);
            int warns = timing.warns(i);
            int strikes = timing.strikes(i);
            Vec3 prey = score.prey(warns);
            double turn = score.random().nextDouble() * 360;
            List<Zone.Thread> lines = under(score, figure, aim == Aim.AUTHOR ? score.origin() : prey, prey, turn);
            for (int line = 0; line < lines.size(); line++) {
                Vec3 off = lines.get(line).to().subtract(lines.get(line).from()).multiply(1, 0, 1);
                score.mark(FIGURE * i + line, warns, strikes, strikes + lasts + STAYS, lines.get(line).from(), off.normalize(), half, (float) off.length());
            }
            Zone walls = new Zone.Threads(lines, prey.y, half, high);
            int group = score.newGroup();
            for (int tick = 0; tick < lasts; tick++) {
                score.beat(strikes + tick, walls, 1, group, again, null, false, 0);
            }
        }
    }

    /** Its lines, moved for the nearest of them to go through someone. */
    private List<Zone.Thread> under(Score score, Figure figure, Vec3 middle, Vec3 prey, double turn) {
        Vec3 ahead = Score.turned(score.heading(), turn);
        Vec3 aside = Score.turned(ahead, 90);
        List<Vec3> stars = new ArrayList<>();
        for (double[] star : figure.stars) {
            stars.add(middle.add(aside.scale(star[0] * size)).add(ahead.scale(star[1] * size)));
        }
        Vec3 nearest = null;
        for (int[] tie : figure.ties) {
            Vec3 on = nearest(stars.get(tie[0]), stars.get(tie[1]), prey);
            nearest = nearest == null || on.distanceToSqr(prey) < nearest.distanceToSqr(prey) ? on : nearest;
        }
        Vec3 moved = prey.subtract(nearest).multiply(1, 0, 1);
        List<Zone.Thread> lines = new ArrayList<>();
        for (int[] tie : figure.ties) {
            lines.add(new Zone.Thread(score.ground(stars.get(tie[0]).add(moved)), score.ground(stars.get(tie[1]).add(moved))));
        }
        return lines;
    }

    private static Vec3 nearest(Vec3 from, Vec3 to, Vec3 at) {
        Vec3 line = to.subtract(from).multiply(1, 0, 1);
        double along = Math.clamp(at.subtract(from).multiply(1, 0, 1).dot(line) / line.lengthSqr(), 0, 1);
        return from.add(line.scale(along));
    }

    @Override
    public List<SkillEffect.Fact> facts() {
        return List.of(SkillEffect.Fact.of("qi_art", "radius", size), SkillEffect.Fact.of("qi_art", "lasts", (float) (timing.strikes(figures.size() - 1) + lasts) / TICKS));
    }
}
