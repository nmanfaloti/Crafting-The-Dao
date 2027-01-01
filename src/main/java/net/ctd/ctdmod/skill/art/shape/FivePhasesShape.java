package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
import java.util.Collections;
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
 * Wood, fire, earth, metal, water: each strikes its own way, and the order is never the same. Wood goes straight through them both ways, and one
 * steps between; fire burns right there, and one leaves; earth rises all around, and one does not move; metal shaves the ground, and one jumps;
 * water draws to its author, and one runs.
 *
 * @param half   of the width of the lines of wood, {@code length} of the whole of each
 * @param fire   how far it goes, {@code calm} the round that earth spares, and {@code earth} where that ends
 * @param metal  how far it goes, and {@code low} its height
 * @param water  what it strikes around its author, and {@code draw} how fast it takes them there, in blocks per tick
 */
public record FivePhasesShape(float range, float half, float length, float fire, float calm, float earth, float metal, float low, float water, float draw, float high, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "five_phases";
    /** The marks of each are numbered from ten times its order, its kind among {@link Phase} on top of it. */
    public static final int EACH = 10;
    private static final int CROSSED = 5;
    private static final int STAYS = 12;

    /** In the order each feeds the next. */
    public enum Phase { WOOD, FIRE, EARTH, METAL, WATER }

    public static Phase phase(int index) {
        return Phase.values()[index % EACH % CROSSED];
    }

    public static final MapCodec<FivePhasesShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(FivePhasesShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("half").forGetter(FivePhasesShape::half),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("length").forGetter(FivePhasesShape::length),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("fire").forGetter(FivePhasesShape::fire),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("calm").forGetter(FivePhasesShape::calm),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("earth").forGetter(FivePhasesShape::earth),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("metal").forGetter(FivePhasesShape::metal),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("low").forGetter(FivePhasesShape::low),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("water").forGetter(FivePhasesShape::water),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("draw").forGetter(FivePhasesShape::draw),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("high").forGetter(FivePhasesShape::high),
            Timing.CODEC.forGetter(FivePhasesShape::timing),
            Blow.CODEC.forGetter(FivePhasesShape::blow)).apply(in, FivePhasesShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    /** All five of them, in an order of its own each time. */
    public static List<Phase> order(Score score) {
        List<Phase> order = new ArrayList<>(List.of(Phase.values()));
        for (int i = order.size() - 1; i > 0; i--) {
            Collections.swap(order, i, score.random().nextInt(i + 1));
        }
        return order;
    }

    @Override
    public void write(Score score) {
        List<Phase> order = order(score);
        for (int i = 0; i < order.size(); i++) {
            strike(score, i, order.get(i), score.prey(timing.warns(i)));
        }
    }

    private void strike(Score score, int which, Phase phase, Vec3 prey) {
        int index = EACH * which + phase.ordinal();
        int warns = timing.warns(which);
        int strikes = timing.strikes(which);
        int group = score.newGroup();
        Vec3 master = score.ground(score.origin());
        Force thrown = blow.isFelt() ? Force.away(phase == Phase.FIRE || phase == Phase.EARTH ? prey : master, blow.push(), blow.lift()) : null;
        switch (phase) {
            case WOOD -> {
                Vec3 way = score.toward(prey);
                for (int side = 0; side < 2; side++) {
                    Vec3 along = Score.turned(way, 45 + 90 * side);
                    Vec3 from = prey.subtract(along.scale(length / 2));
                    score.mark(index + CROSSED * side, warns, strikes, strikes + STAYS, from, along, half, length);
                    score.beat(strikes, new Zone.Strip(from, along, length, half, high), 1, group, 0, thrown, false, 0);
                }
            }
            case FIRE -> {
                score.mark(index, warns, strikes, strikes + STAYS, prey, score.heading(), fire, 0);
                score.beat(strikes, new Zone.Disc(prey, fire, high), 1, group, 0, thrown, false, blow.scar());
            }
            case EARTH -> {
                score.mark(index, warns, strikes, strikes + STAYS, prey, score.heading(), earth, calm);
                score.beat(strikes, new Zone.Rim(prey, calm, earth, high), 1, group, 0, null, false, 0);
            }
            case METAL -> {
                score.mark(index, warns, strikes, strikes + STAYS, master, score.heading(), metal, 0);
                score.beat(strikes, new Zone.Disc(master, metal, low), 1, group, 0, null, false, 0);
            }
            case WATER -> {
                score.mark(index, warns, strikes, strikes + STAYS, master, score.heading(), water, 0);
                for (int tick = warns; tick < strikes; tick++) {
                    score.beat(tick, new Zone.Disc(master, range, high), 0, group, 0, Force.draw(master, draw), false, 0);
                }
                score.beat(strikes, new Zone.Disc(master, water, high), 1, group, 0, thrown, false, 0);
            }
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "count", Phase.values().length));
    }
}
