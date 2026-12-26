package net.ctd.ctdmod.formation.fusion;

import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.extermination.ExterminationEffect;
import net.ctd.ctdmod.formation.extermination.SwordGate;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

/** Where the wall of a {@link SwordStormPower} stands now, and where it is open. Both sides find the same one. */
public record SwordWall(MergedZones zones, List<Opening> openings) {
    /** Blocks over which it gets thinner, around an opening. */
    private static final double THINNER = 1.2;

    /**
     * @param gate  whose sword fell, or {@code null} for the passage between the zones
     * @param place on the edge of a zone
     * @param reach from its middle to its ends
     */
    public record Opening(@Nullable SwordGate gate, Vec3 place, float reach) {
    }

    public static SwordWall of(FormationRunner first, FormationRunner second, MergedZones zones,
            SwordStormPower power) {
        List<Opening> openings = new ArrayList<>();
        openings.add(new Opening(null, zones.middle(), power.passage()));
        addFallen(openings, first, zones.first(), zones.second(), power);
        addFallen(openings, second, zones.second(), zones.first(), power);
        return new SwordWall(zones, openings);
    }

    private static void addFallen(List<Opening> openings, FormationRunner runner, FormationShape zone,
            FormationShape other, SwordStormPower power) {
        if (!(runner.effect() instanceof ExterminationEffect)) {
            return;
        }
        long time = runner.level().getGameTime();
        for (SwordGate gate : SwordGate.ALL) {
            if (!gate.stateOf(runner).isStanding(time)) {
                Vec3 way = Vec3.atLowerCornerOf(zone.runeSlots().get(gate.ordinal()).subtract(zone.core()))
                        .normalize();
                Vec3 place = edge(zone, way);
                // Inside the other zone there is no wall: it opens on the far side of that one
                openings.add(new Opening(gate, isInside(other, place) ? edge(other, way) : place, power.opening()));
            }
        }
    }

    private static Vec3 edge(FormationShape zone, Vec3 way) {
        return MergedZones.centerOf(zone).add(way.scale(zone.reach()));
    }

    private static boolean isInside(FormationShape zone, Vec3 place) {
        return zone.distanceFromCore(place.x, place.z) < zone.reach();
    }

    /** How thick it is at a place of the edge of a zone, from 0 to 1. */
    public float thickness(FormationShape zone, Vec3 place) {
        return isInside(zone == zones.first() ? zones.second() : zones.first(), place) ? 0
                : (float) Mth.clamp(room(place) / THINNER, 0, 1);
    }

    /** Whether someone can go out at a place. */
    boolean isOpenAt(Vec3 place) {
        return room(place) <= THINNER / 2;
    }

    /** Blocks to the closest opening. Less than 0 in one. */
    private double room(Vec3 place) {
        double least = Double.MAX_VALUE;
        for (Opening opening : openings) {
            least = Math.min(least, place.subtract(opening.place()).horizontalDistance() - opening.reach());
        }
        return least;
    }
}
