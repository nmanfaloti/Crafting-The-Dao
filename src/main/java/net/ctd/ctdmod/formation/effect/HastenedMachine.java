package net.ctd.ctdmod.formation.effect;

import net.ctd.ctdmod.mixin.AbstractFurnaceAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;

import javax.annotation.Nullable;

/** A machine that lives more ticks than the others, with the parts of a tick not given to it yet. */
public final class HastenedMachine {
    private final BlockEntity block;
    private float ticksDue;
    private float fuelDue;

    public HastenedMachine(BlockEntity block) {
        this.block = block;
    }

    public BlockEntity block() {
        return block;
    }

    /** Whether the game makes it work now. */
    public boolean works(ServerLevel level) {
        return !block.isRemoved() && level.shouldTickBlocksAt(block.getBlockPos());
    }

    /**
     * Gives it more ticks now.
     *
     * @param added share of its normal speed
     * @return how many ticks it was given
     */
    public int hasten(ServerLevel level, float added) {
        ticksDue += added;
        int ticks = (int) ticksDue;
        ticksDue -= ticks;
        int left = MachineClock.skip(block, ticks);
        for (int i = 0; i < left && !block.isRemoved(); i++) {
            tick(level, block);
        }
        return ticks;
    }

    /** Gives back to a furnace some of the fuel it burnt, in ticks. */
    public void giveFuel(float fuel) {
        if (fuel > 0 && block instanceof AbstractFurnaceAccessor furnace && furnace.ctdmod$litTime() > 0) {
            fuelDue += fuel;
            int whole = (int) fuelDue;
            fuelDue -= whole;
            furnace.ctdmod$setLitTime(furnace.ctdmod$litTime() + whole);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> void tick(ServerLevel level, T block) {
        BlockEntityTicker<T> ticker = tickerOf(level, block, (BlockEntityType<T>) block.getType());
        if (ticker != null) {
            ticker.tick(level, block.getBlockPos(), block.getBlockState(), block);
        }
    }

    @Nullable
    private static <T extends BlockEntity> BlockEntityTicker<T> tickerOf(ServerLevel level, T block,
            BlockEntityType<T> type) {
        return block.getBlockState().getTicker(level, type);
    }
}
