package net.ctd.ctdmod.formation;

import net.ctd.ctdmod.formation.effect.BloodSacrificeEffect;
import net.minecraft.world.entity.LivingEntity;

/** Healing given by the formations, which all go through here. */
public final class FormationHealing {
    private FormationHealing() {
    }

    /** Whether formations can heal it. The Blood Sacrifice lets no other formation heal its owner. */
    public static boolean canHeal(LivingEntity entity) {
        return BloodSacrificeEffect.of(entity).isEmpty();
    }

    public static void heal(LivingEntity entity, float health) {
        if (canHeal(entity)) {
            entity.heal(health);
        }
    }
}
