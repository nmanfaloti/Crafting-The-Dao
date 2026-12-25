package net.ctd.ctdmod.alchemy.flame;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * One blow of a flame. Everything in it follows the power of the flame.
 *
 * @param damage    in half hearts
 * @param knockback how strongly it pushes the target away
 * @param lift      speed at which it throws the target up, in blocks per tick
 * @param burning   seconds the target stays on fire
 * @param stun      ticks the target cannot do anything, unless it has just been stunned
 * @param effects   given to the target
 */
public record FlameHit(float damage, float knockback, float lift, float burning, int stun, List<MobEffectInstance> effects) {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "flame"));
    private static final Codec<Float> POSITIVE_OR_ZERO = Codec.floatRange(0, Float.MAX_VALUE);

    public static final Codec<FlameHit> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            POSITIVE_OR_ZERO.fieldOf("damage").forGetter(FlameHit::damage),
            POSITIVE_OR_ZERO.optionalFieldOf("knockback", 0f).forGetter(FlameHit::knockback),
            POSITIVE_OR_ZERO.optionalFieldOf("lift", 0f).forGetter(FlameHit::lift),
            POSITIVE_OR_ZERO.optionalFieldOf("burning", 0f).forGetter(FlameHit::burning),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("stun", 0).forGetter(FlameHit::stun),
            MobEffectInstance.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(FlameHit::effects)
    ).apply(instance, FlameHit::new));

    /**
     * @param source what carries the flame to the target
     * @param from   where the blow comes from
     * @return whether the target was hurt
     */
    public boolean strike(FlameEntity source, LivingEntity target, Vec3 from) {
        return strike(source, target, from, source.power());
    }

    /** @param power share of the blow, 0 to 1 */
    public boolean strike(FlameEntity source, LivingEntity target, Vec3 from, float power) {
        if (!target.hurt(source.damageSources().source(DAMAGE, source, source.getOwner()), damage * power)) {
            return false;
        }
        if (knockback > 0) {
            target.knockback(knockback * power, from.x - target.getX(), from.z - target.getZ());
        }
        if (lift > 0) {
            target.setDeltaMovement(target.getDeltaMovement().with(net.minecraft.core.Direction.Axis.Y, lift * power));
            target.hurtMarked = true;
        }
        if (burning > 0) {
            target.igniteForSeconds(burning * power);
        }
        Grip.stun(target, Math.round(stun * power));
        for (MobEffectInstance effect : effects) {
            target.addEffect(new MobEffectInstance(effect.getEffect(), Math.max(1, Math.round(effect.getDuration() * power)),
                    effect.getAmplifier()), source.getOwner());
        }
        return true;
    }
}
