package net.ctd.ctdmod.network;

import net.minecraft.core.BlockPos;

/** A message about a formation, only for those who can see its centre. */
public interface PlacedPayload {
    BlockPos center();
}
