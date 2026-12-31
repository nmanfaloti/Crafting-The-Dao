package net.ctd.ctdmod.combat.boon;

import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;

/** What a technique tells of the {@link Boon} it leaves. A new kind only has to be added to {@link #KINDS}. */
public interface BoonProfile {
    Map<String, MapCodec<? extends BoonProfile>> KINDS = Map.of(Swallows.KEY, SwallowsProfile.CODEC, Mountain.KEY, MountainProfile.CODEC, Shadows.KEY, ShadowsProfile.CODEC, Blossoms.KEY, BlossomsProfile.CODEC, Reply.KEY, ReplyProfile.CODEC,
            Cling.KEY, ClingProfile.CODEC, Circle.KEY, CircleProfile.CODEC,
            Smoked.KEY, SmokedProfile.CODEC);

    Codec<BoonProfile> CODEC = Codec.STRING.comapFlatMap(kind -> KINDS.containsKey(kind) ? DataResult.success(kind) : DataResult.error(() -> "Unknown boon: " + kind), kind -> kind)
            .dispatch("kind", BoonProfile::kind, KINDS::get);

    String kind();

    Boon begin();

    /** Whether it is worth nothing unless a blow comes. */
    default boolean needsBlow() {
        return false;
    }
}
