package net.ctd.ctdmod.skill.art.shape;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import com.mojang.serialization.Codec;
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
 * Something weighs on all the ground around: its author, or towers that fall on the edge of it. Swords are planted there first: one is spared
 * right behind one of them, seen from what comes. Each time, some of them break.
 *
 * @param field  of all of it, in blocks
 * @param swords how many, {@code apart} blocks from the middle, and {@code breaks} how many each wave breaks
 * @param lee    how long the shelter behind one is, and {@code wide} half of its width, in blocks
 * @param tower  how far from the middle the towers fall, 0 for it to come from its author, and {@code foot} what one crushes under it
 */
public record EdictShape(float field, int swords, float apart, int breaks, float lee, float wide, int waves, float tower, float foot, float high, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "edict";
    /** From this index on, a mark is a sword. The others are the waves, from where they come. */
    public static final int SWORDS = 100;
    /** Two waves come this far from each other, in degrees. */
    private static final double TURN = 140;
    private static final int STAYS = 22;
    /** Ticks after a wave until those it breaks are gone. */
    private static final int CRUMBLES = 3;
    private static final Codec<Float> SOME = Codec.floatRange(0, Float.MAX_VALUE);
    public static final MapCodec<EdictShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("field").forGetter(EdictShape::field),
            ExtraCodecs.intRange(1, 16).fieldOf("swords").forGetter(EdictShape::swords),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("apart").forGetter(EdictShape::apart),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("breaks", 0).forGetter(EdictShape::breaks),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("lee").forGetter(EdictShape::lee),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("wide").forGetter(EdictShape::wide),
            ExtraCodecs.intRange(1, 8).fieldOf("waves").forGetter(EdictShape::waves),
            SOME.optionalFieldOf("tower", 0f).forGetter(EdictShape::tower),
            SOME.optionalFieldOf("foot", 0f).forGetter(EdictShape::foot),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 8f).forGetter(EdictShape::high),
            Timing.CODEC.forGetter(EdictShape::timing),
            Blow.CODEC.forGetter(EdictShape::blow)).apply(in, EdictShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public float range() {
        return field;
    }

    /** In what order they break: two that face each other one after the other, so that one that still stands is never far. */
    private int rank(int which, int first) {
        int on = Math.floorMod(which - first, swords);
        int half = (swords + 1) / 2;
        return 2 * (on % half) + on / half;
    }

    /** After how many waves the sword of this rank breaks. */
    private int breaksAfter(int rank) {
        return breaks == 0 ? waves : rank / breaks;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.origin());
        double turn = score.random().nextDouble() * 360;
        int first = score.random().nextInt(swords);
        int ends = timing.strikes(waves - 1) + STAYS;
        List<Vec3> places = new ArrayList<>();
        for (int i = 0; i < swords; i++) {
            Vec3 way = Score.turned(score.heading(), turn + 360.0 * i / swords);
            Vec3 place = score.ground(middle.add(way.scale(apart)));
            places.add(place);
            int gone = breaksAfter(rank(i, first));
            score.mark(SWORDS + i, 0, Math.min(10, timing.warn() / 2), gone < waves ? timing.strikes(gone) + CRUMBLES : ends, place, way, wide, lee);
        }
        for (int wave = 0; wave < waves; wave++) {
            int now = wave;
            int strikes = timing.strikes(wave);
            Vec3 from = tower == 0 ? middle : score.ground(middle.add(Score.turned(score.heading(), turn + 25 + TURN * wave).scale(tower)));
            score.mark(wave, timing.warns(wave), strikes, strikes + STAYS, from, middle.subtract(from).lengthSqr() < 0.01 ? score.heading() : middle.subtract(from).multiply(1, 0, 1).normalize(), field, foot);
            List<Zone> lees = IntStream.range(0, swords).filter(i -> breaksAfter(rank(i, first)) >= now).<Zone>mapToObj(i -> behind(from, places.get(i))).toList();
            score.beat(strikes, new Zone.Sheltered(new Zone.Disc(middle, field, high), lees), 1, score.newGroup(), 0, blow.isFelt() ? Force.away(from, blow.push(), blow.lift()) : null, false, blow.scar());
        }
    }

    private Zone behind(Vec3 from, Vec3 sword) {
        return new Zone.Strip(sword, sword.subtract(from).multiply(1, 0, 1).normalize(), lee, wide, high);
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", field), Fact.of("qi_art", "count", waves));
    }
}
