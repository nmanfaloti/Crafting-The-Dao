package net.ctd.ctdmod.alchemy.flame;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Frost runs over the ground and holds the enemies in ice, where they cannot do anything; then huge crystals burst out of it and break them.
 *
 * @param spread ticks the frost takes to cover the ground
 * @param hold   ticks before the crystals burst
 * @param hit    of the frost
 * @param burst  of the crystals
 */
public record FrostBloom(float meditationCost, float radius, int spread, int hold, FlameHit hit, FlameHit burst) implements FlameField.Attack {
    /** Ticks the crystals stand, then break. */
    public static final int STAND = 34;

    static final MapCodec<FrostBloom> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FlameAttacks.COST.fieldOf("meditation_cost").forGetter(FrostBloom::meditationCost),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(FrostBloom::radius),
            ExtraCodecs.POSITIVE_INT.fieldOf("spread").forGetter(FrostBloom::spread),
            ExtraCodecs.POSITIVE_INT.fieldOf("hold").forGetter(FrostBloom::hold),
            FlameHit.CODEC.fieldOf("hit").forGetter(FrostBloom::hit),
            FlameHit.CODEC.fieldOf("burst").forGetter(FrostBloom::burst)
    ).apply(instance, FrostBloom::new));

    @Override
    public MapCodec<FrostBloom> codec() {
        return CODEC;
    }

    public int burstAt() {
        return spread + hold;
    }

    @Override
    public int duration() {
        return burstAt() + STAND;
    }

    /** Share of the ground covered at this age. */
    public float covered(float age) {
        float t = Mth.clamp(age / spread, 0, 1);
        return t * (2 - t);
    }

    @Override
    public float violence(float age) {
        return Math.max(0.2f * FlameField.blow(age, 0, spread), FlameField.blow(age, burstAt(), 16));
    }

    @Override
    public void burn(FlameField field, ServerLevel level, ServerPlayer owner) {
        int age = field.tickCount;
        Vec3 centre = field.position();
        float reach = radius * field.size() * covered(age);
        if (age == 1) {
            field.sound(SoundEvents.PLAYER_HURT_FREEZE, 1.5f, 0.5f);
        }
        if (age <= spread && age % 3 == 0) {
            FlameScars.freeze(level, centre, reach);
        }
        if (age < burstAt()) {
            for (LivingEntity foe : FlameTargets.around(field, owner, centre, reach)) {
                if (field.spared(foe, Integer.MAX_VALUE)) {
                    field.strikeInPlace(foe, hit, centre);
                    field.drag(foe, Vec3.ZERO);                                                // stopped short
                }
                foe.setTicksFrozen(foe.getTicksRequiredToFreeze() + burstAt() - age);          // the ice around it shows while it is frozen
                field.hold(foe, CTDMobEffects.STUNNED);
            }
        } else if (age == burstAt()) {
            for (LivingEntity foe : FlameTargets.around(field, owner, centre, reach)) {
                foe.setTicksFrozen(0);
                foe.removeEffect(CTDMobEffects.STUNNED);
                field.strike(foe, burst, centre);
            }
            field.sound(SoundEvents.GLASS_BREAK, 2, 0.5f);
            field.sound(SoundEvents.TRIDENT_THUNDER.value(), 1.2f, 1.6f);
        } else if (age == burstAt() + STAND * 2 / 3) {
            field.sound(SoundEvents.GLASS_BREAK, 1.4f, 0.8f);
        }
    }
}
