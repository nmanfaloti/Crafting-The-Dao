package net.ctd.ctdmod.worldgen.landmark;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.core.definition.CTDLandmarks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/** Keeps trees and springs out of what is built in the lands. */
public final class AwayFromBuildings extends PlacementFilter {
    public static final MapCodec<AwayFromBuildings> CODEC = Codec.intRange(0, LandmarkStructure.FAR).optionalFieldOf("distance", LandmarkStructure.CLOSE)
            .xmap(AwayFromBuildings::new, filter -> filter.distance);

    private final int distance;

    private AwayFromBuildings(int distance) {
        this.distance = distance;
    }

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos at) {
        return !LandmarkStructure.isTaken(context.getLevel(), at, distance);
    }

    @Override
    public PlacementModifierType<?> type() {
        return CTDLandmarks.AWAY_FROM_BUILDINGS.get();
    }
}
