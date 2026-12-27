package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.phys.Vec3;

/**
 * Pillars of Qi that burst from the ground or fall from the sky, one after the other, each announced where it strikes,
 * which is where whom it is for was when it was announced.
 *
 * @param range  how far from its author it can be laid
 * @param radius of each, in blocks
 * @param spread how far they are from the middle
 * @param finale how much larger and stronger the last one is
 * @param once   whether someone can only be touched by one of them
 */
public record BlastShape(Pattern pattern, Aim aim, float range, int count, float radius, float high, float spread, Timing timing, float finale, boolean once, Blow blow) implements ScoreShape {
    public static final String KIND = "blasts";
    /** Ticks its light stays once it has struck. */
    private static final int STAYS = 20;
    /** Turn from one to the next that never lines them up, in radians. */
    private static final double GOLDEN = 2.39996;
    /** Of those that fall anyhow, one in this many is right on whom it is for; the others close their ways out. */
    private static final int TRUE_ONE = 2;
    /** The seven stars of the Dipper, as shares of the spread: aside and ahead. */
    private static final double[][] DIPPER = {{0.95, 1.0}, {0.90, 0.40}, {0.25, 0.30}, {0.20, 0.85}, {-0.30, 0.35}, {-0.65, -0.10}, {-1.0, -0.65}};

    public enum Pattern implements StringRepresentable {
        ONE("one"), SPIRAL("spiral"), CROSS("cross"), RING("ring"), PATH("path"), DIPPER("dipper"), RAIN("rain");

        static final EnumCodec<Pattern> CODEC = StringRepresentable.fromEnum(Pattern::values);
        private final String name;

        Pattern(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final MapCodec<BlastShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Pattern.CODEC.fieldOf("pattern").forGetter(BlastShape::pattern),
            Aim.CODEC.optionalFieldOf("aim", Aim.TARGET).forGetter(BlastShape::aim),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(BlastShape::range),
            ExtraCodecs.intRange(1, 64).optionalFieldOf("count", 1).forGetter(BlastShape::count),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(BlastShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 6f).forGetter(BlastShape::high),
            Codec.FLOAT.optionalFieldOf("spread", 0f).forGetter(BlastShape::spread),
            Timing.CODEC.forGetter(BlastShape::timing),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("finale", 1f).forGetter(BlastShape::finale),
            Codec.BOOL.optionalFieldOf("once", false).forGetter(BlastShape::once),
            Blow.CODEC.forGetter(BlastShape::blow)).apply(in, BlastShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        int all = score.newGroup();
        for (int i = 0; i < count; i++) {
            float grown = i == count - 1 ? finale : 1;
            Vec3 at = score.ground(place(score, i));
            int strikes = timing.strikes(i);
            score.mark(i, warns(i), strikes, strikes + STAYS, at, score.heading(), radius * grown, high);
            score.beat(strikes, new Zone.Disc(at, radius * grown, high), grown, once ? all : score.newGroup(), 0, blow.isFelt() ? Force.away(at, blow.push(), blow.lift()) : null, false, blow.scar() * grown);
        }
    }

    /** The larger one, at the end, is told sooner: there is farther to run. */
    private int warns(int which) {
        return which == count - 1 ? Math.max(0, timing.strikes(which) - Math.round(timing.warn() * Math.max(1, finale))) : timing.warns(which);
    }

    private Vec3 place(Score score, int which) {
        Vec3 middle = aim.at(score, warns(which));
        double angle;
        switch (pattern) {
            case SPIRAL -> {
                angle = which * GOLDEN;
                return which % TRUE_ONE == 0 ? middle : on(middle, angle, spread * Math.sqrt((which + 0.5) / count));
            }
            case CROSS, RING -> {
                // the last one is in the middle
                angle = Mth.TWO_PI * which / Math.max(1, count - 1) + Math.atan2(score.heading().z, score.heading().x) + (pattern == Pattern.CROSS ? Mth.HALF_PI / 2 : 0);
                return which == count - 1 ? middle : on(middle, angle, spread);
            }
            case PATH -> {
                return score.origin().add(score.toward(score.prey(timing.warns(which))).scale(spread * (which + 1)));
            }
            case DIPPER -> {
                double[] star = DIPPER[which % DIPPER.length];
                return middle.add(score.heading().scale(star[1] * spread)).add(score.heading(90).scale(star[0] * spread));
            }
            case RAIN -> {
                angle = score.random().nextDouble() * Mth.TWO_PI;
                double far = spread * Math.sqrt(score.random().nextDouble());
                return which % TRUE_ONE == 0 ? middle : on(middle, angle, far);
            }
            default -> {
                return middle;
            }
        }
    }

    private static Vec3 on(Vec3 middle, double angle, double far) {
        return middle.add(Math.cos(angle) * far, 0, Math.sin(angle) * far);
    }

    @Override
    public List<Fact> facts() {
        List<Fact> facts = new ArrayList<>(List.of(Fact.of("qi_art", "radius", radius + (pattern == Pattern.PATH ? 0 : spread))));
        if (count > 1) {
            facts.add(Fact.of("qi_art", "count", count));
        }
        return facts;
    }
}
