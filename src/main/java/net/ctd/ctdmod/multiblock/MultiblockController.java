package net.ctd.ctdmod.multiblock;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

/**
 * A block entity that owns a multiblock structure (see {@link MultiblockState}). Its
 * {@link MultiblockPartEntity parts} report to it.
 */
public interface MultiblockController {
    /** A part of the formed structure was removed or replaced. */
    void onPartRemoved(BlockPos partPos);

    /** The structure this controller owns, or {@code null} if it is a single block. */
    @Nullable
    MultiblockState structure();

    /**
     * The collision boxes of the formed structure, in blocks relative to this controller's corner.
     * Empty: every block keeps its own shape.
     */
    default List<AABB> formedCollision() {
        return List.of();
    }
}
