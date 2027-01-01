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
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A beast leaves its author, circles over the whole place and dives several times on whom they are after. Where it went right over the
 * ground, the ground burns.
 *
 * @param circle how wide it circles, in blocks, and {@code height} how high
 * @param width  of what a dive strikes, {@code high} its height
 * @param speed  of a dive, in blocks per tick
 * @param trail  width of what burns, {@code burns} for how many ticks, {@code again} from one touch to the next, {@code share} of its strength
 */
public record SwoopShape(float range, float circle, float height, int count, float width, float high, float speed, float trail, int burns, int again, float share, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "swoop";
    /** Where it leaves its author from, over the ground, and how long it takes to be on its circle. */
    private static final double POINT = 4.5;
    private static final int LEAVES = 24;
    /** In blocks per tick, on its circle. */
    private static final double GLIDES = 1.15;
    /** Its heart over the ground, right over it; the share of the way to its prey that it falls for; how far past them it goes, in blocks. */
    private static final double SKIMS = 1.3;
    private static final double FALLS = 0.6;
    private static final double BEYOND = 7;
    /** Ticks to be back on its circle, and to leave for good at the end. */
    private static final int CLIMBS = 11;
    private static final int GOES = 26;
    private static final double SKY = 26;
    /** What burns is low. */
    private static final double FLAMES = 1.2;
    private static final int BURNS_EACH = 2;

    public static final MapCodec<SwoopShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(SwoopShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("circle").forGetter(SwoopShape::circle),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("height").forGetter(SwoopShape::height),
            ExtraCodecs.intRange(1, 12).fieldOf("count").forGetter(SwoopShape::count),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("width").forGetter(SwoopShape::width),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("high").forGetter(SwoopShape::high),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(SwoopShape::speed),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("trail").forGetter(SwoopShape::trail),
            ExtraCodecs.POSITIVE_INT.fieldOf("burns").forGetter(SwoopShape::burns),
            ExtraCodecs.POSITIVE_INT.fieldOf("again").forGetter(SwoopShape::again),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("share").forGetter(SwoopShape::share),
            Timing.CODEC.forGetter(SwoopShape::timing),
            Blow.CODEC.forGetter(SwoopShape::blow)).apply(in, SwoopShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    /** Its only track is where its head is at each tick, in the air. Its marks are what each dive strikes, that burns until they are over. */
    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.origin());
        List<Vec3> flight = new ArrayList<>();
        double turn = GLIDES / circle;
        double angle = Math.atan2(score.heading().z, score.heading().x);
        for (int tick = 0; tick < LEAVES; tick++, angle += turn) {
            double out = (double) tick / LEAVES;
            flight.add(on(middle, angle, circle * out * (2 - out), Mth.lerp(out, POINT, height)));
        }
        for (int i = 0; i < count; i++) {
            for (; flight.size() <= timing.strikes(i); angle += turn) {
                flight.add(on(middle, angle, circle, height));
            }
            Vec3 end = dive(score, i, flight, score.prey(timing.warns(i)));
            Vec3 out = end.subtract(middle);
            angle = Math.atan2(out.z, out.x) + turn * CLIMBS;
            Vec3 to = i < count - 1 ? on(middle, angle, circle, height) : end.add(0, SKY, 0).add(out.multiply(1, 0, 1).normalize().scale(circle));
            climb(flight, end.add(0, SKIMS, 0), to, i < count - 1 ? CLIMBS : GOES);
            angle += turn;
        }
        score.track(0, 0, flight, score.heading(), width / 2);
    }

    private static Vec3 on(Vec3 middle, double angle, double far, double up) {
        return middle.add(far * Math.cos(angle), up, far * Math.sin(angle));
    }

    /** From the last place of its flight. @return where it ends, on the ground */
    private Vec3 dive(Score score, int which, List<Vec3> flight, Vec3 prey) {
        Vec3 from = flight.getLast();
        Vec3 off = prey.subtract(from).multiply(1, 0, 1);
        Vec3 way = off.lengthSqr() < 1 ? score.heading() : off.normalize();
        double falls = off.length() * FALLS;
        double whole = off.length() + BEYOND;
        int strikes = timing.strikes(which);
        int group = score.newGroup();
        double low = -1;
        int ticks = (int) Math.ceil(whole / speed);
        for (int tick = 1; tick <= ticks; tick++) {
            double gone = whole * tick / ticks;
            double left = 1 - Math.min(1, gone / Math.max(1e-3, falls));
            double up = SKIMS + (from.y - prey.y - SKIMS) * left * left * (3 - 2 * left);
            Vec3 under = new Vec3(from.x, prey.y, from.z).add(way.scale(gone));
            flight.add(under.add(0, up, 0));
            if (up < high) {
                double before = whole * (tick - 1) / ticks;
                low = low < 0 ? before : low;
                score.beat(strikes + tick, new Zone.Strip(under.subtract(way.scale(gone - before)), way, gone - before, width / 2, high), 1, group, 0,
                        blow.isFelt() ? Force.along(way, blow.push(), blow.lift()) : null, false, blow.scar());
            }
        }
        Vec3 lit = new Vec3(from.x, prey.y, from.z).add(way.scale(low));
        score.mark(which, timing.warns(which), strikes, strikes + ticks + burns, lit, way, width / 2, (float) (whole - low));
        int fire = score.newGroup();
        for (int tick = ticks + 1; tick < ticks + burns; tick += BURNS_EACH) {
            score.beat(strikes + tick, new Zone.Strip(lit, way, whole - low, trail / 2, FLAMES), share, fire, again, null, false, 0);
        }
        return lit.add(way.scale(whole - low));
    }

    /** It goes on the way it was going, and leaves the ground more and more. */
    private static void climb(List<Vec3> flight, Vec3 from, Vec3 to, int ticks) {
        Vec3 before = flight.get(flight.size() - 2);
        Vec3 on = from.add(from.subtract(before).multiply(1, 0, 1).scale(ticks / 4.0));
        for (int tick = 1; tick <= ticks; tick++) {
            double k = (double) tick / ticks;
            flight.add(from.lerp(on, k).lerp(on.lerp(to, k), k));
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "width", width), Fact.of("qi_art", "count", count));
    }
}
