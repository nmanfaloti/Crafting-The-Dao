package net.ctd.ctdmod.block.decor;

import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The weapons of a sword rack, from the bottom up. */
public class SwordRackEntity extends BlockEntity {
    public static final int TIERS = 2;

    private final NonNullList<ItemStack> weapons = NonNullList.withSize(TIERS, ItemStack.EMPTY);

    public SwordRackEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.SWORD_RACK.get(), pos, state);
    }

    NonNullList<ItemStack> weapons() {
        return weapons;
    }

    public ItemStack get(int tier) {
        return weapons.get(tier);
    }

    void set(int tier, ItemStack weapon) {
        weapons.set(tier, weapon);
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /** That tier, or else the other one, whichever is empty (or full); -1 if none is. */
    int nearest(int tier, boolean empty) {
        return weapons.get(tier).isEmpty() == empty ? tier : weapons.get(1 - tier).isEmpty() == empty ? 1 - tier : -1;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, weapons, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        weapons.clear();
        ContainerHelper.loadAllItems(tag, weapons, registries);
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
