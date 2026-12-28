package net.ctd.ctdmod.worldgen.landmark;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.core.definition.CTDLandmarks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/** Keeps trees and springs out of what is built in the lands. */
public final class AwayFromBuildings extends PlacementFilter {
    public static final AwayFromBuildings INSTANCE = new AwayFromBuildings();
    public static final MapCodec<AwayFromBuildings> CODEC = MapCodec.unit(INSTANCE);

    private AwayFromBuildings() {
    }

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos at) {
        return !LandmarkStructure.isTaken(context.getLevel(), at);
    }

    @Override
    public PlacementModifierType<?> type() {
        return CTDLandmarks.AWAY_FROM_BUILDINGS.get();
    }
}
