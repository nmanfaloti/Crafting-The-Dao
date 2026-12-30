package net.ctd.ctdmod.skill.art.shape;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Aftermath;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Defence.Outcome;
import net.ctd.ctdmod.combat.boon.Tolling;
import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.skill.art.score.Force;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/**
 * A bell around its author, that gives back each blow it receives. Nothing happens to those who do not strike it.
 *
 * @param range from how far a blow is given back: farther, it is only stopped
 * @param opens ticks before it stands
 * @param lasts ticks it stands
 * @param again ticks from one answer to the next for the same one
 */
public record BellShape(float range, int opens, int lasts, int again, Blow blow) implements ScoreShape {
    public static final String KIND = "bell";
    private static final int TICKS = 20;

    public static final MapCodec<BellShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(BellShape::range),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("opens").forGetter(BellShape::opens),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(BellShape::lasts),
            ExtraCodecs.POSITIVE_INT.fieldOf("again").forGetter(BellShape::again),
            Blow.CODEC.forGetter(BellShape::blow)).apply(in, BellShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public boolean isForNear() {
        return true;
    }

    @Override
    public void write(Score score) {
        score.mark(0, 0, opens, opens + lasts, score.origin(), score.heading(), range, 0);
    }

    @Override
    public void carry(ArtCast cast, Score score, int age) {
        Fighter fighter = Fighter.of(cast.author());
        if (age == opens && fighter != null) {
            fighter.grant(new Tolling(lasts, again, giver -> giveBack(cast, giver)));
        }
    }

    private void giveBack(ArtCast cast, LivingEntity giver) {
        LivingEntity author = cast.author();
        if (giver.distanceTo(author) > range || !cast.mayTouch(giver)) {
            return;
        }
        Outcome outcome = cast.touch(giver, author.position(), 1);
        if (blow.isFelt() && outcome != Outcome.DODGED && outcome != Outcome.DEFLECTED) {
            Aftermath.fling(giver, Force.away(author.position(), blow.push(), blow.lift()).on(giver.position()));
        }
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "lasts", (float) lasts / TICKS));
    }
}
