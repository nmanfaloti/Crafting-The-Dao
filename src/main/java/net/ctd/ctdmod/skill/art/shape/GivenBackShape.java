package net.ctd.ctdmod.skill.art.shape;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.boon.Hoard;
import net.ctd.ctdmod.skill.SkillEffect.Fact;
import net.ctd.ctdmod.skill.art.ArtCast;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Their author takes all that they are given for a while, then gives it back at once in a wave. Whoever does not strike them has nothing to fear.
 *
 * @param opens ticks before they take it
 * @param lasts ticks they do
 * @param most  how many blows they can hold
 * @param size  how far the wave goes for the first blow, in blocks, and {@code more} for each of the others
 * @param speed in blocks per tick, and {@code high} how high one has to jump
 * @param power what each of the others adds to its strength, as a share of it
 */
public record GivenBackShape(int opens, int lasts, int most, float size, float more, float speed, float high, float power, Blow blow) implements ScoreShape {
    public static final String KIND = "given_back";
    private static final int TICKS = 20;

    public static final MapCodec<GivenBackShape> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("opens").forGetter(GivenBackShape::opens),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(GivenBackShape::lasts),
            ExtraCodecs.POSITIVE_INT.fieldOf("most").forGetter(GivenBackShape::most),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("size").forGetter(GivenBackShape::size),
            Codec.floatRange(0, 8).fieldOf("more").forGetter(GivenBackShape::more),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(GivenBackShape::speed),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("high").forGetter(GivenBackShape::high),
            Codec.floatRange(0, 8).fieldOf("power").forGetter(GivenBackShape::power),
            Blow.CODEC.forGetter(GivenBackShape::blow)).apply(in, GivenBackShape::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public float range() {
        return size;
    }

    @Override
    public boolean isForNear() {
        return true;
    }

    /** What comes back is another art: nobody knows yet how large it is. */
    @Override
    public void write(Score score) {
        score.mark(0, 0, opens, opens + lasts, score.origin(), score.heading(), size, 0);
    }

    @Override
    public void carry(ArtCast cast, Score score, int age) {
        Fighter fighter = Fighter.of(cast.author());
        if (age == opens && fighter != null) {
            fighter.grant(new Hoard(lasts, most, held -> giveBack(cast, held)));
        }
    }

    private void giveBack(ArtCast cast, int held) {
        float far = size + more * (held - 1);
        ScoreShape wave = new WaveShape(1, far, speed, high, false, new Timing(0, 0, 0), blow);
        new ChainShape(List.of(new ChainShape.Step(0, 1 + power * (held - 1), wave))).unleash(cast);
    }

    @Override
    public List<Fact> facts() {
        return List.of(Fact.of("qi_art", "lasts", (float) lasts / TICKS));
    }
}
