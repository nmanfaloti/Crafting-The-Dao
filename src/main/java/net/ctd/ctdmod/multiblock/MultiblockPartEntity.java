package net.ctd.ctdmod.multiblock;

import javax.annotation.Nullable;

import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightProvider;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Remembers which controller a {@link MultiblockPartBlock} belongs to while its structure is
 * formed. Looking at a part shows the controller's insight tooltip.
 */
public class MultiblockPartEntity extends BlockEntity implements InsightProvider {
    private static final String CONTROLLER_TAG = "Controller";

    @Nullable
    private BlockPos controller;
    /** Shape of this part in the formed structure; computed on first use. */
    @Nullable
    private VoxelShape formedShape;

    public MultiblockPartEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.MULTIBLOCK_PART.get(), pos, state);
    }

    @Nullable
    public BlockPos controller() {
        return controller;
    }

    /** Whether this part may join the structure of the given controller. */
    public boolean isFreeFor(BlockPos controllerPos) {
        return controller == null || controller.equals(controllerPos);
    }

    void setController(@Nullable BlockPos controller) {
        this.controller = controller;
        this.formedShape = null;
        setChanged();
    }

    /**
     * The part of the formed structure's collision inside this block, or {@code null} when the
     * structure gives none (the block keeps its own shape).
     */
    @Nullable
    public VoxelShape formedShape() {
        if (formedShape == null && controllerEntity() instanceof MultiblockController owner
                && !owner.formedCollision().isEmpty()) {
            formedShape = MultiblockShapes.blockShape(owner.formedCollision(), worldPosition.subtract(controller));
        }
        return formedShape;
    }

    @Nullable
    private BlockEntity controllerEntity() {
        return controller != null && level != null ? level.getBlockEntity(controller) : null;
    }

    // INSIGHT: show the controller's tooltip

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        if (controllerEntity() instanceof InsightProvider provider) {
            provider.addInsight(tooltip, withController(context));
        }
    }

    @Override
    public Component insightTitle(InsightContext context) {
        return controllerEntity() instanceof InsightProvider provider
                ? provider.insightTitle(withController(context))
                : InsightProvider.super.insightTitle(context);
    }

    private InsightContext withController(InsightContext context) {
        return new InsightContext(context.player(), context.level(), controller, context.hasInsight(), context.sneaking());
    }

    // NBT AND SYNC

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (controller != null) {
            tag.put(CONTROLLER_TAG, NbtUtils.writeBlockPos(controller));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        controller = NbtUtils.readBlockPos(tag, CONTROLLER_TAG).orElse(null);
        formedShape = null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
