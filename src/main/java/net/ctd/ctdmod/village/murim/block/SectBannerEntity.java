package net.ctd.ctdmod.village.murim.block;

import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Holds nothing: it is there so that the cloth is drawn. */
public class SectBannerEntity extends BlockEntity {
    public SectBannerEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.SECT_BANNER.get(), pos, state);
    }
}
