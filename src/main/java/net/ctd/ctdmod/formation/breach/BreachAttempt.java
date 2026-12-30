package net.ctd.ctdmod.formation.breach;

import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationKnowledge;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.QiPrice;
import net.ctd.ctdmod.minigame.MiniGameEndReason;
import net.ctd.ctdmod.minigame.MiniGameHost;
import net.ctd.ctdmod.minigame.MiniGameSession;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * A player playing the {@link BreachGame} on a corner of a formation, and what its end does.
 *
 * @param damage of a failure
 */
record BreachAttempt(FormationRunner formation, BlockPos corner, ServerPlayer enemy, BreachRules rules, float damage)
        implements MiniGameHost {
    private static final int PULSE_TICKS = BreachGame.BEAT_TICKS;

    @Override
    public boolean canContinue(ServerPlayer player) {
        if (!isPossible() || player.level() != formation.level()
                || !player.position().closerThan(Vec3.atBottomCenterOf(corner), rules.reach())) {
            return false;
        }
        pulse();
        return true;
    }

    /** Whether the formation still runs with this corner, and is still against the player. */
    private boolean isPossible() {
        return formation.isActive() && FormationFriends.isEnemyEvenDead(formation, enemy)
                && formation.level().isLoaded(corner)
                && FormationCenter.runnerAt(formation.level(), formation.core()).filter(formation::equals).isPresent()
                && formation.support().isCorner(formation.level().getBlockState(corner));
    }

    /** The corner beats as long as someone plays on it. */
    private void pulse() {
        if (formation.level().getGameTime() % PULSE_TICKS == 0) {
            Vec3 center = Vec3.atBottomCenterOf(corner);
            ((ServerLevel) formation.level()).sendParticles(ParticleTypes.END_ROD, center.x, center.y + 0.3, center.z,
                    12, 0.25, 0.2, 0.25, 0.04);
        }
    }

    @Override
    public void onMiniGameEnd(MiniGameSession session, MiniGameEndReason reason) {
        // The server stops when players are still in it
        boolean cancelled = reason == MiniGameEndReason.ABORTED && !session.players().isEmpty() || !isPossible();
        if (cancelled) {
            FormationBreach.tell(enemy, "cancelled");
            return;
        }
        formation.eye().move(formation.shape(), enemy.getRandom());
        if (reason == MiniGameEndReason.COMPLETED) {
            formation.breach(rules.breachedTicks(), enemy);
            FormationBreach.tell(enemy, "success", formation.displayName(), rules.breachedSeconds());
            FormationKnowledge.learn(enemy, formation.planKey());
        } else {
            strikeBack();
        }
    }

    private void strikeBack() {
        QiPrice.fixed(enemy, rules.failureQi()).pay();
        enemy.hurt(enemy.damageSources().magic(), damage);
        formation.level().playSound(null, corner, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, 0.6f, 1.5f);
        FormationBreach.tell(enemy, "failure");
    }
}
