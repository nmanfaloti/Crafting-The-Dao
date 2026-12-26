package net.ctd.ctdmod.combat.style;

import java.util.List;
import java.util.Optional;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.feat.Feat;

import net.minecraft.util.ExtraCodecs;

/**
 * One blow of a style. Its times, in ticks, are those of its movement in {@code assets/ctdmod/combat_anim/<style>}.
 *
 * @param from    when the weapon starts to cut, and {@code to} when it stops: until then, whoever strikes is committed
 * @param next    when another blow may follow
 * @param length  when the body is back at rest
 * @param sweep   from where to where the weapon goes, in degrees to the right of where the striker looks; nowhere if not told
 * @param wide    how far aside of the weapon it still touches, in degrees
 * @param reach   in blocks, from the eyes
 * @param step    how fast the striker goes ahead as they strike, in blocks per tick; back if negative
 * @param draw    the same while the blow gathers: a step back before a thrust
 * @param posture what it takes from the posture of who receives it
 * @param push    how fast it sends away whoever does not guard, in blocks per tick
 * @param lift    the same upwards; down if negative
 * @param force   how many times the damage of the weapon it does
 * @param feats   what it sets loose besides the weapon itself
 * @param gather  if it has to be gathered to have its strength
 */
public record StrikeProfile(String movement, int from, int to, int next, int length, Pair<Float, Float> sweep, float wide, float reach, float step, float draw, float posture, float push, float lift, float force, List<Feat> feats, Optional<GatherProfile> gather) {
    private static final float WIDE = 14;
    /** Of a weapon that touches nobody itself: only what it sets loose does. */
    private static final Pair<Float, Float> NOWHERE = Pair.of(Float.NaN, Float.NaN);
    private static final float FASTEST = 3;
    private static final Codec<Pair<Float, Float>> SWEEP = Codec.FLOAT.listOf(2, 2).xmap(ends -> Pair.of(ends.get(0), ends.get(1)),
            ends -> List.of(ends.getFirst(), ends.getSecond()));

    public static final Codec<StrikeProfile> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.STRING.fieldOf("movement").forGetter(StrikeProfile::movement),
            ExtraCodecs.POSITIVE_INT.fieldOf("from").forGetter(StrikeProfile::from),
            ExtraCodecs.POSITIVE_INT.fieldOf("to").forGetter(StrikeProfile::to),
            ExtraCodecs.POSITIVE_INT.fieldOf("next").forGetter(StrikeProfile::next),
            ExtraCodecs.POSITIVE_INT.fieldOf("length").forGetter(StrikeProfile::length),
            SWEEP.optionalFieldOf("sweep", NOWHERE).forGetter(StrikeProfile::sweep),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("wide", WIDE).forGetter(StrikeProfile::wide),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(StrikeProfile::reach),
            Codec.FLOAT.optionalFieldOf("step", 0f).forGetter(StrikeProfile::step),
            Codec.FLOAT.optionalFieldOf("draw", 0f).forGetter(StrikeProfile::draw),
            Codec.floatRange(0, 1000).fieldOf("posture").forGetter(StrikeProfile::posture),
            Codec.floatRange(0, FASTEST).optionalFieldOf("push", 0f).forGetter(StrikeProfile::push),
            Codec.floatRange(-FASTEST, FASTEST).optionalFieldOf("lift", 0f).forGetter(StrikeProfile::lift),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("force", 1f).forGetter(StrikeProfile::force),
            Feat.CODEC.listOf().optionalFieldOf("feats", List.of()).forGetter(StrikeProfile::feats),
            GatherProfile.CODEC.optionalFieldOf("gather").forGetter(StrikeProfile::gather)).apply(in, StrikeProfile::new));

    /** Whether the weapon itself touches anyone. */
    public boolean sweeps() {
        return !sweep.equals(NOWHERE);
    }

    /** Where the weapon is, in degrees to the right, this long after it started to cut. */
    public float sweepAt(float ticks) {
        float part = Math.clamp(ticks / (to - from + 1), 0, 1);
        return sweep.getFirst() + (sweep.getSecond() - sweep.getFirst()) * part;
    }

    /** The same, but for what it takes from a posture and how much it hurts. */
    public StrikeProfile with(float otherPosture, float otherForce) {
        return new StrikeProfile(movement, from, to, next, length, sweep, wide, reach, step, draw, otherPosture, push, lift, otherForce, feats, gather);
    }

    /** Where its feats take who strikes at this age of the movement. */
    public void carry(Fighter fighter, int age) {
        feats.forEach(feat -> feat.carry(fighter, age));
    }

    /** What is set loose at this age of the movement. */
    public void release(Fighter fighter, StrikeAction blow, int age) {
        for (Feat feat : feats) {
            if (feat.at() == age) {
                feat.move(fighter);
                if (!fighter.body().level().isClientSide) {
                    feat.release(fighter, blow);
                }
            }
        }
    }
}
