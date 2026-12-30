package net.ctd.ctdmod.season.beast;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** The deep water of winter: more life, the breath of a tortoise, legs made to swim, and no cold. */
public class BlackBlessing extends MobEffect {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "effect.black_blessing");

    public BlackBlessing() {
        super(MobEffectCategory.BENEFICIAL, 0x2C5E7A);
        addAttributeModifier(Attributes.MAX_HEALTH, ID, 10, Operation.ADD_VALUE);
        addAttributeModifier(Attributes.OXYGEN_BONUS, ID, 20, Operation.ADD_VALUE);
        addAttributeModifier(Attributes.WATER_MOVEMENT_EFFICIENCY, ID, 1, Operation.ADD_VALUE);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity body, int amplifier) {
        body.setTicksFrozen(0);
        return true;
    }
}
