package net.ctd.ctdmod.formation.extermination;

import java.util.EnumMap;
import java.util.Map;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.FormationStrike;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** The swords of a running {@link ExterminationEffect}. */
final class Extermination implements FormationTicker {
    /** Ticks between two looks at the swords and at the zone. */
    private static final int CHECK_INTERVAL = 10;
    /** How long an enemy stays slowed after leaving the zone. */
    private static final int SLOWED_TICKS = 20;

    private final ActiveFormation formation;
    private final ExterminationEffect effect;
    private final Map<SwordGate, GateSword> swords = new EnumMap<>(SwordGate.class);

    Extermination(ActiveFormation formation, ExterminationEffect effect) {
        this.formation = formation;
        this.effect = effect;
    }

    @Override
    public void tick(ServerLevel level) {
        long time = level.getGameTime();
        if (time % CHECK_INTERVAL != 0) {
            return;
        }
        SwordGate.ALL.forEach(gate -> refresh(level, gate));
        boolean strikes = time % ((long) effect.damageSeconds() * ExterminationEffect.TICKS_PER_SECOND) == 0;
        for (LivingEntity enemy : FormationFriends.enemiesIn(formation)) {
            if (isUnder(enemy, SwordGate.TRAPPING)) {
                CTDMobEffects.give(enemy, CTDMobEffects.SLOWED, effect.slownessOf(formation), SLOWED_TICKS);
            }
            if (strikes && isUnder(enemy, SwordGate.SLAYING)) {
                FormationStrike.hit(formation, enemy, FormationStrike.SWORD, effect.damage());
            }
        }
    }

    private boolean isUnder(LivingEntity enemy, SwordGate gate) {
        return ExterminationEffect.over(enemy, gate).filter(over -> over == formation).isPresent();
    }

    /** Puts the sword in the world if it stands, or takes it away. It may also have gone with its chunk. */
    private void refresh(ServerLevel level, SwordGate gate) {
        GateSword sword = swords.get(gate);
        boolean standing = gate.stateOf(formation).isStanding(level.getGameTime());
        if (sword != null && (!standing || sword.isRemoved())) {
            sword.discard();
            swords.remove(gate);
            sword = null;
        }
        BlockPos place = gate.placeIn(formation.shape());
        if (standing && sword == null && level.isLoaded(place)) {
            sword = new GateSword(level, formation, gate, place);
            if (level.addFreshEntity(sword)) {
                swords.put(gate, sword);
            }
        }
    }

    /** An enemy hits a sword. */
    static void damage(ActiveFormation formation, SwordGate gate, GateSword sword, float amount) {
        ServerLevel level = (ServerLevel) formation.level();
        long time = level.getGameTime();
        SwordState state = gate.stateOf(formation);
        if (!(formation.formation().effect() instanceof ExterminationEffect effect) || !state.isStanding(time)) {
            return;
        }
        float damage = state.damage() + amount;
        boolean falls = damage >= effect.swordHealthOf(formation);
        (falls ? new SwordState(0, time, time + effect.returnTicks(formation))
                : new SwordState(damage, state.fellAt(), state.returnAt())).saveTo(formation, gate);
        level.sendParticles(falls ? ParticleTypes.EXPLOSION : ParticleTypes.CRIT, sword.getX(), sword.getY(0.5),
                sword.getZ(), falls ? 3 : 8, 0.3, GateSword.LENGTH / 4, 0.3, 0.1);
        level.playSound(null, sword.getX(), sword.getY(), sword.getZ(),
                falls ? SoundEvents.ANVIL_DESTROY : SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.6f, 1.6f);
        if (falls) {
            sword.discard();
        }
    }

    @Override
    public void stop() {
        swords.values().forEach(GateSword::discard);
        swords.clear();
    }
}
