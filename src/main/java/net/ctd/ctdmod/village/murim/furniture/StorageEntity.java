package net.ctd.ctdmod.village.murim.furniture;

import java.util.UUID;

import javax.annotation.Nullable;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What is kept in a piece of furniture. A building can fill it with a loot table. */
public class StorageEntity extends RandomizableContainerBlockEntity {
    /** As many as a chest. */
    private static final int SLOTS = 27;
    private static final float VOLUME = 0.5f;

    private static final String LOOT_ID = "LootId";

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    /** What each player finds there is known by this. */
    @Nullable
    private UUID lootId;
    /** Heard when the first one opens it, and when the last one closes it. */
    private final ContainerOpenersCounter openers = new ContainerOpenersCounter() {
        @Override
        protected void onOpen(Level level, BlockPos pos, BlockState state) {
            if (role(state) instanceof Storing storing) {
                sound(storing.open());
            }
        }

        @Override
        protected void onClose(Level level, BlockPos pos, BlockState state) {
            if (role(state) instanceof Storing storing) {
                sound(storing.close());
            }
        }

        @Override
        protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int before, int now) {
        }

        @Override
        protected boolean isOwnContainer(Player player) {
            return player.containerMenu instanceof ChestMenu menu && menu.getContainer() == StorageEntity.this || OwnLoot.INSTANCE.isOpen(StorageEntity.this, player);
        }
    };

    public StorageEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.STORAGE.get(), pos, state);
    }

    private static Role role(BlockState state) {
        return state.getBlock() instanceof FurnitureBlock furniture ? furniture.role() : Role.DECOR;
    }

    private void sound(SoundEvent sound) {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, VOLUME, level.random.nextFloat() * 0.1f + 0.9f);
    }

    @Override
    public void startOpen(Player player) {
        if (!remove && !player.isSpectator()) {
            openers.incrementOpeners(player, level, worldPosition, getBlockState());
        }
    }

    @Override
    public void stopOpen(Player player) {
        if (!remove && !player.isSpectator()) {
            openers.decrementOpeners(player, level, worldPosition, getBlockState());
        }
    }

    /** Someone may have left without closing it. */
    void checkOpeners() {
        if (!remove) {
            openers.recheckOpeners(level, worldPosition, getBlockState());
        }
    }

    /** Whether each player finds their own things there. */
    public boolean isForEach() {
        return getLootTable() != null && OwnLoot.INSTANCE.isOn();
    }

    public UUID lootId() {
        if (lootId == null) {
            lootId = UUID.randomUUID();
            setChanged();
        }
        return lootId;
    }

    @Override
    public void unpackLootTable(@Nullable Player player) {
        if (!isForEach()) {
            super.unpackLootTable(player);
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return !isForEach() && super.canPlaceItem(slot, stack);
    }

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return ChestMenu.threeRows(id, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (lootId != null) {
            tag.putUUID(LOOT_ID, lootId);
        }
        if (!trySaveLootTable(tag)) {
            ContainerHelper.saveAllItems(tag, items, registries);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        lootId = tag.hasUUID(LOOT_ID) ? tag.getUUID(LOOT_ID) : null;
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        if (!tryLoadLootTable(tag)) {
            ContainerHelper.loadAllItems(tag, items, registries);
        }
    }
}
