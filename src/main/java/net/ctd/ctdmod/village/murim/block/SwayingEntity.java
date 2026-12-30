package net.ctd.ctdmod.village.murim.block;

import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Saves nothing: what the wind moves. */
public class SwayingEntity extends MovingEntity {
    public SwayingEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.SWAYING.get(), pos, state);
    }
}
