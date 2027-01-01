package net.ctd.ctdmod.combat.feat;

import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;

/**
 * What a blow sets loose besides the weapon itself: an arrow, a weapon that is thrown, wounds that open later. It is told in the data of
 * the blow, and a new kind only has to be added to {@link #KINDS}.
 */
public interface Feat {
    Map<String, MapCodec<? extends Feat>> KINDS = Map.ofEntries(Map.entry(PullFeat.KEY, PullFeat.CODEC), Map.entry(ThrowFeat.KEY, ThrowFeat.CODEC), Map.entry(ReapFeat.KEY, ReapFeat.CODEC),
            Map.entry(LateWounds.KIND, LateWounds.CODEC), Map.entry(Tear.KEY, Tear.CODEC),
            Map.entry("arrow", ArrowFeat.CODEC), Map.entry("step", StepFeat.CODEC), Map.entry("skyfall", SkyfallFeat.CODEC), Map.entry(TurnFeat.KEY, TurnFeat.CODEC), Map.entry(RiftFeat.KEY, RiftFeat.CODEC),
            Map.entry(PalmFeat.KEY, PalmFeat.CODEC), Map.entry(RippleFeat.KEY, RippleFeat.CODEC),
            Map.entry(FireFeat.KEY, FireFeat.CODEC), Map.entry(ClaimFeat.KEY, ClaimFeat.CODEC),
            Map.entry(SwirlFeat.KEY, SwirlFeat.CODEC), Map.entry(LotusFeat.KEY, LotusFeat.CODEC),
            Map.entry(VolleyFeat.KEY, VolleyFeat.CODEC), Map.entry(SnareFeat.KEY, SnareFeat.CODEC),
            Map.entry(ThunderFeat.KEY, ThunderFeat.CODEC), Map.entry(TalismanFeat.KEY, TalismanFeat.CODEC),
            Map.entry(CleaveFeat.KEY, CleaveFeat.CODEC), Map.entry(PressFeat.KEY, PressFeat.CODEC),
            Map.entry(SealFeat.KEY, SealFeat.CODEC), Map.entry(HangFeat.KEY, HangFeat.CODEC), Map.entry(UnsealFeat.KEY, UnsealFeat.CODEC));

    Codec<Feat> CODEC = Codec.STRING.comapFlatMap(kind -> KINDS.containsKey(kind) ? DataResult.success(kind) : DataResult.error(() -> "Unknown feat: " + kind), kind -> kind)
            .dispatch("kind", Feat::kind, KINDS::get);

    String kind();

    /** Ticks after the start of the movement; for a technique, from the start of the technique. */
    int at();

    /** The same moment, on both sides: what it does to the body of who strikes. */
    default void move(Fighter fighter) {
    }

    /** On the server only. @param blow the one that sets it loose: what it does to those it reaches */
    void release(Fighter fighter, StrikeAction blow);
}
