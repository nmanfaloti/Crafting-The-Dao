package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

/**
 * The dark falls on the whole field and hurts all those in it. Lanterns in a ring keep it away around them, each touching the next; one after
 * the other, the nearest to whom it is for goes out.
 *
 * @param radius  of the ring, and {@code field} of the dark, in blocks
 * @param lit     how far a lantern protects, in blocks
 * @param out     how many go out
 * @param lasts   ticks from the last one that goes out to the end
 * @param again   ticks from one touch of the dark to the next
 */
public record LanternsShape(int count, float radius, float field, float lit, int out, int lasts, int again, float high, Timing timing) implements ScoreShape {
    public static final String KIND = "lanterns";
    /** The index of the mark that is the dark itself. The others are the lanterns: they strike as they go out. */
    public static final int DARK = -1;
    /** Ticks from the lanterns to the dark: one sees where to run. */
    private static final int LIGHTS = 30;
    private static final int STAYS = 10;
    private static final int TICKS = 20;
    public static final MapCodec<LanternsShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.intRange(3, 24).fieldOf("count").forGetter(LanternsShape::count),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(LanternsShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("field").forGetter(LanternsShape::field),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("lit").forGetter(LanternsShape::lit),
            ExtraCodecs.POSITIVE_INT.fieldOf("out").forGetter(LanternsShape::out),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(LanternsShape::lasts),
            ExtraCodecs.POSITIVE_INT.fieldOf("again").forGetter(LanternsShape::again),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 8f).forGetter(LanternsShape::high),
            Timing.CODEC.forGetter(LanternsShape::timing)).apply(in, LanternsShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public float range() {
        return field;
    }

    private int falls() {
        return LIGHTS;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.origin());
        int ends = falls() + timing.strikes(out - 1) + lasts;
        int[] goes = new int[count];
        List<Vec3> posts = IntStream.range(0, count).mapToObj(i -> score.ground(middle.add(score.heading(360.0 * i / count).scale(radius)))).toList();
        Arrays.fill(goes, ends);
        score.mark(DARK, 0, falls(), ends + STAYS, middle, score.heading(), field, 0);
        for (int i = 0; i < out; i++) {
            Vec3 prey = score.prey(falls() + timing.warns(i));
            int nearest = IntStream.range(0, count).filter(one -> goes[one] == ends).boxed().min(Comparator.comparingDouble(one -> posts.get(one).distanceToSqr(prey))).orElseThrow();
            // until they are found, all of them seem to stay
            if (score.isFound(i)) {
                goes[nearest] = falls() + timing.strikes(i);
            }
        }
        for (int i = 0; i < count; i++) {
            score.mark(i, Math.max(0, goes[i] - timing.warn()), goes[i], ends + STAYS, posts.get(i), score.heading(), lit, goes[i] < ends ? 1 : 0);
        }
        int group = score.newGroup();
        for (int tick = falls(); tick < ends; tick++) {
            List<Zone> shelters = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                if (tick < goes[i]) {
                    shelters.add(new Zone.Disc(posts.get(i), lit, high));
                }
            }
            score.beat(tick, new Zone.Sheltered(new Zone.Disc(middle, field, high), shelters), 1, group, again, null, false, 0);
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "count", count), Fact.of("qi_art", "lasts", (float) (falls() + timing.strikes(out - 1) + lasts) / TICKS));
    }
}
