package net.ctd.ctdmod.formation.fusion;

import net.ctd.ctdmod.formation.effect.FormationStrike;
import net.minecraft.SharedConstants;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The warriors of a running {@link BloodArmyPower}. */
final class BloodArmy implements FusionTicker {
    private final Fusion fusion;
    private final BloodArmyPower power;
    private final List<BloodWarrior> warriors = new ArrayList<>();

    BloodArmy(Fusion fusion, BloodArmyPower power) {
        this.fusion = fusion;
        this.power = power;
    }

    @Override
    public void onPrisonerDeath(ServerLevel level, LivingEntity dead) {
        warriors.removeIf(BloodWarrior::isGone);
        if (warriors.size() >= power.warriors()) {
            return;
        }
        BloodWarrior warrior = new BloodWarrior(level, this, dead, dead.getMaxHealth() * power.healthShare(),
                (long) power.seconds() * SharedConstants.TICKS_PER_SECOND);
        level.addFreshEntity(warrior);
        warriors.add(warrior);
        fusion.show(level, dead.position(), BloodArmyPower.ACT_RISE);
        level.playSound(null, dead.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.BLOCKS, 0.7f, 1.6f);
    }

    /** Gives each warrior the enemy closest to it. */
    @Override
    public void tick(ServerLevel level) {
        if (warriors.isEmpty() || !fusion.isLookTime(level.getGameTime())) {
            return;
        }
        warriors.removeIf(BloodWarrior::isGone);
        List<LivingEntity> enemies = fusion.enemies();
        for (BloodWarrior warrior : warriors) {
            warrior.setTarget(enemies.stream().min(Comparator.comparingDouble(warrior::distanceToSqr)).orElse(null));
        }
    }

    boolean isEnemy(LivingEntity entity) {
        return fusion.isEnemy(entity);
    }

    /** Where the warriors stay when they have no enemy. */
    Vec3 home() {
        return fusion.middle();
    }

    void strike(BloodWarrior warrior, LivingEntity enemy) {
        fusion.strike(enemy, enemy.damageSources().source(FormationStrike.PUPPET, warrior), power.damage());
    }

    @Override
    public void stop() {
        warriors.forEach(BloodWarrior::leave);
        warriors.clear();
    }
}
