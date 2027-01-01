package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Track;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

/**
 * A beast with eight legs comes down over the place, as big as a house, its mistress on its back. It walks on whom it is for: at each step four
 * of its legs crush the ground, one of them right on its prey. In the end all of it falls.
 *
 * @param steps  how many, {@code reach} how far from its middle its legs stand, {@code walks} how far it goes in a step, in blocks
 * @param radius of what a leg crushes, {@code falls} of what its body does, {@code last} ticks from the last step to that
 */
public record SpiderShape(float range, int steps, float reach, float walks, float radius, float falls, int last, float high, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "spider";
    public static final int LEGS = 8;
    /** The index of the mark of its body. Those before are its legs, once for each time they strike. */
    public static final int BODY = LEGS;
    /** Its belly over the ground, in blocks, and where one sits on it. */
    public static final double BELLY = 4.6;
    public static final double BACK = 2.1;
    /** From how high it comes down, until the first step is told. */
    public static final double SKY = 34;
    /** Ticks the fall takes, for those who draw it as well, and how far it goes down. */
    public static final int DROPS = 5;
    public static final double SINKS = 2.9;
    private static final int STAYS = 14;
    private static final int LEAVES = 26;

    public static final MapCodec<SpiderShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(SpiderShape::range),
            ExtraCodecs.intRange(1, 12).fieldOf("steps").forGetter(SpiderShape::steps),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(SpiderShape::reach),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("walks").forGetter(SpiderShape::walks),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(SpiderShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("falls").forGetter(SpiderShape::falls),
            ExtraCodecs.POSITIVE_INT.fieldOf("last").forGetter(SpiderShape::last),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("high").forGetter(SpiderShape::high),
            Timing.CODEC.forGetter(SpiderShape::timing),
            Blow.CODEC.forGetter(SpiderShape::blow)).apply(in, SpiderShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    /** The way of a leg from the middle, when it stands. @param facing where the beast looks */
    public static Vec3 way(Vec3 facing, int leg) {
        return Score.turned(facing, 360 * (leg + 0.5) / LEGS);
    }

    /** Its only track is the ground under its middle, at each tick. */
    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.origin());
        List<Vec3> under = new ArrayList<>();
        for (int step = 0; step < steps; step++) {
            int warns = timing.warns(step);
            int strikes = timing.strikes(step);
            Vec3 prey = score.prey(warns);
            stay(under, middle, warns);
            Vec3 off = prey.subtract(middle).multiply(1, 0, 1);
            Vec3 next = middle.add(off.length() > walks ? off.normalize().scale(walks) : off);
            for (int tick = under.size(); tick <= strikes; tick++) {
                under.add(middle.lerp(next, (double) (tick - warns) / (strikes - warns)));
            }
            middle = next;
            int nearest = nearest(middle, score.heading(), prey, step % 2);
            for (int leg = step % 2; leg < LEGS; leg += 2) {
                Vec3 way = way(score.heading(), leg);
                Vec3 place = leg == nearest ? prey : score.ground(middle.add(way.scale(reach)));
                score.mark(leg, warns, strikes, strikes + STAYS, place, way, radius, step);
                score.beat(strikes, new Zone.Disc(place, radius, high), 1, score.newGroup(), 0, blow.isFelt() ? Force.away(place, blow.push(), blow.lift()) : null, false, blow.scar());
            }
        }
        int falling = timing.strikes(steps - 1) + last;
        stay(under, middle, falling + LEAVES + STAYS);
        score.mark(BODY, falling - timing.warn(), falling, falling + LEAVES + STAYS, middle, score.heading(), falls, 0);
        score.beat(falling, new Zone.Disc(middle, falls, high), 1, score.newGroup(), 0, blow.isFelt() ? Force.away(middle, blow.push(), blow.lift()) : null, false, 2 * blow.scar());
        score.track(0, 0, under, score.heading(), reach);
    }

    private static void stay(List<Vec3> under, Vec3 at, int until) {
        while (under.size() < until) {
            under.add(at);
        }
    }

    private static int nearest(Vec3 middle, Vec3 facing, Vec3 prey, int first) {
        int best = first;
        for (int leg = first; leg < LEGS; leg += 2) {
            Vec3 off = prey.subtract(middle);
            best = way(facing, leg).dot(off) > way(facing, best).dot(off) ? leg : best;
        }
        return best;
    }

    /** Where its body is over the ground. @param time ticks since the art left, {@code comes} those it takes to come down, {@code fallen} when it falls */
    public static double height(float time, float comes, float fallen) {
        double down = Math.min(1, time / comes);
        double drop = Math.max(0, 1 - Math.abs(time - fallen) / (time < fallen ? DROPS : LEAVES / 2.0));
        double gone = Math.max(0, (time - fallen - STAYS) / LEAVES);
        return BELLY + (SKY - BELLY) * (1 - down) * (1 - down) * (1 - down) - SINKS * drop * drop + SKY * gone * gone;
    }

    private int comes() {
        return timing.warns(0);
    }

    /** She sits on its back until it has fallen. */
    @Override
    public void carry(ArtCast cast, Score score, int age) {
        Track under = score.tracks().getFirst();
        int falling = timing.strikes(steps - 1) + last;
        if (age > 0 && age <= falling + STAYS) {
            Vec3 at = under.at(age).add(0, height(age, comes(), falling) + BACK, 0);
            cast.author().setPos(at.x, at.y, at.z);
            cast.author().resetFallDistance();
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", radius), Fact.of("qi_art", "count", steps));
    }
}
