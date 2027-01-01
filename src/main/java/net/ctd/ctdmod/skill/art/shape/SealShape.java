package net.ctd.ctdmod.skill.art.shape;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Defence;
import net.ctd.ctdmod.skill.SkillEffect;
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
 * A talisman sticks to someone. It leaves them at the last moment and strikes where they were then: all those there, its own author too,
 * whose posture suffers for it.
 *
 * @param radius  of the lightning, in blocks
 * @param backlash what its author loses of their posture if they are in it
 */
public record SealShape(float range, float radius, float high, float backlash, Timing timing, Blow blow) implements ScoreShape {
    public static final String KIND = "seal";
    private static final int STAYS = 20;
    private static final int TICKS = 20;
    public static final MapCodec<SealShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(SealShape::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(SealShape::radius),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("high", 6f).forGetter(SealShape::high),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("backlash").forGetter(SealShape::backlash),
            Timing.CODEC.forGetter(SealShape::timing),
            Blow.CODEC.forGetter(SealShape::blow)).apply(in, SealShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void write(Score score) {
        Vec3 place = score.prey(timing.warns(0));
        int strikes = timing.strikes(0);
        score.mark(0, timing.warns(0), strikes, strikes + STAYS, place, score.heading(), radius, high);
        score.beat(strikes, zone(place), 1, score.newGroup(), 0, blow.isFelt() ? Force.away(place, blow.push(), blow.lift()) : null, false, blow.scar());
    }

    private Zone zone(Vec3 place) {
        return new Zone.Disc(place, radius, high);
    }

    @Override
    public void carry(ArtCast cast, Score score, int age) {
        Mark mark = score.marks().getFirst();
        LivingEntity author = cast.author();
        if (age == mark.at() && zone(mark.place()).touches(author.getBoundingBox())) {
            Defence.unsettle(author, author, backlash);
        }
    }

    @Override
    public List<SkillEffect.Fact> facts() {
        return List.of(SkillEffect.Fact.of("qi_art", "radius", radius), SkillEffect.Fact.of("qi_art", "delay", (float) timing.strikes(0) / TICKS));
    }
}
