package net.ctd.ctdmod.alchemy.flame;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.CombatQi;
import net.ctd.ctdmod.combat.Fighter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/**
 * What a flame adds to a weapon it burns on, {@code "temper"} in its JSON. The damage never changes.
 *
 * @param pressure how much more a blow weighs on a posture: 0.3 for 30 % more
 * @param qiBurn   Qi that goes up in smoke in whoever is hurt, as a share of all they can hold
 * @param posture  what who strikes finds back of their own posture
 * @param effects  given to whoever is hurt
 */
public record FlameTemper(float pressure, float qiBurn, float posture, List<MobEffectInstance> effects) {
    public static final FlameTemper PLAIN = new FlameTemper(0.3f, 0, 0, List.of());

    public static final Codec<FlameTemper> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.floatRange(0, 10).optionalFieldOf("pressure", PLAIN.pressure).forGetter(FlameTemper::pressure),
            Codec.floatRange(0, 1).optionalFieldOf("qi_burn", 0f).forGetter(FlameTemper::qiBurn),
            Codec.floatRange(0, 100).optionalFieldOf("posture", 0f).forGetter(FlameTemper::posture),
            MobEffectInstance.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(FlameTemper::effects)
    ).apply(instance, FlameTemper::new));

    /** @param power share of the flame, 0 to 1 */
    public void touch(LivingEntity striker, LivingEntity target, float power) {
        if (qiBurn > 0) {
            CombatQi.spend(target, qiBurn * power);
        }
        if (posture > 0 && Fighter.of(striker) != null) {
            Fighter.of(striker).posture().regain(posture * power);
        }
        for (MobEffectInstance effect : effects) {
            target.addEffect(new MobEffectInstance(effect.getEffect(), Math.max(1, Math.round(effect.getDuration() * power)), effect.getAmplifier()), striker);
        }
    }
}
