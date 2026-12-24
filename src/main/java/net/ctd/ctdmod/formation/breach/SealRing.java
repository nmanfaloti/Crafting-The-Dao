package net.ctd.ctdmod.formation.breach;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.SharedConstants;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** A ring of the seal: it turns, changes direction without a warning, and has one true opening among false ones. */
final class SealRing {
    private static final float MIN_TURNS_PER_SECOND = 0.05f;
    private static final float MAX_TURNS_PER_SECOND = 0.13f;
    /** The glow of a false opening is late by at least this share of a beat, and at most by the rest. */
    private static final float MIN_LATE = 0.35f;

    private final RandomSource random;
    private final float turnTicks;
    private final Orbit orbit;
    private final List<SealView.Opening> openings;
    private int ticksToTurn;

    SealRing(RandomSource random, BreachDifficulty difficulty) {
        this.random = random;
        turnTicks = difficulty.turnSeconds() * SharedConstants.TICKS_PER_SECOND;
        orbit = new Orbit(random.nextFloat(), random.nextBoolean() ? randomSpeed() : -randomSpeed());
        openings = placeOpenings(random, difficulty.decoys() + 1, difficulty.opening());
        waitForTurn();
    }

    private static List<SealView.Opening> placeOpenings(RandomSource random, int count, float width) {
        float free = 1f / count - width;
        int trueOne = random.nextInt(count);
        List<SealView.Opening> placed = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            float late = i == trueOne ? 0 : Mth.lerp(random.nextFloat(), MIN_LATE, 1 - MIN_LATE);
            placed.add(new SealView.Opening((i + 0.5f) / count + free * (random.nextFloat() - 0.5f), late));
        }
        return List.copyOf(placed);
    }

    private float randomSpeed() {
        return Mth.lerp(random.nextFloat(), MIN_TURNS_PER_SECOND, MAX_TURNS_PER_SECOND)
                / SharedConstants.TICKS_PER_SECOND;
    }

    private void waitForTurn() {
        ticksToTurn = Math.round(turnTicks * (1 + random.nextFloat()));
    }

    void tick() {
        if (--ticksToTurn <= 0) {
            orbit.turnAt(-Math.signum(orbit.speed()) * randomSpeed());
            waitForTurn();
        }
        orbit.tick();
    }

    Orbit orbit() {
        return orbit;
    }

    List<SealView.Opening> openings() {
        return openings;
    }
}
