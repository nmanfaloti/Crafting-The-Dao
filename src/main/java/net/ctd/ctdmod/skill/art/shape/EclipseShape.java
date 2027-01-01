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
 * The light goes out. Pillars stand around, and crumble one after the other; then all burns at once, but for the shadow of the last one.
 *
 * @param pillars  how many, {@code apart} blocks from the middle
 * @param wide     half of the width of the shadow, and {@code lee} how long it is, in blocks
 * @param crumbles ticks from one that falls to the next
 */
public record EclipseShape(float field, int pillars, float apart, float wide, float lee, float high, int crumbles, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "eclipse";
    /** From this index on, a mark is a pillar. Mark 0 is the blaze. */
    public static final int PILLARS = 100;
    private static final int RISES = 12;
    private static final int STAYS = 26;
    public static final MapCodec<EclipseShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("field").forGetter(EclipseShape::field),
            ExtraCodecs.POSITIVE_INT.fieldOf("pillars").forGetter(EclipseShape::pillars),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("apart").forGetter(EclipseShape::apart),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("wide").forGetter(EclipseShape::wide),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("lee").forGetter(EclipseShape::lee),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 10f).forGetter(EclipseShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("crumbles").forGetter(EclipseShape::crumbles),
            Timing.CODEC.forGetter(EclipseShape::timing),
            Blow.CODEC.forGetter(EclipseShape::blow)).apply(in, EclipseShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public float range() {
        return field;
    }

    /** When the last one but one is gone: from then on nobody can be mistaken. */
    public int told() {
        return RISES + crumbles * (pillars - 1);
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.origin());
        double turn = score.random().nextDouble() * 360;
        int blazes = timing.strikes(0);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < pillars; i++) {
            order.add(score.random().nextInt(order.size() + 1), i);
        }
        score.mark(0, timing.warns(0), blazes, blazes + STAYS, middle, score.heading(), field, 0);
        List<Zone> shadow = new ArrayList<>();
        for (int i = 0; i < pillars; i++) {
            Vec3 out = score.heading(turn + 360.0 * i / pillars);
            Vec3 place = score.ground(middle.add(out.scale(apart)));
            int rank = order.indexOf(i);
            boolean last = rank == pillars - 1;
            score.mark(PILLARS + i, 0, RISES, last ? blazes + STAYS : RISES + crumbles * (rank + 1), place, out, wide, lee);
            if (last) {
                shadow.add(new Zone.Strip(place, out, lee, wide, high));
            }
        }
        score.beat(blazes, new Zone.Sheltered(new Zone.Disc(middle, field, high), shadow), 1, score.newGroup(), 0, blow.isFelt() ? Force.away(middle, blow.push(), blow.lift()) : null, false, blow.scar());
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", field));
    }
}
