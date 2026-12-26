package net.ctd.ctdmod.formation.fusion;

import net.ctd.ctdmod.formation.effect.GravityFieldEffect;
import net.minecraft.SharedConstants;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The enemies fooled by a {@link ThousandFacesPower}. The game of each player hides the others by itself. */
final class ThousandFaces implements FusionTicker {
    private final Fusion fusion;
    private final ThousandFacesPower power;
    private final LastingScene scene;
    /** The monsters, and which one each of them believes to be its enemy. */
    private final Map<Mob, Mob> rivals = new HashMap<>();
    /** When each double goes away, the first one first. */
    private final Deque<Long> doubles = new ArrayDeque<>();

    ThousandFaces(Fusion fusion, ThousandFacesPower power) {
        this.fusion = fusion;
        this.power = power;
        scene = new LastingScene(fusion);
    }

    @Override
    public void tick(ServerLevel level) {
        if (!fusion.isLookTime(level.getGameTime())) {
            return;
        }
        List<LivingEntity> enemies = fusion.enemies();
        if (enemies.isEmpty()) {
            release();
            return;
        }
        scene.keep(level);
        List<Mob> mobs = enemies.stream().filter(enemy -> !GravityFieldEffect.isBoss(enemy))
                .filter(Mob.class::isInstance).map(Mob.class::cast).toList();
        rivals.entrySet().removeIf(entry -> {
            boolean ends = !mobs.contains(entry.getKey()) || !mobs.contains(entry.getValue());
            if (ends) {
                calm(entry.getKey(), entry.getValue());
            }
            return ends;
        });
        for (Mob mob : mobs) {
            Mob rival = rivals.get(mob);
            if (rival == null || mob.getTarget() != rival) { // It may have lost it in the mist
                mobs.stream().filter(other -> other != mob).min(Comparator.comparingDouble(mob::distanceToSqr))
                        .ifPresent(other -> confuse(mob, other));
            }
        }
    }

    private void confuse(Mob mob, Mob rival) {
        mob.setTarget(rival);
        if (mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
            mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, rival);
        }
        rivals.put(mob, rival);
    }

    private static void calm(Mob mob, Mob rival) {
        if (mob.getTarget() == rival) {
            mob.setTarget(null);
            mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
    }

    private void release() {
        rivals.forEach(ThousandFaces::calm);
        rivals.clear();
        scene.end();
    }

    @Override
    public void onReturned(ServerLevel level, LivingEntity enemy) {
        long time = level.getGameTime();
        while (!doubles.isEmpty() && doubles.peek() <= time) {
            doubles.remove();
        }
        if (doubles.size() < power.doubles()) {
            doubles.add(time + (long) power.doubleSeconds() * SharedConstants.TICKS_PER_SECOND);
            fusion.show(level, enemy.position(), ThousandFacesPower.ACT_DOUBLE, enemy);
        }
    }

    @Override
    public void stop() {
        release();
    }
}
