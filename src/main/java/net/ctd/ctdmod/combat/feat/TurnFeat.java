package net.ctd.ctdmod.combat.feat;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.minecraft.util.ExtraCodecs;

/** The weapon turns what comes from ahead aside, as a perfect guard would. @param ticks for how long */
public record TurnFeat(int at, int ticks) implements Feat {
    public static final String KEY = "turn";
    static final MapCodec<TurnFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(TurnFeat::at),
            ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(TurnFeat::ticks)).apply(in, TurnFeat::new));

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        fighter.turn(ticks);
    }
}
