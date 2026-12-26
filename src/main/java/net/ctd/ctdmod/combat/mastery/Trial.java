package net.ctd.ctdmod.combat.mastery;

import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;

/** What has to be done to reach a level. A new kind only has to be added to {@link #KINDS}. */
public interface Trial {
    Map<String, MapCodec<? extends Trial>> KINDS = Map.of(StreakTrial.KIND, StreakTrial.CODEC, DuelTrial.KIND, DuelTrial.CODEC);

    Codec<Trial> CODEC = Codec.STRING.comapFlatMap(kind -> KINDS.containsKey(kind) ? DataResult.success(kind) : DataResult.error(() -> "Unknown trial: " + kind), kind -> kind)
            .dispatch("kind", Trial::kind, KINDS::get);

    String kind();

    /** How many times something has to be done, for who follows it. */
    int count();

    Attempt begin();

    /** Someone who tries: as many times as they want, one after the other. */
    interface Attempt {
        /** @param now ticks they have fought for, by the same clock as {@link #pass} */
        void see(DeedEvent event, long now);

        /** At each tick. */
        default void pass(long now) {
        }

        /** How far they are, out of {@link Trial#count}. */
        int done();

        boolean isWon();
    }
}
