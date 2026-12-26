package net.ctd.ctdmod.formation.fusion;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.effect.FormationStrike;
import net.ctd.ctdmod.formation.effect.GravityFieldEffect;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The wall of a running {@link SwordStormPower}. It is only there while an enemy is inside. */
final class SwordStorm implements FusionTicker {
    /** Ticks between two looks for enemies, while it stands. */
    private static final int LOOK_INTERVAL = 10;
    /** Who moves more than this in a tick did not walk. */
    private static final double LONGEST_STEP = 4;
    /** Ticks before it hurts the same enemy again. */
    private static final int HURT_INTERVAL = 20;
    private static final double PUSH_SPEED = 0.35;

    private final Fusion fusion;
    private final SwordStormPower power;
    /** The enemies it keeps, with their last place inside. */
    private final Map<LivingEntity, Vec3> kept = new HashMap<>();
    private final LastingScene scene;

    SwordStorm(Fusion fusion, SwordStormPower power) {
        this.fusion = fusion;
        this.power = power;
        scene = new LastingScene(fusion);
    }

    @Override
    public void tick(ServerLevel level) {
        long time = level.getGameTime();
        if (kept.isEmpty()) {
            if (fusion.isLookTime(time)) {
                look();
                if (!kept.isEmpty()) {
                    scene.keep(level);
                }
            }
            return;
        }
        if (time % LOOK_INTERVAL == 0) {
            look();
        }
        kept.entrySet().removeIf(entry -> !keep(level, entry));
        if (kept.isEmpty()) {
            scene.end();
        } else {
            scene.keep(level);
        }
    }

    private void look() {
        List<LivingEntity> enemies = fusion.enemies();
        enemies.forEach(enemy -> kept.putIfAbsent(enemy, enemy.position()));
        kept.keySet().removeIf(enemy -> !fusion.isEnemy(enemy));
    }

    /** Brings an enemy back if they went through it. Returns whether they are still inside. */
    private boolean keep(ServerLevel level, Map.Entry<LivingEntity, Vec3> entry) {
        LivingEntity enemy = entry.getKey();
        Vec3 place = enemy.position();
        if (enemy.isRemoved() || enemy.level() != level) {
            return false;
        }
        if (fusion.covers(place)) {
            entry.setValue(place);
            return true;
        }
        Vec3 last = entry.getValue();
        double up = place.y - fusion.middle().y;
        if (up < -1 || up > power.height() || !place.closerThan(last, LONGEST_STEP)
                || enemy.hasData(CTDAttachments.CONFINEMENT)
                || SwordWall.of(fusion.first(), fusion.second(), fusion.zones(), power).isOpenAt(place)) {
            return false;
        }
        if (Cooldowns.start(enemy, "sword_storm", HURT_INTERVAL)) {
            fusion.strike(enemy, enemy.damageSources().source(FormationStrike.SWORD), power.damage());
            level.playSound(null, place.x, place.y, place.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.BLOCKS, 1,
                    1.4f);
        }
        if (GravityFieldEffect.isBoss(enemy) || !enemy.isAlive()) {
            return false;
        }
        bringBack(enemy, last);
        return true;
    }

    private void bringBack(LivingEntity enemy, Vec3 last) {
        FormationShape zone = fusion.first().shape().contains(last) ? fusion.first().shape()
                : fusion.second().shape();
        Vec3 inward = MergedZones.centerOf(zone).subtract(last).multiply(1, 0, 1).normalize();
        enemy.stopRiding();
        enemy.teleportTo(last.x, last.y, last.z);
        enemy.setDeltaMovement(inward.scale(PUSH_SPEED));
        enemy.hurtMarked = true;
    }

    @Override
    public void stop() {
        scene.end();
    }
}
