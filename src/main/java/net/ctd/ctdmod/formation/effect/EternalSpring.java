package net.ctd.ctdmod.formation.effect;

import javax.annotation.Nullable;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.server.level.ServerLevel;

/** The field of a running {@link EternalSpringEffect}. */
final class EternalSpring implements FormationTicker {
    private final ActiveFormation formation;
    private final EternalSpringEffect effect;
    @Nullable
    private WateredZone water;

    EternalSpring(ActiveFormation formation, EternalSpringEffect effect) {
        this.formation = formation;
        this.effect = effect;
    }

    @Override
    public void tick(ServerLevel level) {
        if (water == null) {
            water = WateredZone.add(level, formation.shape());
        }
        water.validate(); // The game forgets it when it unloads a chunk
        PlantGrowth.grow(formation, level, effect.addedSpeed(formation), 1);
    }

    @Override
    public void stop() {
        if (water != null) {
            water.invalidate();
        }
    }
}
