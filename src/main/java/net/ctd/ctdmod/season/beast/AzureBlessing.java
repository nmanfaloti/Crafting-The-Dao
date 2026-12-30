package net.ctd.ctdmod.season.beast;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** The breath of spring: more life, and wounds that close by themselves. */
public class AzureBlessing extends MobEffect {
    private static final int HEARTS = 4;
    private static final int PERIOD = 60;

    public AzureBlessing() {
        super(MobEffectCategory.BENEFICIAL, 0x34B8C4);
        addAttributeModifier(Attributes.MAX_HEALTH, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "effect.azure_blessing"), 2 * HEARTS, AttributeModifier.Operation.ADD_VALUE);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % PERIOD == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity body, int amplifier) {
        body.heal(1);
        return true;
    }
}
