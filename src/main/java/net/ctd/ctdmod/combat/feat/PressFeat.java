package net.ctd.ctdmod.combat.feat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The presence of whoever strikes weighs on all enemies around: they fall back to the ground, and are slow for a while.
 *
 * @param lasts   ticks, and {@code slows} how much: the level of slowness, from 0
 * @param posture how many times what the blow takes from a posture it takes, and {@code force} how many times its damage it does
 */
public record PressFeat(int at, float radius, int lasts, int slows, float posture, float force) implements Feat {
    public static final String KEY = "press";
    private static final double HIGH = 6;
    private static final Vec3 DOWN = new Vec3(0, -0.8, 0);
    private static final Codec<Float> SOME = Codec.floatRange(0, Float.MAX_VALUE);

    static final MapCodec<PressFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(PressFeat::at),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(PressFeat::radius),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(PressFeat::lasts),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("slows").forGetter(PressFeat::slows),
            SOME.optionalFieldOf("posture", 1f).forGetter(PressFeat::posture),
            SOME.optionalFieldOf("force", 1f).forGetter(PressFeat::force)).apply(in, PressFeat::new));

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        LivingEntity body = fighter.body();
        StrikeAction weight = blow.flying(posture, force);
        for (LivingEntity target : Blows.around(fighter, body.position(), radius, HIGH)) {
            Blows.shoot(fighter, weight, target);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, lasts, slows), body);
            if (!target.onGround()) {
                Blows.send(target, DOWN);
            }
        }
    }
}
