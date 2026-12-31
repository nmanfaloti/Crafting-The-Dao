package net.ctd.ctdmod.village.murim.duel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/**
 * Of the friendly duels at the dojo. Times are in ticks.
 *
 * @param talk     what the members of the sect say to whom comes
 * @param from     until when of the day they accept
 * @param meets    how long one may take to come to the court
 * @param counts   before it begins
 * @param left     the health of whoever has lost
 * @param leaves   how far from the court one gives up
 * @param rests    before the same rival accepts another one
 */
public record DuelRules(ResourceLocation talk, int from, int until, int meets, int counts, float left, int leaves, int rests) {
    public static final Codec<DuelRules> CODEC = RecordCodecBuilder.create(in -> in.group(
            ResourceLocation.CODEC.fieldOf("talk").forGetter(DuelRules::talk),
            Codec.intRange(0, 23999).fieldOf("from").forGetter(DuelRules::from),
            Codec.intRange(0, 24000).fieldOf("until").forGetter(DuelRules::until),
            ExtraCodecs.POSITIVE_INT.fieldOf("meets").forGetter(DuelRules::meets),
            ExtraCodecs.POSITIVE_INT.fieldOf("counts").forGetter(DuelRules::counts),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("left").forGetter(DuelRules::left),
            ExtraCodecs.POSITIVE_INT.fieldOf("leaves").forGetter(DuelRules::leaves),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("rests").forGetter(DuelRules::rests)).apply(in, DuelRules::new));

    boolean isTime(int time) {
        return time >= from && time < until;
    }
}
