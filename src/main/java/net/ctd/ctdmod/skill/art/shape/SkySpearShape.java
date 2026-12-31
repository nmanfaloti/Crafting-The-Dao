package net.ctd.ctdmod.skill.art.shape;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Its author leaps out of sight and falls back on whom they are after; from there, low waves run away over the ground, that one jumps over.
 *
 * @param radius of the fall, in blocks
 * @param leaves ticks before they leap
 * @param waves  how many, one each {@code gap} ticks, that go as far as {@code reach}
 * @param thick  of a wave, {@code crest} its height, {@code speed} in blocks per tick
 */
public record SkySpearShape(float range, float radius, float high, int leaves, int waves, float reach, float thick, float crest, float speed, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "sky_spear";
    /** The index of the mark of the fall. The others are the waves. */
    public static final int FALL = 0;
    /** Ticks to fall, for those who draw it as well. */
    public static final int FALLS = 7;
    /** Ticks of the leap, and how high it goes, in blocks. */
    private static final int LEAPS = 14;
    private static final double SKY = 34;
    /** They hold on to the shaft this high, in blocks, and stand on this side of it. */
    private static final double HOLDS = 5;
    private static final double BESIDE = 1.4;
    private static final int STAYS = 64;

    public static final MapCodec<SkySpearShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(SkySpearShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(SkySpearShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 6f).forGetter(SkySpearShape::high),
            ExtraCodecs.POSITIVE_INT.fieldOf("leaves").forGetter(SkySpearShape::leaves),
            ExtraCodecs.intRange(1, 6).fieldOf("waves").forGetter(SkySpearShape::waves),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(SkySpearShape::reach),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("thick").forGetter(SkySpearShape::thick),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("crest").forGetter(SkySpearShape::crest),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(SkySpearShape::speed),
            Timing.CODEC.forGetter(SkySpearShape::timing),
            Blow.CODEC.forGetter(SkySpearShape::blow)).apply(in, SkySpearShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        Vec3 place = score.prey(timing.warns(0));
        int strikes = timing.strikes(0);
        score.mark(FALL, timing.warns(0), strikes, strikes + STAYS, place, score.heading(), radius, reach);
        score.beat(strikes, new Zone.Disc(place, radius, high), 1, score.newGroup(), 0, blow.isFelt() ? Force.away(place, blow.push(), blow.lift()) : null, false, blow.scar());
        int runs = (int) Math.ceil((reach - radius) / speed);
        for (int wave = 0; wave < waves; wave++) {
            int starts = timing.strikes(wave);
            score.mark(1 + wave, starts, starts, starts + runs, place, score.heading(), radius, reach);
            int group = score.newGroup();
            for (int tick = 1; tick <= runs; tick++) {
                double far = radius + speed * tick;
                score.beat(starts + tick, new Zone.Rim(place, far - thick / 2, far + thick / 2, crest), 1, group, 0, blow.isFelt() ? Force.away(place, blow.push(), blow.lift()) : null, false, 0);
            }
        }
    }

    @Override
    public void carry(ArtCast cast, Score score, int age) {
        int strikes = timing.strikes(0);
        if (age <= leaves || age > strikes) {
            return;
        }
        LivingEntity author = cast.author();
        Vec3 start = score.origin();
        Mark fall = score.marks().getFirst();
        double up = Math.min(1, (double) (age - leaves) / LEAPS);
        double down = Math.max(0, (double) (age - strikes + FALLS) / FALLS);
        Vec3 beside = fall.place().subtract(score.heading().scale(BESIDE));
        Vec3 at = down > 0 ? beside.add(0, HOLDS * (1 - down) + SKY * (1 - down * down), 0) : start.add(0, SKY * up * (2 - up), 0);
        author.setPos(at.x, at.y, at.z);
        author.resetFallDistance();
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "radius", reach), Fact.of("qi_art", "count", waves));
    }
}
