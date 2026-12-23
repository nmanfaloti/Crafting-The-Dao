package net.ctd.ctdmod.multiblock;

import net.minecraft.core.BlockPos;

/**
 * A block entity that owns a multiblock structure (see {@link MultiblockState}). Its
 * {@link MultiblockPartEntity parts} report to it.
 */
public interface MultiblockController {
    /** A part of the formed structure was removed or replaced. */
    void onPartRemoved(BlockPos partPos);
}
