package net.ctd.ctdmod.block.decor;

import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Holds nothing: it is there so that the cloth is drawn. */
public class CultBannerEntity extends BlockEntity {
    public CultBannerEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.CULT_BANNER.get(), pos, state);
    }
}
