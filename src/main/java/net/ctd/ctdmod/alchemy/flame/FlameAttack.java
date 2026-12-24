package net.ctd.ctdmod.alchemy.flame;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * How a flame is thrown at enemies (see {@link FlameProjectile}). The numbers are those of a full charge at full power.
 *
 * @param damage         on each target
 * @param meditationCost Qi it takes, in ticks of meditation
 * @param speed          blocks per tick
 * @param gravity        how much it falls, blocks per tick each tick
 * @param size           half its height, in blocks
 * @param burst          radius of the explosion where it lands; 0 to hit only what it touches
 * @param homing         how sharply it turns towards the nearest enemy, 0 (never) to 1
 * @param piercing       whether it goes through its targets
 * @param knockback      how strongly it pushes them
 * @param lifetime       ticks before it goes out
 * @param effects        given to the targets; they last as long as the power allows
 */
public record FlameAttack(float damage, float meditationCost, float speed, float gravity, float size, float burst, float homing,
        boolean piercing, float knockback, int lifetime, List<MobEffectInstance> effects) {
    private static final Codec<Float> POSITIVE_OR_ZERO = Codec.floatRange(0, Float.MAX_VALUE);

    public static final Codec<FlameAttack> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            POSITIVE_OR_ZERO.fieldOf("damage").forGetter(FlameAttack::damage),
            POSITIVE_OR_ZERO.fieldOf("meditation_cost").forGetter(FlameAttack::meditationCost),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("speed", 1f).forGetter(FlameAttack::speed),
            POSITIVE_OR_ZERO.optionalFieldOf("gravity", 0f).forGetter(FlameAttack::gravity),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("size", 0.4f).forGetter(FlameAttack::size),
            POSITIVE_OR_ZERO.optionalFieldOf("burst", 0f).forGetter(FlameAttack::burst),
            Codec.floatRange(0, 1).optionalFieldOf("homing", 0f).forGetter(FlameAttack::homing),
            Codec.BOOL.optionalFieldOf("piercing", false).forGetter(FlameAttack::piercing),
            POSITIVE_OR_ZERO.optionalFieldOf("knockback", 0f).forGetter(FlameAttack::knockback),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("lifetime", 60).forGetter(FlameAttack::lifetime),
            MobEffectInstance.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(FlameAttack::effects)
    ).apply(instance, FlameAttack::new));
}
