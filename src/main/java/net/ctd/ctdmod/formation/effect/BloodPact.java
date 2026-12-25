package net.ctd.ctdmod.formation.effect;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationRunner;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Takes the life of the owner of a running {@link BloodSacrificeEffect}, and stops it without them. */
final class BloodPact implements FormationTicker {
    private static final int TICKS_PER_SECOND = 20;
    private static final int PARTICLES = 6;
    private static final double SPREAD = 0.3;

    private final ActiveFormation formation;
    private final BloodSacrificeEffect effect;
    /** Ticks since life was last taken. */
    private int hunger;
    private int absence;

    BloodPact(ActiveFormation formation, BloodSacrificeEffect effect) {
        this.formation = formation;
        this.effect = effect;
    }

    @Override
    public void tick(ServerLevel level) {
        ServerPlayer owner = formation.onlineOwner().filter(player -> player.isAlive() && player.level() == level
                && formation.shape().contains(player.position())).orElse(null);
        if (owner == null) {
            absence++;
            if (absence >= effect.absenceSeconds() * TICKS_PER_SECOND) {
                stop("blood_owner_away");
            }
            return;
        }
        absence = 0;
        hunger++;
        if (hunger < effect.seconds() * TICKS_PER_SECOND) {
            return;
        }
        hunger = 0;
        // Another one may already feed on them, and nothing takes the life of a player in creative
        if (owner.getAbilities().invulnerable
                || BloodSacrificeEffect.of(owner).filter(feeding -> feeding == formation).isEmpty()) {
            return;
        }
        float left = owner.getHealth() - effect.costOf(formation);
        if (left < effect.minHealth()) {
            stop("blood_too_low");
            return;
        }
        owner.setHealth(left);
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, owner.getX(), owner.getY() + 1, owner.getZ(), PARTICLES,
                SPREAD, SPREAD, SPREAD, 0);
        level.playSound(null, owner.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 0.6f, 1f);
        formation.onUsed();
    }

    private void stop(String reason) {
        formation.onlineOwner().ifPresent(owner ->
                FormationRunner.tell(owner, Component.translatable("message.ctdmod.formation." + reason)));
        formation.deactivate();
    }
}
