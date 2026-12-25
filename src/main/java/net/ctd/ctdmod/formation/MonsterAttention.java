package net.ctd.ctdmod.formation;

import java.util.function.Predicate;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;

/** Makes the monsters forget someone. */
public final class MonsterAttention {
    /** Monsters farther than this do not notice anyone. */
    private static final double DISTANCE = 48;

    private MonsterAttention() {
    }

    /** Those that chase a player stop, if they are among the given ones. */
    public static void loseSightOf(LivingEntity hidden, Predicate<Mob> filter) {
        for (Mob monster : hidden.level().getEntitiesOfClass(Mob.class, hidden.getBoundingBox().inflate(DISTANCE),
                mob -> mob.getTarget() == hidden && filter.test(mob))) {
            forgetTarget(monster);
        }
    }

    /** A monster stops chasing its target if it is farther than what the monster sees. */
    public static void loseSightBeyond(Mob monster, float sight) {
        LivingEntity target = monster.getTarget();
        if (target != null && !monster.position().closerThan(target.position(), sight)) {
            forgetTarget(monster);
            monster.getNavigation().stop();
        }
    }

    private static void forgetTarget(Mob monster) {
        monster.setTarget(null);
        monster.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
    }
}
