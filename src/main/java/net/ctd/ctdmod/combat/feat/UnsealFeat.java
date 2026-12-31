package net.ctd.ctdmod.combat.feat;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.minecraft.util.ExtraCodecs;

/** The blade goes home, and all the cuts it left on others open together: see {@link SealFeat}. */
public record UnsealFeat(int at) implements Feat {
    public static final String KEY = "unseal";
    static final MapCodec<UnsealFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(UnsealFeat::at)).apply(in, UnsealFeat::new));

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        SealedCuts.openAll(fighter);
    }
}
