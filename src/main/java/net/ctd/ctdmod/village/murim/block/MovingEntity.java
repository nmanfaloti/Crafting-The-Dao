package net.ctd.ctdmod.village.murim.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/** On the client, tells if the block is drawn moving, or with the ground around it. */
public abstract class MovingEntity extends BlockEntity {
    /** Set when the model of the block must leave its place to the one that moves. */
    public static final ModelProperty<Boolean> SWINGS = new ModelProperty<>();
    private static final ModelData SWINGING = ModelData.builder().with(SWINGS, true).build();

    private boolean swinging;

    protected MovingEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** What the model of a block is told. */
    public static ModelData look(boolean swinging) {
        return swinging ? SWINGING : ModelData.EMPTY;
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
        return look(swinging);
    }
}
