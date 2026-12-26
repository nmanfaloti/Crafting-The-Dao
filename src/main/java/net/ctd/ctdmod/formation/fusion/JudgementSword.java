package net.ctd.ctdmod.formation.fusion;

import net.minecraft.SharedConstants;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

import javax.annotation.Nullable;

/** The swords of a running {@link JudgementSwordPower}, one after the other. */
final class JudgementSword implements FusionTicker {
    private static final int SECOND = SharedConstants.TICKS_PER_SECOND;

    private final Fusion fusion;
    private final JudgementSwordPower power;
    /** When the next one can come. */
    private long nextTime;
    /** Where the sword falls or is planted, or {@code null} while there is none. */
    @Nullable
    private Vec3 place;
    private long fallTime;

    JudgementSword(Fusion fusion, JudgementSwordPower power) {
        this.fusion = fusion;
        this.power = power;
        // Not at once: merging them again and again must not give more of them
        nextTime = fusion.level().getGameTime() + (long) power.every() * SECOND;
    }

    @Override
    public void tick(ServerLevel level) {
        long time = level.getGameTime();
        if (place == null) {
            if (time >= nextTime && fusion.isLookTime(time)) {
                fusion.enemies().stream().max(Comparator.comparingDouble(LivingEntity::getHealth))
                        .ifPresent(enemy -> announce(level, enemy.position()));
            }
            return;
        }
        long planted = time - fallTime;
        if (planted == 0) {
            fall(level);
        } else if (planted >= (long) power.stay() * SECOND) {
            place = null;
        } else if (planted > 0 && planted % SECOND == 0) {
            fusion.enemiesAround(place, power.reach()).forEach(enemy -> fusion.strike(enemy, power.touch()));
        }
    }

    private void announce(ServerLevel level, Vec3 target) {
        long time = level.getGameTime();
        place = target;
        fallTime = time + (long) power.warning() * SECOND;
        nextTime = time + (long) power.every() * SECOND;
        fusion.show(level, target);
        playSound(level, SoundEvents.TRIDENT_THUNDER.value(), 0.6f, 1.4f);
    }

    private void fall(ServerLevel level) {
        for (LivingEntity enemy : fusion.enemiesAround(place, power.reach())) {
            fusion.strike(enemy, enemy.position().closerThan(place, power.blade()) ? power.damage() : power.splash());
        }
        playSound(level, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.5f, 0.7f);
        playSound(level, SoundEvents.ANVIL_LAND, 0.7f, 0.6f);
    }

    private void playSound(ServerLevel level, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, place.x, place.y, place.z, sound, SoundSource.BLOCKS, volume, pitch);
    }

    @Override
    public void stop() {
        if (place != null) {
            fusion.hide(fusion.level(), place);
        }
    }
}
