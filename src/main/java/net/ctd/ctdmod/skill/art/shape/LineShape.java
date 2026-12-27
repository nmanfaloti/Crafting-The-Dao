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
 * Straight strokes that cross the ground at once: thrusts, cuts, a giant sword that falls.
 *
 * @param range  how far from its author it can be laid, for those that are not ahead of them
 * @param width  of each, in blocks
 * @param spread degrees of the whole fan, or how far those of the others start from the middle, in blocks
 * @param once   whether someone can only be touched by one of them
 */
public record LineShape(Pattern pattern, float range, int count, float length, float width, float high, float spread, Timing timing, boolean once, Blow blow) implements ScoreShape {
    public static final String KIND = "lines";
    private static final int STAYS = 20;

    public enum Pattern implements StringRepresentable {
        /** One, or as many on each other. */
        AHEAD("ahead"),
        /** Side by side, from its author. */
        FAN("fan"),
        /** From a circle around the target, each through the middle. */
        STAR("star"),
        /** Anyhow across the place of the target. */
        CUTS("cuts"),
        /** One after the other from its author, from the left to the right of the fan: a ray that sweeps. */
        SWEEP("sweep");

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

    public static final MapCodec<LineShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Pattern.CODEC.fieldOf("pattern").forGetter(LineShape::pattern),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(LineShape::range),
            ExtraCodecs.intRange(1, 64).optionalFieldOf("count", 1).forGetter(LineShape::count),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("length").forGetter(LineShape::length),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("width").forGetter(LineShape::width),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 4f).forGetter(LineShape::high),
            Codec.FLOAT.optionalFieldOf("spread", 0f).forGetter(LineShape::spread),
            Timing.CODEC.forGetter(LineShape::timing),
            Codec.BOOL.optionalFieldOf("once", false).forGetter(LineShape::once),
            Blow.CODEC.forGetter(LineShape::blow)).apply(in, LineShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        int all = score.newGroup();
        for (int i = 0; i < count; i++) {
            Vec3 prey = score.prey(timing.warns(i));
            Vec3 way = way(score, i, prey);
            Vec3 from = from(score, way, prey);
            int strikes = timing.strikes(i);
            score.mark(i, timing.warns(i), strikes, strikes + STAYS, from, way, width / 2, length);
            score.beat(strikes, new Zone.Strip(from, way, length, width / 2, high), 1, once ? all : score.newGroup(), 0, blow.isFelt() ? Force.along(way, blow.push(), blow.lift()) : null, false, blow.scar());
        }
    }

    private Vec3 way(Score score, int which, Vec3 prey) {
        return switch (pattern) {
            case AHEAD -> score.toward(prey);
            case SWEEP -> score.heading(count == 1 ? 0 : spread * ((double) which / (count - 1) - 0.5));
            // from the middle out, one side after the other; if they do not leave together, every other one goes straight to them
            case FAN -> Score.turned(score.toward(prey), timing.gap() > 0 && which % 2 == 0 ? 0 : count == 1 ? 0 : (which % 2 == 0 ? -1 : 1) * ((which + 1) / 2) * spread / (count - 1));
            // the next one is never beside the last
            case STAR -> score.heading(360.0 * ((which * 3L) % count) / count);
            case CUTS -> score.heading(score.random().nextDouble() * 360);
        };
    }

    private Vec3 from(Score score, Vec3 way, Vec3 prey) {
        return switch (pattern) {
            case AHEAD, FAN, SWEEP -> score.origin();
            case STAR -> prey.subtract(way.scale(spread));
            case CUTS -> {
                double angle = score.random().nextDouble() * Mth.TWO_PI;
                double far = spread * Math.sqrt(score.random().nextDouble());
                yield prey.add(Math.cos(angle) * far, 0, Math.sin(angle) * far).subtract(way.scale(length / 2));
            }
        };
    }

    @Override
    public List<Fact> facts() {
        List<Fact> facts = new ArrayList<>(List.of(Fact.of("qi_art", "width", width)));
        if (count > 1) {
            facts.add(Fact.of("qi_art", "count", count));
        }
        return facts;
    }
}
