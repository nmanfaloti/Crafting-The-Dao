package net.ctd.ctdmod.skill.art.shape;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * All around its author but right against them, then straight ahead and very far. They stay where they are until it is over.
 *
 * @param inner  how near to them nothing happens, in blocks, and {@code radius} how far the first blow goes
 * @param coils  ticks before that one
 * @param length of the second one, {@code width} its width
 * @param after  ticks between the two, {@code warn} how long the second one is told, {@code runs} how long it takes to its end
 */
public record CoilShape(float range, float inner, float radius, float high, int coils, float length, float width, int after, int warn, int runs, Blow blow) implements ScoreShape {
    public static final String KIND = "coil";
    /** Its marks. */
    public static final int AROUND = 0;
    public static final int AHEAD = 1;
    private static final int STAYS = 16;

    public static final MapCodec<CoilShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(CoilShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("inner").forGetter(CoilShape::inner),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(CoilShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 4f).forGetter(CoilShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("coils").forGetter(CoilShape::coils),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("length").forGetter(CoilShape::length),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("width").forGetter(CoilShape::width),
            ExtraCodecs.POSITIVE_INT.fieldOf("after").forGetter(CoilShape::after),
            ExtraCodecs.POSITIVE_INT.fieldOf("warn").forGetter(CoilShape::warn),
            ExtraCodecs.POSITIVE_INT.fieldOf("runs").forGetter(CoilShape::runs),
            Blow.CODEC.forGetter(CoilShape::blow)).apply(in, CoilShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.origin();
        int leaves = coils + after;
        score.mark(AROUND, 0, coils, coils + STAYS, middle, score.heading(), radius, inner);
        Vec3 way = score.toward(score.prey(leaves - warn));
        score.mark(AHEAD, leaves - warn, leaves, leaves + runs + STAYS, middle, way, width / 2, length);
        int ahead = score.newGroup();
        for (int i = 0; i < runs; i++) {
            score.beat(leaves + i, new Zone.Strip(middle.add(way.scale(length * i / runs)), way, length / runs, width / 2, high), 1, ahead, 0,
                    blow.isFelt() ? Force.along(way, blow.push(), blow.lift()) : null, false, blow.scar());
        }
        score.beat(coils, new Zone.Rim(middle, inner, radius, high), 1, score.newGroup(), 0, blow.isFelt() ? Force.away(middle, blow.push(), blow.lift()) : null, false, 0);
    }

    @Override
    public void carry(ArtCast cast, Score score, int age) {
        cast.author().setDeltaMovement(cast.author().getDeltaMovement().multiply(0, 1, 0));
        if (cast.author() instanceof Mob mob) {
            mob.getNavigation().stop();
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "width", 2 * radius));
    }
}
