package net.ctd.ctdmod.formation.fusion;

import net.ctd.ctdmod.formation.effect.FormationPush;
import net.ctd.ctdmod.formation.effect.FormationStrike;
import net.ctd.ctdmod.formation.effect.GravityFieldEffect;
import net.ctd.ctdmod.formation.puppet.PuppetArmy;
import net.ctd.ctdmod.formation.puppet.PuppetGiant;
import net.ctd.ctdmod.formation.puppet.StonePuppet;
import net.minecraft.SharedConstants;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Makes a giant of the puppets when a {@link ColossusPower} needs one, and has it fight. */
final class Colossus implements FusionTicker, PuppetGiant {
    private static final int SECOND = SharedConstants.TICKS_PER_SECOND;
    private static final float PUSH = 3;
    /** From the middle of its head to the Eye on it, in blocks. */
    private static final double FOREHEAD = 1.2;

    private final Fusion fusion;
    private final ColossusPower power;
    /** Those who came in while it was up: it does not let them flee. */
    private final Set<LivingEntity> hunted = new HashSet<>();
    private long lastSeen;
    private long lastRay;

    Colossus(Fusion fusion, ColossusPower power) {
        this.fusion = fusion;
        this.power = power;
    }

    @Override
    public void tick(ServerLevel level) {
        long time = level.getGameTime();
        if (!fusion.isLookTime(time)) {
            return;
        }
        fusion.ticker(PuppetArmy.class).ifPresent(army -> army.giant().ifPresentOrElse(
                giant -> lead(level, army, giant, time), () -> callIfNeeded(level, army, time)));
    }

    private void callIfNeeded(ServerLevel level, PuppetArmy army, long time) {
        hunted.clear();
        List<LivingEntity> enemies = fusion.enemies();
        if (enemies.stream().anyMatch(Colossus::isWorthy)
                && army.assemble(level, this, BlockPos.containing(fusion.middle()))) {
            hunted.addAll(enemies);
            lastSeen = time;
            lastRay = time;
        }
    }

    /** Whether it comes for someone. The puppets are enough for the others. */
    private static boolean isWorthy(LivingEntity enemy) {
        return enemy instanceof Player || GravityFieldEffect.isBoss(enemy);
    }

    private void lead(ServerLevel level, PuppetArmy army, StonePuppet giant, long time) {
        hunted.addAll(fusion.enemies());
        hunted.removeIf(enemy -> !enemy.isAlive() || enemy.level() != level || !fusion.isEnemy(enemy)
                || !enemy.closerThan(giant, power.rayRange()));
        if (hunted.stream().anyMatch(Colossus::isWorthy)) {
            lastSeen = time;
        } else if (time - lastSeen >= (long) power.calm() * SECOND) {
            army.separate();
            return;
        }
        if (giant.state() == StonePuppet.State.AWAKE && time - lastRay >= (long) power.rayEvery() * SECOND) {
            hunted.stream().filter(enemy -> !giant.isWithinMeleeAttackRange(enemy) && giant.hasLineOfSight(enemy))
                    .max(Comparator.comparingDouble(giant::distanceToSqr))
                    .ifPresent(enemy -> shoot(level, giant, enemy, time));
        }
    }

    private void shoot(ServerLevel level, StonePuppet giant, LivingEntity enemy, long time) {
        lastRay = time;
        giant.lookAt(EntityAnchorArgument.Anchor.EYES, enemy.getEyePosition());
        fusion.show(level, giant.getEyePosition().add(giant.getLookAngle().scale(FOREHEAD)), ColossusPower.ACT_AIM);
        fusion.show(level, enemy.getBoundingBox().getCenter(), ColossusPower.ACT_RAY);
        level.playSound(null, giant.blockPosition(), SoundEvents.GUARDIAN_ATTACK, SoundSource.BLOCKS, 2, 1.4f);
        fusion.strike(enemy, enemy.damageSources().source(FormationStrike.PUPPET, giant), power.rayDamage());
    }

    @Override
    public float size() {
        return power.size();
    }

    @Override
    public void strike(StonePuppet giant, LivingEntity target) {
        ServerLevel level = fusion.level();
        Vec3 place = target.position();
        fusion.show(level, place, ColossusPower.ACT_SHOCK);
        level.playSound(null, target.blockPosition(), SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.BLOCKS, 1.5f,
                0.6f);
        for (LivingEntity enemy : fusion.enemiesAround(place, power.reach())) {
            fusion.strike(enemy, enemy.damageSources().source(FormationStrike.PUPPET, giant), power.damage());
            if (!GravityFieldEffect.isBoss(enemy)) {
                FormationPush.away(enemy, giant.position(), PUSH);
            }
        }
    }

    @Override
    public void stop() {
        fusion.ticker(PuppetArmy.class).ifPresent(PuppetArmy::separate);
    }
}
