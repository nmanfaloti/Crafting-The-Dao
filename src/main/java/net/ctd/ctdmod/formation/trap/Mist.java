package net.ctd.ctdmod.formation.trap;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.network.MistPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.neoforged.neoforge.network.PacketDistributor;

/** The enemies caught in a running {@link MistEffect}. */
final class Mist implements FormationTicker {
    /** Ticks between two looks at the zone. */
    private static final int CHECK_INTERVAL = 5;
    /** The effects are given again when they are about to end. */
    private static final int RENEWAL_TICKS = 10;
    /** How long the mist lasts after an enemy left the zone. */
    private static final int EFFECT_TICKS = 20;

    private final ActiveFormation formation;
    private final MistEffect effect;
    private final Set<LivingEntity> caught = new HashSet<>();
    private final Map<ServerPlayer, Haunting> hauntings = new HashMap<>();

    Mist(ActiveFormation formation, MistEffect effect) {
        this.formation = formation;
        this.effect = effect;
    }

    @Override
    public void tick(ServerLevel level) {
        if (level.getGameTime() % CHECK_INTERVAL == 0) {
            look(level);
        }
        hauntings.values().forEach(haunting -> haunting.tick(level, effect.monstersOf(formation),
                effect.sightOf(formation)));
    }

    private void look(ServerLevel level) {
        List<LivingEntity> enemies = FormationFriends.enemiesIn(formation).stream()
                .filter(enemy -> MistEffect.around(enemy).filter(mist -> mist == formation).isPresent()).toList();
        caught.retainAll(enemies);
        hauntings.entrySet().removeIf(entry -> {
            boolean left = !caught.contains(entry.getKey());
            if (left) {
                entry.getValue().stop();
            }
            return left;
        });
        if (enemies.isEmpty()) {
            return;
        }
        boolean renew = level.getGameTime() % RENEWAL_TICKS == 0;
        for (LivingEntity enemy : enemies) {
            boolean justCaught = caught.add(enemy);
            if (enemy instanceof Mob mob) {
                blind(mob, justCaught);
            } else if (enemy instanceof ServerPlayer player) {
                hauntings.computeIfAbsent(player, victim -> new Haunting(formation, effect, victim));
                if (renew || justCaught) {
                    PacketDistributor.sendToPlayer(player, new MistPayload(effect.sightOf(formation), EFFECT_TICKS));
                }
            }
            float slowness = formation.runes().change(RuneValues.SLOWNESS, 0, formation.efficiency());
            if (renew && slowness > 0) {
                CTDMobEffects.give(enemy, CTDMobEffects.SLOWED, slowness, EFFECT_TICKS);
            }
        }
        formation.onUsed();
    }

    /** A monster loses its target when it is caught, then each time it cannot see it any more. */
    private void blind(Mob mob, boolean justCaught) {
        LivingEntity target = mob.getTarget();
        if (target != null && (justCaught || !mob.position().closerThan(target.position(),
                effect.sightOf(formation)))) {
            mob.setTarget(null);
            mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
            mob.getNavigation().stop();
        }
    }

    @Override
    public void stop() {
        hauntings.forEach((player, haunting) -> {
            haunting.stop();
            PacketDistributor.sendToPlayer(player, new MistPayload(0, 0));
        });
        hauntings.clear();
    }
}
