package net.ctd.ctdmod.blockentity.formation;

import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.effect.SwordArrayEffect;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The swords of a formation, and those flying at an enemy. Ticked on the client. */
public final class SwordAnimation {
    /** A sword is back this long before it can leave again. */
    private static final int REST_TICKS = 10;

    /** A sword going to an enemy, then back. */
    public static final class Flight {
        private final int target;
        private final int ticks;
        private final int returnTicks;
        private int age;
        /** Where the enemy was last seen. */
        @Nullable
        private Vec3 goal;

        private Flight(int target, int ticks, int returnTicks) {
            this.target = target;
            this.ticks = ticks;
            this.returnTicks = returnTicks;
        }

        /** Network id of the enemy. */
        public int target() {
            return target;
        }

        public boolean isGoing() {
            return age < ticks;
        }

        /** Share of the way to the enemy that is done, from 0 to 1: up, then down when it goes back. */
        public float progress(float partialTick) {
            float time = age + partialTick;
            float share = time < ticks ? time / ticks : 1 - (time - ticks) / returnTicks;
            return isGoing() ? share * share : (float) Mth.smoothstep(Mth.clamp(share, 0, 1));
        }

        @Nullable
        public Vec3 goal() {
            return goal;
        }

        public void setGoal(Vec3 position) {
            goal = position;
        }
    }

    private final Map<Integer, Flight> flights = new HashMap<>();
    private int count;
    private int returnTicks;

    void tick(FormationRunner runner) {
        if (runner.isActive()) {
            count = runner.effect() instanceof SwordArrayEffect effect ? effect.powerOf(runner).swords() : 0;
            returnTicks = SwordArrayEffect.returnTicks(runner) - REST_TICKS;
        }
        flights.values().forEach(flight -> flight.age++);
        flights.values().removeIf(flight -> flight.age >= flight.ticks + flight.returnTicks);
    }

    public void launch(int sword, int target, int ticks) {
        flights.put(sword, new Flight(target, ticks, returnTicks));
    }

    /** How many swords the formation has, or had while it closes. */
    public int count() {
        return count;
    }

    /** The flight of a sword, or {@code null} while it turns over the zone. */
    @Nullable
    public Flight flight(int sword) {
        return flights.get(sword);
    }
}
