package net.ctd.ctdmod.formation.effect;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.formation.rune.effect.HurtWetEffect;
import net.ctd.ctdmod.formation.rune.effect.StrikeEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;

/** A hit of a formation on an enemy, with what its runes add to it. */
public final class FormationStrike {
    public static final ResourceKey<DamageType> SWORD = type("formation_sword");
    public static final ResourceKey<DamageType> THUNDER = type("formation_thunder");
    public static final ResourceKey<DamageType> FIRE = type("formation_fire");
    /** Damage given little by little by a zone. */
    public static final ResourceKey<DamageType> PRESSURE = type("formation_pressure");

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
        float wet = 1 + HurtWetEffect.bonusOn(formation, target);
        float before = target.getHealth() + target.getAbsorptionAmount();
        if (!target.hurt(target.damageSources().source(type), damageOf(formation, normalDamage) * wet)) {
            return;
        }
        float dealt = Math.max(0, before - target.getHealth() - target.getAbsorptionAmount());
        formation.runes().effects(StrikeEffect.class).forEach(applied -> applied.effect()
                .onStrike(formation, target, dealt, applied.strength() * formation.efficiency()));
        formation.onUsed();
    }
}
