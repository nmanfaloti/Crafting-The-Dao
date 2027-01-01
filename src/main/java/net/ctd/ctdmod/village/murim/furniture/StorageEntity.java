package net.ctd.ctdmod.village.murim.furniture;

import java.util.UUID;

import javax.annotation.Nullable;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.village.murim.block.MovingEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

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
            level.blockEvent(pos, state.getBlock(), Storing.LOOKED, now);
        }

        @Override
        protected boolean isOwnContainer(Player player) {
            return player.containerMenu instanceof ChestMenu menu && menu.getContainer() == StorageEntity.this || OwnLoot.INSTANCE.isOpen(StorageEntity.this, player);
        }
    };

    /** Ticks its doors take. */
    private static final int OPENS = 8;
    /** Ticks it is still drawn apart once closed, until the world around it is drawn again. */
    private static final int REST = 4;

    /** On the client. */
    private boolean isOpen;
    private long turned = -OPENS - REST;
    private boolean moves;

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
    public boolean triggerEvent(int event, int lookers) {
        if (event != Storing.LOOKED) {
            return super.triggerEvent(event, lookers);
        }
        if (level.isClientSide && isOpen != lookers > 0) {
            isOpen = lookers > 0;
            turned = level.getGameTime();
            move(true);
        }
        return true;
    }

    private void move(boolean moves) {
        if (this.moves != moves) {
            this.moves = moves;
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** From 0, closed, to 1, open. */
    public float opening(float partialTick) {
        float way = Mth.clamp((level.getGameTime() - turned + partialTick) / OPENS, 0, 1);
        float eased = way * way * (3 - 2 * way);
        return isOpen ? eased : 1 - eased;
    }

    /** Whether its parts are to be drawn; the rest of the time it is drawn with the ground. */
    public boolean isMoving() {
        long age = level.getGameTime() - turned;
        if (moves && !isOpen && age > OPENS) {
            move(false);
        }
        return moves || isOpen || age <= OPENS + REST;
    }

    @Override
    public ModelData getModelData() {
        return MovingEntity.look(moves);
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
