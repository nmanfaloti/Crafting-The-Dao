package net.ctd.ctdmod.skill.art.shape;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

/**
 * Its author rises into the sky and pulls the North Star down on the place. Talismans in a circle feed it: each one that is torn makes it
 * smaller, and what it crushes as well. Meanwhile, pieces of it fall on whom it is for.
 *
 * @param count  of the talismans, and {@code circle} how far from the middle they hang, in blocks
 * @param least  what it crushes with none of them left, in blocks, and {@code each} what each adds to that
 * @param falls  ticks before it reaches the ground
 * @param shards how many pieces fall before it, each {@code shard} blocks wide, told as the timing says
 */
public record NorthStarShape(float field, int count, float circle, float least, float each, int falls, int shards, float shard, float high, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "north_star";
    /** The index of the mark of the star. The others are its pieces, and its {@link Talismans}. */
    public static final int STAR = 0;
    /** From how high it comes, and where its author hangs, in blocks. */
    public static final double SKY = 46;
    private static final double RISES = 15;
    private static final int RISING = 24;
    /** Ticks after the fall at which they are back on the ground. */
    private static final int LANDS = 12;
    private static final int STAYS = 40;
    private static final int GONE = 14;
    /** What a piece does, for one of the star itself. */
    private static final float PIECE = 0.35f;
    public static final MapCodec<NorthStarShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("field").forGetter(NorthStarShape::field),
            ExtraCodecs.intRange(1, 12).fieldOf("count").forGetter(NorthStarShape::count),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("circle").forGetter(NorthStarShape::circle),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("least").forGetter(NorthStarShape::least),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("each").forGetter(NorthStarShape::each),
            ExtraCodecs.POSITIVE_INT.fieldOf("falls").forGetter(NorthStarShape::falls),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("shards").forGetter(NorthStarShape::shards),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("shard").forGetter(NorthStarShape::shard),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 20f).forGetter(NorthStarShape::high),
            Timing.CODEC.forGetter(NorthStarShape::timing),
            Blow.CODEC.forGetter(NorthStarShape::blow)).apply(in, NorthStarShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public float range() {
        return field;
    }

    @Override
    public void write(Score score) {
        Vec3 middle = score.ground(score.origin());
        float wide = least;
        for (int i = 0; i < count; i++) {
            Talismans.hang(score, i, RISING / 2, falls, score.ground(middle.add(score.heading(360.0 * i / count).scale(circle))));
            wide += Talismans.hangs(score, i, falls) ? each : 0;
        }
        score.mark(STAR, RISING, falls, falls + STAYS, middle, score.heading(), wide, high);
        score.beat(falls, new Zone.Disc(middle, wide, high), 1, score.newGroup(), 0, blow.isFelt() ? Force.away(middle, blow.push(), blow.lift()) : null, false, blow.scar());
        for (int i = 0; i < shards; i++) {
            int strikes = timing.strikes(i);
            Vec3 prey = score.prey(timing.warns(i));
            score.mark(1 + i, timing.warns(i), strikes, strikes + GONE, prey, score.heading(), shard, high);
            score.beat(strikes, new Zone.Disc(prey, shard, high), PIECE, score.newGroup(), 0, null, false, 0);
        }
    }

    @Override
    public void carry(ArtCast cast, Score score, int age) {
        if (age > falls + LANDS) {
            return;
        }
        Vec3 middle = score.marks().stream().filter(mark -> mark.index() == STAR).findFirst().orElseThrow().place();
        double up = Math.min(1, (double) age / RISING);
        double down = Math.max(0, (double) (age - falls) / LANDS);
        Vec3 at = score.origin().lerp(middle, up).add(0, RISES * up * (2 - up) * (1 - down * down), 0);
        cast.author().setPos(at.x, at.y, at.z);
        cast.author().resetFallDistance();
    }

    @Override
    public List<Integer> broken(ArtCast cast, Score score, int age) {
        return Talismans.torn(cast, score, age);
    }

    @Override
    public List<SkillEffect.Fact> facts() {
        return List.of(SkillEffect.Fact.of("qi_art", "radius", least + each * count), SkillEffect.Fact.of("qi_art", "count", count));
    }
}
