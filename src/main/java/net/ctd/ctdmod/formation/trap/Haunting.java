package net.ctd.ctdmod.formation.trap;

import java.util.ArrayList;
import java.util.List;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.rune.effect.BurnDestroyerEffect;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** The monsters a player believes to see in a {@link Mist}. */
final class Haunting {
    private static final int TICKS_PER_SECOND = 20;
    /** Ticks between two tries to make one appear, when there was no room. */
    private static final int RETRY_TICKS = 10;

    private final ActiveFormation formation;
    private final MistEffect effect;
    private final ServerPlayer victim;
    private final List<FakeMonster> monsters = new ArrayList<>();
    /** When another one can appear. */
    private long nextTime;

    Haunting(ActiveFormation formation, MistEffect effect, ServerPlayer victim) {
        this.formation = formation;
        this.effect = effect;
        this.victim = victim;
    }

    void tick(ServerLevel level, int count, float sight) {
        long time = level.getGameTime();
        for (FakeMonster monster : List.copyOf(monsters)) {
            monster.tick(level);
            if (monster.isDestroyed()) {
                onDestroyed(time);
            }
            if (monster.isDestroyed() || monster.isLost(sight)) {
                monster.vanish(level);
                monsters.remove(monster);
            }
        }
        if (monsters.size() < count && time >= nextTime) {
            FakeMonster.appear(level, victim, sight).ifPresentOrElse(monsters::add,
                    () -> nextTime = time + RETRY_TICKS);
        }
    }

    private void onDestroyed(long time) {
        nextTime = time + (long) effect.returnSeconds() * TICKS_PER_SECOND;
        formation.runes().effects(BurnDestroyerEffect.class)
                .forEach(applied -> victim.igniteForSeconds(applied.effect().seconds() * applied.strength()));
    }

    void stop() {
        monsters.forEach(monster -> monster.vanish(victim.serverLevel()));
        monsters.clear();
    }
}
