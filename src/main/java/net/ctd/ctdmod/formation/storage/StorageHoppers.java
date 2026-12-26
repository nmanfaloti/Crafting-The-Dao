package net.ctd.ctdmod.formation.storage;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.effect.FormationTicker;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.ctd.ctdmod.mixin.HopperAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Lets the hoppers and the pipes of other mods use the chests of a running Storage from its centre: from below they
 * take the {@link StorageExports}, from the other sides they store everything.
 */
public final class StorageHoppers implements FormationTicker {
    /** Ticks before an item that could not move is tried again: a hopper that waits asks at each tick. */
    private static final int RETRY_INTERVAL = 20;

    private final ActiveFormation formation;
    private final IItemHandler input = new Input();
    private final IItemHandler output = new Output();
    /** What found no room, and what the chests do not have, since the last retry. */
    private final Map<ItemStack, Boolean> refused = StorageContents.byItem();
    private final Map<ItemStack, Boolean> missing = StorageContents.byItem();
    private int age;
    /** Ticks the runes still have to take from the wait of the hoppers. */
    private float hopperTicksDue;
    private boolean stopped;
    @Nullable
    private CompoundTag knownData;
    private List<ItemStack> models = List.of();

    public StorageHoppers(ActiveFormation formation) {
        this.formation = formation;
    }

    @Override
    public void tick(ServerLevel level) {
        if (++age % RETRY_INTERVAL == 0) {
            refused.clear();
            missing.clear();
        }
        hopperTicksDue += formation.runes().change(RuneValues.CENTER_HOPPER_SPEED, 0, 1);
        int ticks = (int) hopperTicksDue;
        hopperTicksDue -= ticks;
        if (ticks > 0) {
            hasten(level, ticks);
        }
    }

    /** Makes the hoppers that use the centre wait less, by some ticks. */
    private void hasten(ServerLevel level, int ticks) {
        for (Direction side : Direction.values()) {
            BlockPos place = formation.shape().core().relative(side);
            if (level.isLoaded(place) && level.getBlockEntity(place) instanceof HopperAccessor hopper
                    && hopper.ctdmod$cooldown() > 0 && usesCenter(level.getBlockState(place), side)) {
                hopper.ctdmod$setCooldown(Math.max(0, hopper.ctdmod$cooldown() - ticks));
            }
        }
    }

    /** Whether a hopper on a side of the centre takes from it or gives to it. */
    private static boolean usesCenter(BlockState hopper, Direction side) {
        return side == Direction.DOWN || hopper.getValue(HopperBlock.FACING) == side.getOpposite();
    }

    @Override
    public void stop() {
        stopped = true; // Someone may still keep what items() gave
    }

    @Override
    public IItemHandler items(@Nullable Direction side) {
        return side == Direction.DOWN ? output : input;
    }

    private boolean isRunning() {
        return !stopped && formation.isActive();
    }

    private StorageContents contents() {
        return StorageContents.of(formation);
    }

    /** Only read again when it changed. */
    private ItemStack model(int slot) {
        if (knownData != formation.effectData()) {
            knownData = formation.effectData();
            models = StorageExports.of(formation);
        }
        return models.get(slot);
    }

    /** One slot that always looks empty: what goes in is already in the chests. */
    private final class Input implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || !isRunning() || refused.containsKey(stack)) {
                return stack;
            }
            ItemStack rest = contents().store(stack, simulate);
            if (rest.getCount() == stack.getCount()) {
                refused.put(stack.copyWithCount(1), true);
            } else if (!simulate) {
                missing.remove(stack);
            }
            return rest;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return Item.ABSOLUTE_MAX_STACK_SIZE;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return true;
        }
    }

    /** One slot for each model, with what the chests have of it. */
    private final class Output implements IItemHandler {
        @Override
        public int getSlots() {
            return StorageExports.SIZE;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return extractItem(slot, Item.ABSOLUTE_MAX_STACK_SIZE, true);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack model = isRunning() ? model(slot) : ItemStack.EMPTY;
            if (model.isEmpty() || amount <= 0 || missing.containsKey(model)) {
                return ItemStack.EMPTY;
            }
            int wanted = Math.min(amount, model.getMaxStackSize());
            StorageContents contents = contents();
            ItemStack taken = simulate ? model.copyWithCount(contents.canTake(model, wanted))
                    : contents.take(model, wanted);
            if (taken.isEmpty()) {
                missing.put(model, true);
            } else if (!simulate) {
                refused.clear();
            }
            return taken;
        }

        @Override
        public int getSlotLimit(int slot) {
            return Item.ABSOLUTE_MAX_STACK_SIZE;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    }
}
