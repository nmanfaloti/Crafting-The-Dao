package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Reappear;
import net.ctd.ctdmod.combat.boon.Vanished;
import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Track;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Its author goes through whom they aim at, and is there again behind them. The cut opens all along the way an instant after.
 *
 * @param beyond how far behind them they stop, in blocks
 * @param leaves ticks before they go: the way is seen from the start, and does not change
 * @param takes  ticks they are nowhere
 * @param opens  ticks from there to the cut
 */
public record CrossingShape(float range, float beyond, float width, float high, int leaves, int takes, int opens, Blow blow) implements ScoreShape {
    public static final String KIND = "crossing";
    private static final int STAYS = 14;
    /** A body goes through at this height, in blocks. */
    private static final double HEART = 1;

    public static final MapCodec<CrossingShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(CrossingShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("beyond").forGetter(CrossingShape::beyond),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("width").forGetter(CrossingShape::width),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 3f).forGetter(CrossingShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("leaves").forGetter(CrossingShape::leaves),
            ExtraCodecs.POSITIVE_INT.fieldOf("takes").forGetter(CrossingShape::takes),
            ExtraCodecs.POSITIVE_INT.fieldOf("opens").forGetter(CrossingShape::opens),
            Blow.CODEC.forGetter(CrossingShape::blow)).apply(in, CrossingShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        Vec3 prey = score.prey(0);
        Vec3 way = score.toward(prey);
        Vec3 from = score.origin();
        double far = Math.min(range, prey.subtract(from).horizontalDistance()) + beyond;
        Vec3 heart = from.add(0, HEART, 0);
        far = Math.max(1, score.level().clip(new ClipContext(heart, heart.add(way.scale(far)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())).getLocation().distanceTo(heart));
        int cut = leaves + takes + opens;
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i <= takes; i++) {
            points.add(score.ground(from.add(way.scale(far * i / takes))));
        }
        score.track(0, leaves, points, way, width / 2);
        score.mark(0, 0, cut, cut + STAYS, from, way, width / 2, (float) far);
        score.beat(cut, new Zone.Strip(from, way, (float) far, width / 2, high), 1, score.newGroup(), 0, blow.isFelt() ? Force.along(way, blow.push(), blow.lift()) : null, false, blow.scar());
    }

    @Override
    public void carry(ArtCast cast, Score score, int age) {
        Fighter fighter = Fighter.of(cast.author());
        Track gone = score.tracks().getFirst();
        if (age == leaves && fighter != null && fighter.boon() == null) {
            fighter.grant(new Vanished(takes));
        } else if (age == leaves + takes) {
            Reappear.near(cast.author(), gone.points().getLast(), gone.points().getFirst(), gone.way().reverse());
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "width", width));
    }
}
