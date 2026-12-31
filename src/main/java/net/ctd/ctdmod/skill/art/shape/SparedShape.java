package net.ctd.ctdmod.skill.art.shape;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Spared;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.ArrayList;
import java.util.List;

/**
 * All the ground is struck, over and over, but for a round of it that moves. It opens where whom it is for stands.
 *
 * @param radius of the whole, in blocks, and {@code hole} of the round
 * @param speed  of the round, in blocks per tick: less than someone runs
 * @param lasts  ticks
 * @param again  ticks from one touch to the next
 */
public record SparedShape(float radius, float hole, float speed, int lasts, int again, float high, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "spared";
    private static final int STAYS = 16;
    private static final int TICKS = 20;
    /** Degrees the round turns by in a tick, and when something is in its way. */
    private static final float BENDS = 3;
    private static final float TURNS = 14;
    /** Ticks before it bends the other way. */
    private static final int SWAYS = 34;
    /** Over the ground, where what is in its way is looked for, in blocks. */
    private static final double KNEE = 1.2;

    public static final MapCodec<SparedShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(SparedShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("hole").forGetter(SparedShape::hole),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(SparedShape::speed),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(SparedShape::lasts),
            ExtraCodecs.POSITIVE_INT.fieldOf("again").forGetter(SparedShape::again),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 6f).forGetter(SparedShape::high),
            Timing.CODEC.forGetter(SparedShape::timing),
            Blow.CODEC.forGetter(SparedShape::blow)).apply(in, SparedShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public float range() {
        return radius;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.origin());
        int starts = timing.strikes(0);
        Vec3 at = score.ground(score.prey(timing.warns(0)));
        Vec3 way = score.toward(at).reverse();
        int group = score.newGroup();
        List<Vec3> path = new ArrayList<>();
        for (int tick = 0; tick <= lasts; tick++) {
            path.add(at);
            score.beat(starts + tick, new Spared(middle, radius, at, hole, high), 1, group, again, null, false, 0);
            way = Score.turned(way, (tick / SWAYS) % 2 == 0 ? BENDS : -BENDS);
            for (int tries = 0; tries < 360 / TURNS && isBarred(score, middle, at, way); tries++) {
                way = Score.turned(way, TURNS);
            }
            at = at.add(way.scale(speed));
        }
        score.mark(0, timing.warns(0), starts, starts + lasts + STAYS, middle, score.heading(), radius, hole);
        score.track(0, starts, path, way, hole);
    }

    /** The whole round has to be somewhere one can stand. */
    private boolean isBarred(Score score, Vec3 middle, Vec3 at, Vec3 way) {
        Vec3 next = at.add(way.scale(hole + speed));
        Vec3 up = new Vec3(0, KNEE, 0);
        return next.subtract(middle).horizontalDistance() > radius
                || score.level().clip(new ClipContext(at.add(up), next.add(up), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())).getType() != HitResult.Type.MISS;
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", radius), Fact.of("qi_art", "lasts", (float) lasts / TICKS));
    }
}
