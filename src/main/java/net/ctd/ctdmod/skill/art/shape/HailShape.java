package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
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
 * Waves that cross a whole field, each from another side. Only what stands behind one of the stakes that rose there is spared.
 *
 * @param radius  of the field, in blocks
 * @param stakes  how many, and {@code apart} how far they are from the middle
 * @param lee     how long the shelter behind one is, and {@code wide} half of its width, in blocks
 * @param waves   how many
 * @param passes  ticks one takes to pass
 */
public record HailShape(float range, float radius, int stakes, float apart, float lee, float wide, int waves, int passes, float high, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "hail";
    /** From this index on, a mark is a stake. The others are the waves, that go along their way over the whole field. */
    public static final int STAKES = 100;
    /** Two waves come this far from each other, in degrees, give or take. */
    private static final double TURN = 120;
    private static final double ANYHOW = 24;
    private static final int STAYS = 14;
    public static final MapCodec<HailShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(HailShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(HailShape::radius),
            ExtraCodecs.intRange(1, 16).fieldOf("stakes").forGetter(HailShape::stakes),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("apart").forGetter(HailShape::apart),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("lee").forGetter(HailShape::lee),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("wide").forGetter(HailShape::wide),
            ExtraCodecs.intRange(1, 8).fieldOf("waves").forGetter(HailShape::waves),
            ExtraCodecs.POSITIVE_INT.fieldOf("passes").forGetter(HailShape::passes),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 6f).forGetter(HailShape::high),
            Timing.CODEC.forGetter(HailShape::timing),
            Blow.CODEC.forGetter(HailShape::blow)).apply(in, HailShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.prey(0));
        double turn = score.random().nextDouble() * 360;
        int ends = timing.strikes(waves - 1) + passes + STAYS;
        List<Vec3> posts = new ArrayList<>();
        for (int i = 0; i < stakes; i++) {
            Vec3 way = Score.turned(score.heading(), turn + 360.0 * i / stakes);
            Vec3 post = score.ground(middle.add(way.scale(apart * (0.9 + 0.2 * score.random().nextDouble()))));
            posts.add(post);
            score.mark(STAKES + i, 0, timing.warn() / 2, ends, post, way, wide, lee);
        }
        for (int wave = 0; wave < waves; wave++) {
            Vec3 way = Score.turned(score.heading(), turn + TURN * wave + ANYHOW * (score.random().nextDouble() * 2 - 1));
            Vec3 edge = middle.subtract(way.scale(radius));
            int strikes = timing.strikes(wave);
            score.mark(wave, timing.warns(wave), strikes, strikes + passes, edge, way, radius, 2 * radius);
            List<Zone> lees = posts.stream().<Zone>map(post -> new Zone.Strip(post, way, lee, wide, high)).toList();
            Zone zone = new Zone.Sheltered(new Zone.Disc(middle, radius, high), lees);
            int group = score.newGroup();
            for (int tick = 0; tick < passes; tick++) {
                score.beat(strikes + tick, zone, 1, group, 0, blow.isFelt() ? Force.along(way, blow.push(), blow.lift()) : null, false, tick == 0 ? blow.scar() : 0);
            }
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", radius), Fact.of("qi_art", "count", waves));
    }
}
