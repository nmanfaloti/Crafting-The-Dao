package net.ctd.ctdmod.combat.feat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.minecraft.util.ExtraCodecs;

/** Whoever strikes slides on the ground, any way. @param angle to the right of where they look, in degrees, @param speed in blocks per tick at first */
public record StepFeat(int at, float angle, float speed) implements Feat {
    static final MapCodec<StepFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(StepFeat::at),
            Codec.FLOAT.fieldOf("angle").forGetter(StepFeat::angle),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(StepFeat::speed)).apply(in, StepFeat::new));

    @Override
    public String kind() {
        return "step";
    }

    @Override
    public void move(Fighter fighter) {
        if (fighter.body().onGround()) {
            fighter.leap(angle, speed);
        }
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
    }
}
