package net.ctd.ctdmod.season.beast;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** The steel of autumn: a hide as hard as armour, that nothing pushes back, and quicker blows. */
public class WhiteBlessing extends MobEffect {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "effect.white_blessing");

    public WhiteBlessing() {
        super(MobEffectCategory.BENEFICIAL, 0xD6E0EA);
        addAttributeModifier(Attributes.ARMOR, ID, 8, Operation.ADD_VALUE);
        addAttributeModifier(Attributes.ARMOR_TOUGHNESS, ID, 4, Operation.ADD_VALUE);
        addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, ID, 0.6, Operation.ADD_VALUE);
        addAttributeModifier(Attributes.ATTACK_SPEED, ID, 0.2, Operation.ADD_MULTIPLIED_BASE);
    }
}
