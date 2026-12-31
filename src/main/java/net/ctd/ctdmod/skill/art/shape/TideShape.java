package net.ctd.ctdmod.skill.art.shape;

import java.util.List;
import java.util.stream.IntStream;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.feat.Loose;
import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

/**
 * Tides cross the whole place from one side to the other, too thick to be jumped over. Perches come out of the ground before each, one place in
 * two of a ring, then the others for the next: whoever stands on top of one is spared.
 *
 * @param field   half of the way of a tide, and half of its width, in blocks
 * @param tides   how many, each {@code turn} degrees from the one before
 * @param thick   of a tide, {@code high} its height, {@code speed} in blocks per tick
 * @param perches of both kinds together, on a ring as wide as {@code radius}; they are told as long before a tide leaves as it warns
 */
public record TideShape(float field, int tides, float turn, float thick, float high, float speed, int perches, float radius, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "tide";
    /** From this index on, the marks are the perches. Those before are the tides. */
    public static final int PERCHES = 16;
    private static final int KINDS = 2;
    /** The first tick at which anything is carried. */
    private static final int FIRST = 1;
    /** Ticks a perch stays once the tide is over. */
    private static final int STAYS = 4;

    public static final MapCodec<TideShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("field").forGetter(TideShape::field),
            ExtraCodecs.intRange(1, 6).fieldOf("tides").forGetter(TideShape::tides),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("turn").forGetter(TideShape::turn),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("thick").forGetter(TideShape::thick),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("high").forGetter(TideShape::high),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(TideShape::speed),
            ExtraCodecs.intRange(4, 16).fieldOf("perches").forGetter(TideShape::perches),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(TideShape::radius),
            Timing.CODEC.forGetter(TideShape::timing),
            Blow.CODEC.forGetter(TideShape::blow)).apply(in, TideShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public float range() {
        return field;
    }

    private int crosses() {
        return (int) Math.ceil(2 * field / speed);
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.origin());
        List<Vec3> ring = IntStream.range(0, perches).mapToObj(i -> Perch.middle(middle.add(score.heading(360.0 * i / perches).scale(radius)))).map(score::ground).toList();
        for (int tide = 0; tide < tides; tide++) {
            Vec3 way = score.heading(turn * tide);
            Vec3 from = middle.subtract(way.scale(field));
            int leaves = timing.strikes(tide);
            int over = leaves + crosses();
            score.mark(tide, timing.warns(tide), leaves, over, from, way, field, 2 * field);
            int group = score.newGroup();
            for (int tick = 0; tick <= crosses(); tick++) {
                score.beat(leaves + tick, new Zone.Strip(from.add(way.scale(speed * tick - thick)), way, thick, field, high), 1, group, 0,
                        blow.isFelt() ? Force.along(way, blow.push(), blow.lift()) : null, false, 0);
            }
            for (int i = tide % KINDS; i < perches; i += KINDS) {
                score.mark(PERCHES + i, timing.warns(tide), leaves, over + STAYS, ring.get(i), way, (float) Perch.half(0), Perch.HIGH);
            }
        }
    }

    @Override
    public void carry(ArtCast cast, Score score, int age) {
        for (Mark mark : score.marks()) {
            if (mark.index() >= PERCHES && Math.max(FIRST, mark.from()) == age) {
                Loose.add(new Perch(cast.level(), mark.place(), mark.until() - mark.from()));
            }
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "count", tides));
    }
}
