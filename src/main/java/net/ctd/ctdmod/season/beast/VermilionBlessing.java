package net.ctd.ctdmod.season.beast;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** The fire of summer: fire does nothing to who carries it, and their blows are stronger and set aflame. */
@EventBusSubscriber(modid = CTDMod.MODID)
public class VermilionBlessing extends MobEffect {
    private static final int DAMAGE = 3;
    private static final int BURNS = 4;

    public VermilionBlessing() {
        super(MobEffectCategory.BENEFICIAL, 0xF05A28);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "effect.vermilion_blessing"), DAMAGE, AttributeModifier.Operation.ADD_VALUE);
    }

    @SubscribeEvent
    static void onHurt(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypeTags.IS_FIRE) && event.getEntity().hasEffect(CTDMobEffects.VERMILION_BLESSING)) {
            event.getEntity().clearFire();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onBlow(LivingDamageEvent.Post event) {
        if (event.getSource().getDirectEntity() instanceof LivingEntity striker && striker.hasEffect(CTDMobEffects.VERMILION_BLESSING)) {
            event.getEntity().igniteForSeconds(BURNS);
        }
    }
}
