package net.ctd.ctdmod.alchemy.flame;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.Cooldowns;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Holds a creature: it neither walks nor jumps by itself. Blows, explosions and all that throws it still move it. A player
 * also loses the keys that move them, see {@code HeldInput}: speed alone leaves some control in the air and in the water.
 */
public final class Grip extends MobEffect {
    /** Ticks a grip holds on after the last time it is told to, and when it is told again. */
    static final int HOLD = 14;
    private static final int RENEW = 8;
    /** Ticks after a stun during which another blow does not stun again: nobody must be stunned without end. */
    private static final int WAIT = 30;
    private static final String STUN = "flame_stun";

    private final ResourceLocation modifier;

    public Grip(String name, int color) {
        super(MobEffectCategory.HARMFUL, color);
        modifier = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "effect." + name);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, modifier, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.JUMP_STRENGTH, modifier, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    /** On both sides, for any creature: clients know the attributes of the others, not their effects. */
    public boolean holds(LivingEntity target) {
        AttributeInstance speed = target.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.hasModifier(modifier);
    }

    public static boolean isHeld(LivingEntity target) {
        return CTDMobEffects.ROOTED.get().holds(target) || isStunned(target);
    }

    /** Whether it cannot do anything at all, see {@link StunHandler}. */
    public static boolean isStunned(LivingEntity target) {
        return CTDMobEffects.STUNNED.get().holds(target);
    }

    /** To call at each tick as long as something holds the target. */
    static void hold(LivingEntity target, Holder<MobEffect> grip) {
        MobEffectInstance held = target.getEffect(grip);
        if (held == null || held.endsWithin(RENEW)) {
            give(target, grip, HOLD);
        }
    }

    /** Stuns the target for a moment, unless it has just been. */
    static void stun(LivingEntity target, int ticks) {
        if (ticks > 0 && Cooldowns.start(target, STUN, ticks + WAIT)) {
            give(target, CTDMobEffects.STUNNED, ticks);
        }
    }

    private static void give(LivingEntity target, Holder<MobEffect> grip, int ticks) {
        target.addEffect(new MobEffectInstance(grip, ticks, 0, true, false, true));
    }
}
