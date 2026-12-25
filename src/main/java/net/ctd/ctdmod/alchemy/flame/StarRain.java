package net.ctd.ctdmod.alchemy.flame;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The night sky opens over the place, and stars of fire fall from it.
 *
 * @param gather   ticks before the first star
 * @param duration ticks in all
 * @param interval ticks between two stars
 * @param splash   radius of the blow of a star
 */
public record StarRain(float meditationCost, float radius, int gather, int duration, int interval, float splash, FlameHit hit) implements FlameField.Attack {
    /** Ticks a star falls. */
    private static final int FALL = 14;
    /** Ticks the sky takes to close, once the last star has fallen. */
    private static final int CLOSE = 20;
    /** One star in this many falls at random. */
    private static final int STRAY = 3;
    /** Ticks before the same enemy is struck again. */
    private static final int REST = 12;

    static final MapCodec<StarRain> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FlameAttacks.COST.fieldOf("meditation_cost").forGetter(StarRain::meditationCost),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(StarRain::radius),
            ExtraCodecs.POSITIVE_INT.fieldOf("gather").forGetter(StarRain::gather),
            ExtraCodecs.POSITIVE_INT.fieldOf("duration").forGetter(StarRain::duration),
            ExtraCodecs.POSITIVE_INT.fieldOf("interval").forGetter(StarRain::interval),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("splash").forGetter(StarRain::splash),
            FlameHit.CODEC.fieldOf("hit").forGetter(StarRain::hit)
    ).apply(instance, StarRain::new));

    @Override
    public MapCodec<StarRain> codec() {
        return CODEC;
    }

    /** How far the sky is open at this age, 0 to 1. */
    @Override
    public float gloom(float age) {
        return Mth.clamp(Math.min(age / gather, (duration - age) / CLOSE), 0, 1);
    }

    /** Where this enemy will be when the star lands, if they are a player who keeps running the same way. */
    private static Vec3 ahead(LivingEntity foe) {
        return foe instanceof ServerPlayer ? foe.position().add(foe.getKnownMovement().multiply(FALL, 0, FALL)) : foe.position();
    }

    @Override
    public void burn(FlameField field, ServerLevel level, ServerPlayer owner) {
        int age = field.tickCount;
        float reach = radius * field.size();
        if (age == 1) {
            field.sound(SoundEvents.END_PORTAL_SPAWN, 0.5f, 1.4f);
        }
        int sent = age - gather;
        if (sent >= 0 && sent % interval == 0 && age < duration - FALL - CLOSE) {
            List<LivingEntity> foes = FlameTargets.around(field, owner, field.position(), reach);
            int star = sent / interval;
            int aimed = star - star / STRAY - 1;                                // counts these alone, or some enemies would never get their turn
            Vec3 target = foes.isEmpty() || star % STRAY == 0 ? field.somewhere(reach) : ahead(foes.get(aimed % foes.size()));
            field.send(level, FlameField.ground(level, target, field), FALL);
        }
        for (Vec3 place : field.landed()) {
            for (LivingEntity foe : FlameTargets.around(field, owner, place, splash * field.size())) {
                if (field.spared(foe, REST)) {
                    field.strike(foe, hit, place);
                }
            }
            FlameScars.crater(level, place, 1.6f * field.size());
            level.playSound(null, place.x, place.y, place.z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 1.2f,
                    0.6f + 0.3f * field.getRandom().nextFloat());
        }
    }
}
