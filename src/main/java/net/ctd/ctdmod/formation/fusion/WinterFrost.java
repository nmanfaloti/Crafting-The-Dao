package net.ctd.ctdmod.formation.fusion;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.effect.FormationStun;
import net.ctd.ctdmod.formation.effect.GravityFieldEffect;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Winter: the enemies become slower and slower, until they are frozen for a moment. Bosses do not feel it. */
final class WinterFrost implements FusionTicker {
    /** Share of their speed lost just before they freeze. */
    private static final float SLOWEST = 0.7f;
    /** A little more than the time between two looks. */
    private static final int SLOW_TICKS = 30;

    private final Fusion fusion;
    private final FourSeasonsPower power;
    /** Seconds each enemy spent in the cold. Negative while it is frozen. */
    private final Map<LivingEntity, Integer> chills = new HashMap<>();

    WinterFrost(Fusion fusion, FourSeasonsPower power) {
        this.fusion = fusion;
        this.power = power;
    }

    @Override
    public void tick(ServerLevel level) {
        if (!fusion.isLookTime(level.getGameTime())) {
            return;
        }
        List<LivingEntity> enemies = fusion.enemies();
        chills.keySet().retainAll(enemies);
        for (LivingEntity enemy : enemies) {
            if (!GravityFieldEffect.isBoss(enemy)) {
                chills.put(enemy, chill(level, enemy, chills.getOrDefault(enemy, 0) + 1));
            }
        }
    }

    private int chill(ServerLevel level, LivingEntity enemy, int seconds) {
        if (seconds >= power.freezeSeconds()
                && FormationStun.hold(enemy, power.frozenSeconds(), ParticleTypes.SNOWFLAKE)) {
            fusion.show(level, enemy.position(), FourSeasonsPower.ACT_FROZEN, enemy);
            level.playSound(null, enemy.blockPosition(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.BLOCKS, 1, 0.8f);
            fusion.first().onUsed();
            return -power.frozenSeconds();
        }
        int felt = Math.min(seconds, power.freezeSeconds());
        if (felt > 0) {
            CTDMobEffects.give(enemy, CTDMobEffects.SLOWED, SLOWEST * felt / power.freezeSeconds(), SLOW_TICKS);
        }
        return seconds;
    }
}
