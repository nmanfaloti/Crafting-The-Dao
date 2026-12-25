package net.ctd.ctdmod.formation.effect;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.HurtWetEffect;
import net.ctd.ctdmod.formation.rune.effect.StrikeEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** A hit of a formation on an enemy, with what its runes add to it. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class FormationStrike {
    public static final ResourceKey<DamageType> SWORD = type("formation_sword");
    public static final ResourceKey<DamageType> PUPPET = type("formation_puppet");
    public static final ResourceKey<DamageType> THUNDER = type("formation_thunder");
    public static final ResourceKey<DamageType> FIRE = type("formation_fire");
    /** A hit that comes again: its armour was already counted. */
    public static final ResourceKey<DamageType> ECHO = type("formation_echo");
    /** Damage given little by little by a zone. */
    public static final ResourceKey<DamageType> PRESSURE = type("formation_pressure");

    /** Share of the armour ignored by the hit being given. */
    private static float piercing;

    private FormationStrike() {
    }

    private static ResourceKey<DamageType> type(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name));
    }

    /** Damage of a hit with the runes and the {@link net.ctd.ctdmod.formation.MentalLink}. */
    public static float damageOf(ActiveFormation formation, float normal) {
        return runeDamageOf(formation, normal * formation.runes().change(RuneValues.STRIKE_DAMAGE, 1, 1));
    }

    /** Damage given by a rune, with the {@link net.ctd.ctdmod.formation.MentalLink} and the protection it has. */
    public static float runeDamageOf(ActiveFormation formation, float normal) {
        return formation.protectedValue(RuneValues.LINKED_DAMAGE, 1) * normal * formation.efficiency();
    }

    /** Hits an enemy. The runes only act if it was hurt. */
    public static void hit(ActiveFormation formation, LivingEntity target, ResourceKey<DamageType> type,
            float normalDamage) {
        hit(formation, target, target.damageSources().source(type), normalDamage);
    }

    /** The same, for a hit given by someone. */
    public static void hit(ActiveFormation formation, LivingEntity target, DamageSource source, float normalDamage) {
        float wet = 1 + HurtWetEffect.bonusOn(formation, target);
        float before = target.getHealth() + target.getAbsorptionAmount();
        float efficiency = formation.efficiency();
        piercing = formation.runes().change(RuneValues.STRIKE_PIERCING, 0, efficiency);
        boolean isHurt = target.hurt(source, damageOf(formation, normalDamage) * wet);
        piercing = 0;
        if (!isHurt) {
            return;
        }
        float dealt = Math.max(0, before - target.getHealth() - target.getAbsorptionAmount());
        formation.runes().effects(StrikeEffect.class).forEach(applied -> applied.effect()
                .onStrike(formation, target, dealt, applied.strength() * efficiency));
        formation.onUsed();
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        float ignored = piercing;
        piercing = 0; // Not for the damage the target gives back
        if (ignored > 0) {
            event.addReductionModifier(DamageContainer.Reduction.ARMOR,
                    (container, reduction) -> reduction * (1 - ignored));
        }
    }
}
