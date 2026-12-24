package net.ctd.ctdmod.alchemy.flame;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Held by roots: neither walks nor jumps by itself. Blows, explosions and all that throws it still move it. A player also
 * loses the keys that move them, see {@code RootedInput}: speed alone leaves some control in the air and in the water.
 */
public final class Rooted extends MobEffect {
    /** Ticks the roots hold on after the last time they are told to, and when they are told again. */
    static final int HOLD = 14;
    private static final int RENEW = 8;
    private static final ResourceLocation MODIFIER = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "effect.rooted");

    public Rooted() {
        super(MobEffectCategory.HARMFUL, 0x59D66A);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, MODIFIER, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.JUMP_STRENGTH, MODIFIER, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    /** To call at each tick as long as the roots hold. */
    static void hold(LivingEntity target) {
        MobEffectInstance held = target.getEffect(CTDMobEffects.ROOTED);
        if (held == null || held.endsWithin(RENEW)) {
            target.addEffect(new MobEffectInstance(CTDMobEffects.ROOTED, HOLD, 0, true, false, true));
        }
    }

    /** On both sides, for any creature: clients know the attributes of the others, not their effects. */
    public static boolean isHeld(LivingEntity target) {
        AttributeInstance speed = target.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.hasModifier(MODIFIER);
    }
}
