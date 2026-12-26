package net.ctd.ctdmod.formation.fusion;

import net.ctd.ctdmod.formation.FormationHealing;
import net.ctd.ctdmod.formation.effect.FormationStrike;
import net.minecraft.SharedConstants;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

import javax.annotation.Nullable;

/** The flame and the bird of a running {@link GuardianPhoenixPower}. It does nothing while there is no bird. */
final class GuardianPhoenix implements FusionTicker {
    private static final int SECOND = SharedConstants.TICKS_PER_SECOND;

    private final Fusion fusion;
    private final GuardianPhoenixPower power;
    /** The way of the bird, or {@code null} while there is none. */
    @Nullable
    private PhoenixFlight flight;
    private long since;
    /** Where it dives, or {@code null} while it does not. */
    @Nullable
    private Vec3 target;
    private long diveTime;

    GuardianPhoenix(Fusion fusion, GuardianPhoenixPower power) {
        this.fusion = fusion;
        this.power = power;
    }

    @Override
    public void onAbsorbed(ServerLevel level, Vec3 place) {
        fusion.show(level, place, GuardianPhoenixPower.ACT_HIT);
        if (flight != null) {
            return;
        }
        int flame = GuardianPhoenixPower.flameIn(fusion.data()) + 1;
        boolean full = flame >= power.hits();
        fusion.setData(GuardianPhoenixPower.withFlame(full ? 0 : flame));
        if (full) {
            flight = PhoenixFlight.over(fusion.zones(), power.height());
            since = level.getGameTime();
            fusion.show(level, fusion.middle());
            playSound(level, flight.at(0), 1.2f);
        }
    }

    @Override
    public void tick(ServerLevel level) {
        if (flight == null) {
            return;
        }
        long time = level.getGameTime();
        long age = time - since;
        if (age >= (long) power.stay() * SECOND) {
            flight = null;
            target = null;
            return;
        }
        if (target != null && time - diveTime == PhoenixFlight.IMPACT_TICK) {
            burn(level);
        }
        if (age % SECOND != 0) {
            return;
        }
        Vec3 bird = flight.at(age);
        for (ServerPlayer friend : fusion.friends()) {
            if (friend.position().subtract(bird).horizontalDistance() <= power.shade()) {
                FormationHealing.heal(friend, power.heal() * fusion.strength());
            }
        }
        if (age % ((long) power.every() * SECOND) == 0) {
            fusion.enemies().stream().min(Comparator.comparingDouble(enemy -> enemy.distanceToSqr(bird)))
                    .ifPresent(enemy -> dive(level, enemy));
        }
    }

    private void dive(ServerLevel level, LivingEntity enemy) {
        target = enemy.position();
        diveTime = level.getGameTime();
        fusion.show(level, target, GuardianPhoenixPower.ACT_DIVE);
        playSound(level, target, 1.6f);
    }

    private void burn(ServerLevel level) {
        for (LivingEntity enemy : fusion.enemiesAround(target, power.reach())) {
            fusion.strike(enemy, enemy.damageSources().source(FormationStrike.FIRE), power.damage());
            enemy.igniteForSeconds(power.burn());
        }
        level.playSound(null, target.x, target.y, target.z, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1, 0.7f);
        target = null;
    }

    private static void playSound(ServerLevel level, Vec3 place, float pitch) {
        level.playSound(null, place.x, place.y, place.z, SoundEvents.PHANTOM_SWOOP, SoundSource.BLOCKS, 1.5f, pitch);
    }

    @Override
    public void stop() {
        if (flight != null) {
            fusion.hide(fusion.level(), fusion.middle());
        }
    }
}
