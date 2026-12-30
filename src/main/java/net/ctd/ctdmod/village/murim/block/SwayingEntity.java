package net.ctd.ctdmod.village.murim.block;

import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/** Saves nothing: on the client, it tells if the block is drawn swinging, or with the ground around it. */
public class SwayingEntity extends BlockEntity {
    /** Set when the model of the block must leave its place to the one that swings. */
    public static final ModelProperty<Boolean> SWINGS = new ModelProperty<>();
    private static final ModelData SWINGING = ModelData.builder().with(SWINGS, true).build();

    private boolean swinging;

    public SwayingEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.SWAYING.get(), pos, state);
    }

    public boolean swinging() {
        return swinging;
    }

    /** Draws its part of the world again. */
    public void swing(boolean swinging) {
        this.swinging = swinging;
        requestModelDataUpdate();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public ModelData getModelData() {
        return swinging ? SWINGING : ModelData.EMPTY;
    }
}
