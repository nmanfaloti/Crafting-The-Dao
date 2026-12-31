package net.ctd.ctdmod.combat.feat;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * The cut that nobody felt: all those the blow touched keep it on them. It opens by itself in the end, or sooner if the blade goes home: see
 * {@link UnsealFeat}.
 *
 * @param lasts   ticks it stays closed
 * @param posture how many times what the blow takes from a posture it takes, and {@code force} how many times its damage it does
 */
public record SealFeat(int at, int lasts, float posture, float force) implements Feat {
    public static final String KEY = "seal";
    static final MapCodec<SealFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(SealFeat::at),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(SealFeat::lasts),
            Codec.floatRange(0, Float.MAX_VALUE).optionalFieldOf("posture", 0f).forGetter(SealFeat::posture),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("force").forGetter(SealFeat::force)).apply(in, SealFeat::new));

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        for (Entity touched : List.copyOf(blow.touched())) {
            if (touched instanceof LivingEntity target && target.isAlive()) {
                SealedCuts.add(fighter, target, blow, lasts, posture, force);
            }
        }
    }
}
