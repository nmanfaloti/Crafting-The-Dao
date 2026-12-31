package net.ctd.ctdmod.combat.feat;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.SnarePayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A nest of threads left where its author stood. The first enemy whose feet touch it springs it: all those in it are cut, slowed and
 * poisoned. It is low, so one jumps over it.
 *
 * @param arms    ticks before it can be sprung
 * @param lasts   ticks it waits for someone, once it can
 * @param radius  in blocks
 * @param holds   ticks they are slowed, and {@code poisons} ticks they are poisoned
 * @param posture how many times what the blow takes from a posture it takes, and {@code force} how many times its damage it does
 */
public record SnareFeat(int at, int arms, int lasts, float radius, int holds, int poisons, float posture, float force) implements Feat {
    public static final String KEY = "snare";
    static final MapCodec<SnareFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(SnareFeat::at),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("arms").forGetter(SnareFeat::arms),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(SnareFeat::lasts),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(SnareFeat::radius),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("holds").forGetter(SnareFeat::holds),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("poisons").forGetter(SnareFeat::poisons),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("posture", 1f).forGetter(SnareFeat::posture),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("force", 1f).forGetter(SnareFeat::force)).apply(in, SnareFeat::new));
    private static final double SEEN = 64;
    /** How high its threads still catch a foot, in blocks. */
    private static final double HIGH = 0.5;
    private static final int SLOWS = 3;

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        LivingEntity body = fighter.body();
        Vec3 middle = Aim.floor(body, body.position().add(0, HIGH, 0));
        StrikeAction springs = blow.flying(posture, force);
        tell(body, middle, arms + lasts, false);
        int[] age = {0};
        Ongoing.start(body, () -> {
            age[0]++;
            List<LivingEntity> caught = age[0] <= arms ? List.of() : Blows.around(fighter, middle, radius, HIGH);
            if (!caught.isEmpty()) {
                tell(body, middle, arms + lasts - age[0], true);
                caught.forEach(target -> close(fighter, springs, target));
            }
            return caught.isEmpty() && age[0] < arms + lasts;
        });
    }

    private void close(Fighter fighter, StrikeAction springs, LivingEntity target) {
        Blows.shoot(fighter, springs, target);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, holds, SLOWS), fighter.body());
        target.addEffect(new MobEffectInstance(MobEffects.POISON, poisons), fighter.body());
    }

    private void tell(LivingEntity body, Vec3 middle, int left, boolean sprung) {
        CTDNetworking.sendNear((ServerLevel) body.level(), middle, SEEN, new SnarePayload(body.getId(), middle, radius, left, sprung));
    }
}
