package net.ctd.ctdmod.formation.effect;

import java.util.List;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

/** The enemies held by a running {@link GravityFieldEffect}. */
final class GravityField implements FormationTicker {
    /** Ticks between two looks at the zone. */
    private static final int CHECK_INTERVAL = 5;
    /** How long the weight lasts after an enemy left the zone. */
    private static final int EFFECT_TICKS = 20;
    /** The effects are given again when they are about to end. */
    private static final int RENEWAL_TICKS = 10;

    private final ActiveFormation formation;
    private final GravityFieldEffect effect;
    /** The enemies that may fly. */
    private List<LivingEntity> flying = List.of();
    private final Grounding grounding = new Grounding();

    GravityField(ActiveFormation formation, GravityFieldEffect effect) {
        this.formation = formation;
        this.effect = effect;
    }

    @Override
    public void tick(ServerLevel level) {
        GravityFieldEffect.Power power = effect.powerOf(formation);
        if (level.getGameTime() % CHECK_INTERVAL == 0) {
            List<LivingEntity> enemies = FormationFriends.enemiesIn(formation);
            flying = enemies.stream().filter(Grounding::canFly).toList();
            if (level.getGameTime() % RENEWAL_TICKS == 0 && !enemies.isEmpty()) {
                weighDown(enemies, power);
            }
            if (!enemies.isEmpty()) {
                formation.onUsed();
            }
        }
        if (power.grounds()) {
            grounding.tick(flying);
        }
    }

    private void weighDown(List<LivingEntity> enemies, GravityFieldEffect.Power power) {
        float efficiency = formation.efficiency();
        int ticks = EFFECT_TICKS + CTDMobEffects.ticks(formation.runes().change(RuneValues.LINGER, 0, efficiency));
        float slowness = formation.runes().change(RuneValues.SLOWNESS, power.slowness(), 1);
        for (LivingEntity enemy : enemies) {
            float share = efficiency * GravityFieldEffect.weaknessOf(enemy);
            CTDMobEffects.give(enemy, CTDMobEffects.SLOWED, slowness * share, ticks);
            CTDMobEffects.give(enemy, CTDMobEffects.WEIGHED_DOWN, power.jumpWeakness() * share, ticks);
        }
    }
}
