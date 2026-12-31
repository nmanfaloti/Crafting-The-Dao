package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Stakes come out in a ring around someone, and threads are pulled from one to the other, one after the other, the first through them. A
 * thread hurts and holds whoever touches it, until a blow cuts it.
 *
 * @param radius of the ring, in blocks
 * @param half   how far aside of a thread one is touched, in blocks
 * @param high   how high the threads are tied, in blocks
 * @param lasts  ticks the last thread stays
 * @param again  ticks from one touch to the next
 * @param holds  ticks someone is slowed
 */
public record NestShape(float range, float radius, float half, float high, int lasts, int again, int holds, Timing timing) implements ScoreShape {
    public static final String KIND = "nest";
    /** From this index on, a mark is a thread: it goes from its place along its way. */
    public static final int THREADS = 100;
    private static final int STAKES = 6;
    /** From which stake to which: across, then what closes the ways out on both sides. */
    private static final int[][] TIES = {{0, 3}, {0, 2}, {3, 5}, {2, 4}, {5, 1}, {1, 2}, {4, 5}};
    private static final int STAYS = 12;
    private static final int TICKS = 20;
    private static final int SLOWS = 2;
    /** How far out of the ring someone may stand and still cut a thread, in blocks. */
    private static final double ARM = 5;
    public static final MapCodec<NestShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(NestShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(NestShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("half").forGetter(NestShape::half),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("high").forGetter(NestShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(NestShape::lasts),
            ExtraCodecs.POSITIVE_INT.fieldOf("again").forGetter(NestShape::again),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("holds").forGetter(NestShape::holds),
            Timing.CODEC.forGetter(NestShape::timing)).apply(in, NestShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    private int ends() {
        return timing.strikes(TIES.length - 1) + lasts;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.prey(timing.warns(0)));
        double turn = score.random().nextDouble() * 360;
        Vec3[] stakes = new Vec3[STAKES];
        for (int i = 0; i < STAKES; i++) {
            Vec3 way = Score.turned(score.heading(), turn + 360.0 * i / STAKES);
            stakes[i] = score.ground(middle.add(way.scale(radius)));
            score.mark(i, timing.warns(0), timing.strikes(0), ends() + STAYS, stakes[i], way, half, high);
        }
        int group = score.newGroup();
        List<Zone.Thread> threads = new ArrayList<>();
        for (int i = 0; i < TIES.length; i++) {
            Zone.Thread thread = new Zone.Thread(stakes[TIES[i][0]], stakes[TIES[i][1]]);
            threads.add(thread);
            Vec3 line = thread.to().subtract(thread.from()).multiply(1, 0, 1);
            score.mark(THREADS + i, timing.warns(i), timing.strikes(i), Math.min(ends(), score.lostAt(i)), thread.from(), line.normalize(), half, (float) line.length());
        }
        for (int tick = timing.strikes(0); tick < ends(); tick++) {
            List<Zone.Thread> tense = new ArrayList<>();
            for (int i = 0; i < threads.size(); i++) {
                if (tick >= timing.strikes(i) && tick < score.lostAt(i)) {
                    tense.add(threads.get(i));
                }
            }
            if (!tense.isEmpty()) {
                score.beat(tick, new Zone.Threads(tense, middle.y, half, high), 1, group, again, null, false, 0);
            }
        }
    }

    @Override
    public List<Integer> broken(ArtCast cast, Score score, int age) {
        Map<Integer, Zone.Thread> tense = new TreeMap<>();
        for (Mark mark : score.marks()) {
            if (mark.index() >= THREADS && age >= mark.at() && age < mark.until()) {
                tense.put(mark.index() - THREADS, new Zone.Thread(mark.place(), mark.place().add(mark.way().scale(mark.length()))));
            }
        }
        return tense.isEmpty() ? List.of() : ThreadCuts.cut(cast, tense, AABB.ofSize(tense.values().iterator().next().from(), 4 * radius + ARM, ARM, 4 * radius + ARM));
    }

    @Override
    public void reached(ArtCast cast, LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, holds, SLOWS), cast.author());
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", radius), Fact.of("qi_art", "lasts", (float) Mth.ceil((float) ends() / TICKS)));
    }
}
