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
    Map<String, MapCodec<? extends Feat>> KINDS = Map.of(PullFeat.KEY, PullFeat.CODEC, ThrowFeat.KEY, ThrowFeat.CODEC, ReapFeat.KEY, ReapFeat.CODEC, LateWounds.KIND, LateWounds.CODEC, Slip.KEY, Slip.CODEC, Tear.KEY, Tear.CODEC);

    Codec<Feat> CODEC = Codec.STRING.comapFlatMap(kind -> KINDS.containsKey(kind) ? DataResult.success(kind) : DataResult.error(() -> "Unknown feat: " + kind), kind -> kind)
            .dispatch("kind", Feat::kind, KINDS::get);

    String kind();

    /** Ticks after the start of the movement; for a technique, from the start of the technique. */
    int at();

    /** On the server only. @param blow the one that sets it loose: what it does to those it reaches */
    void release(Fighter fighter, StrikeAction blow);

    /** Where it takes who strikes, at each tick of a blow that is not a technique. On both sides: players move on their own client. */
    default void moves(Fighter fighter, int age) {
    }
}
