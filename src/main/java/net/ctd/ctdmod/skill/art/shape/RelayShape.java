package net.ctd.ctdmod.skill.art.shape;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

/**
 * Talismans hang in a circle around whom it is for, and lightning goes from one to another, one way after the other; then all of them strike
 * the middle at once. One that is torn gives and receives nothing any more, and with too few left the middle is spared.
 *
 * @param radius of the circle, in blocks
 * @param half   of the width of a way
 * @param finale radius of the last blow, in blocks, and {@code last} the ticks from the last way to it
 */
public record RelayShape(float range, int count, float radius, float half, float high, float finale, int last, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "relay";
    /** The index of the mark of the middle. Those before are the ways: from their place, along their way. */
    public static final int MIDDLE = 50;
    private static final int STAYS = 10;
    /** With so many, lightning goes to the next but one: it draws a star. */
    private static final int STAR = 5;
    public static final MapCodec<RelayShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(RelayShape::range),
            ExtraCodecs.intRange(3, 9).fieldOf("count").forGetter(RelayShape::count),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(RelayShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("half").forGetter(RelayShape::half),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 4f).forGetter(RelayShape::high),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("finale").forGetter(RelayShape::finale),
            ExtraCodecs.POSITIVE_INT.fieldOf("last").forGetter(RelayShape::last),
            Timing.CODEC.forGetter(RelayShape::timing),
            Blow.CODEC.forGetter(RelayShape::blow)).apply(in, RelayShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    private int ends() {
        return timing.strikes(count - 1) + last;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.prey(0);
        double turn = score.random().nextDouble() * 360;
        Vec3[] places = new Vec3[count];
        int whole = 0;
        for (int i = 0; i < count; i++) {
            places[i] = score.ground(middle.add(Score.turned(score.heading(), turn + 360.0 * i / count).scale(radius)));
            Talismans.hang(score, i, 0, ends(), places[i]);
            whole += Talismans.hangs(score, i, ends()) ? 1 : 0;
        }
        int skips = count >= STAR ? 2 : 1;
        for (int i = 0; i < count; i++) {
            int from = i * skips % count;
            int to = (i + 1) * skips % count;
            int strikes = timing.strikes(i);
            if (Talismans.hangs(score, from, strikes) && Talismans.hangs(score, to, strikes)) {
                Vec3 line = places[to].subtract(places[from]).multiply(1, 0, 1);
                Vec3 way = line.normalize();
                score.mark(i, timing.warns(i), strikes, strikes + STAYS, places[from], way, half, (float) line.length());
                score.beat(strikes, new Zone.Strip(places[from], way, line.length(), half, high), 1, score.newGroup(), 0, null, false, 0);
            }
        }
        if (2 * whole > count) {
            score.mark(MIDDLE, Math.max(0, ends() - timing.warn()), ends(), ends() + 2 * STAYS, middle, score.heading(), finale, high);
            score.beat(ends(), new Zone.Disc(middle, finale, high), 1, score.newGroup(), 0, blow.isFelt() ? Force.away(middle, blow.push(), blow.lift()) : null, false, blow.scar());
        }
    }

    @Override
    public List<Integer> broken(ArtCast cast, Score score, int age) {
        return Talismans.torn(cast, score, age);
    }

    @Override
    public List<SkillEffect.Fact> facts() {
        return List.of(SkillEffect.Fact.of("qi_art", "radius", radius), SkillEffect.Fact.of("qi_art", "count", count));
    }
}
