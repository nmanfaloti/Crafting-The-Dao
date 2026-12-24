package net.ctd.ctdmod.formation.effect;

import javax.annotation.Nullable;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.FarmlandWaterManager;
import net.neoforged.neoforge.common.ticket.AABBTicket;

/** The field of a running {@link EternalSpringEffect}. */
final class EternalSpring implements FormationTicker {
    private final ActiveFormation formation;
    private final EternalSpringEffect effect;
    /** Tells the game that the farmland of the zone is watered. */
    @Nullable
    private AABBTicket water;

    EternalSpring(ActiveFormation formation, EternalSpringEffect effect) {
        this.formation = formation;
        this.effect = effect;
    }

    @Override
    public void tick(ServerLevel level) {
        if (water == null) {
            water = FarmlandWaterManager.addAABBTicket(level, formation.shape().bounds());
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
