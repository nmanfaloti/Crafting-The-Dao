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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Black clouds gather, and dragons of lightning dive out of them on the enemies, one after another. The lightning leaps
 * to whoever stands near.
 *
 * @param gather   ticks before the first dragon
 * @param interval ticks between two dragons
 * @param splash   radius of the blow of a dragon
 * @param leap     how far the lightning goes from there
 * @param chain    what it does to those it leaps to
 */
public record DragonStorm(float meditationCost, float radius, int gather, int dragons, int interval, float splash, float leap, FlameHit hit, FlameHit chain)
        implements FlameField.Attack {
    /** Ticks of the dive. */
    private static final int DIVE = 11;
    /** Ticks the clouds take to go. */
    public static final int CLEAR = 24;

    static final MapCodec<DragonStorm> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FlameAttacks.COST.fieldOf("meditation_cost").forGetter(DragonStorm::meditationCost),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(DragonStorm::radius),
            ExtraCodecs.POSITIVE_INT.fieldOf("gather").forGetter(DragonStorm::gather),
            ExtraCodecs.POSITIVE_INT.fieldOf("dragons").forGetter(DragonStorm::dragons),
            ExtraCodecs.POSITIVE_INT.fieldOf("interval").forGetter(DragonStorm::interval),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("splash").forGetter(DragonStorm::splash),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("leap").forGetter(DragonStorm::leap),
            FlameHit.CODEC.fieldOf("hit").forGetter(DragonStorm::hit),
            FlameHit.CODEC.fieldOf("chain").forGetter(DragonStorm::chain)
    ).apply(instance, DragonStorm::new));

    @Override
    public MapCodec<DragonStorm> codec() {
        return CODEC;
    }

    @Override
    public int duration() {
        return gather + dragons * interval + DIVE + CLEAR;
    }

    @Override
    public float gloom(float age) {
        return Mth.clamp(Math.min(age / gather, (duration() - age) / CLEAR), 0, 1);
    }

    @Override
    public void burn(FlameField field, ServerLevel level, ServerPlayer owner) {
        int age = field.tickCount;
        float reach = radius * field.size();
        if (age == 1) {
            field.sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 1.5f, 0.6f);
        }
        int sent = age - gather;
        if (sent >= 0 && sent % interval == 0 && sent / interval < dragons) {
            // the one that suffered the least from them so far
            List<LivingEntity> foes = FlameTargets.around(field, owner, field.position(), reach);
            Vec3 target = foes.stream().filter(foe -> field.spared(foe, interval * foes.size())).findFirst().or(() -> foes.stream().findFirst())
                    .map(Entity::position).orElseGet(() -> field.somewhere(reach));
            field.send(level, FlameField.ground(level, target, field), DIVE);
            field.sound(SoundEvents.ENDER_DRAGON_GROWL, 0.6f, 1.3f + 0.05f * sent / interval);
        }
        for (Vec3 place : field.landed()) {
            float size = field.size();
            List<LivingEntity> struck = FlameTargets.around(field, owner, place, splash * size);
            struck.forEach(foe -> field.strike(foe, hit, place));
            FlameTargets.around(field, owner, place, (splash + leap) * size).stream().filter(foe -> !struck.contains(foe))
                    .forEach(foe -> chain.strike(field, foe, place));
            FlameScars.crater(level, place, 1.4f * size);
            level.playSound(null, place.x, place.y, place.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 2, 0.9f);
        }
    }
}
