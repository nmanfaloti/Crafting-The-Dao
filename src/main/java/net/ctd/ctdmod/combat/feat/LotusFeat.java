package net.ctd.ctdmod.combat.feat;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Blades open as a flower all around who strikes and touch everyone there; then the flower shuts, touches them again and brings them to its heart.
 *
 * @param radius  of the open flower, in blocks
 * @param hangs   ticks before it shuts
 * @param draws   share of the way to the heart that they are sent over, in a tick
 * @param posture how many times what the blow takes from a posture each of the two takes, and {@code force} how many times its damage it does
 */
public record LotusFeat(int at, float radius, int hangs, float draws, float posture, float force) implements Feat {
    static final String KEY = "lotus";
    /** How far over and under its heart it touches, in blocks. */
    private static final double HIGH = 2.5;
    private static final Codec<Float> SOME = Codec.floatRange(0, Float.MAX_VALUE);
    static final MapCodec<LotusFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(LotusFeat::at),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(LotusFeat::radius),
            ExtraCodecs.POSITIVE_INT.fieldOf("hangs").forGetter(LotusFeat::hangs),
            Codec.floatRange(0, 1).fieldOf("draws").forGetter(LotusFeat::draws),
            SOME.fieldOf("posture").forGetter(LotusFeat::posture),
            SOME.fieldOf("force").forGetter(LotusFeat::force)).apply(in, LotusFeat::new));

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        Vec3 heart = fighter.body().position();
        within(fighter, heart).stream().filter(target -> !blow.touched().contains(target)).forEach(target -> Blows.shoot(fighter, blow.flying(posture, force), target));
        int[] left = {hangs};
        Ongoing.start(fighter.body(), () -> {
            if (--left[0] > 0) {
                return true;
            }
            for (LivingEntity target : within(fighter, heart)) {
                Blows.shoot(fighter, blow.flying(posture, force), target);
                Blows.send(target, heart.subtract(target.position()).multiply(1, 0, 1).scale(draws).add(0, target.getDeltaMovement().y, 0));
            }
            return false;
        });
    }

    private List<LivingEntity> within(Fighter fighter, Vec3 heart) {
        return Blows.around(fighter, heart, radius, HIGH);
    }
}
