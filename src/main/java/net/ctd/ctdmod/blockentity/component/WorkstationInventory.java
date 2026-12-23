package net.ctd.ctdmod.blockentity.component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Inventory of a work block (alchemy cauldron, forge...): input slots that the player or
 * automation fill, and output slots for the results.
 * <p>
 * It provides what every such block needs: stacked insertion, taking the last input back, a
 * gap-free input list, dropping everything when broken, a comparator signal, NBT, and the
 * {@link #automation()} view for hoppers and other mods' pipes (inputs insert-only, outputs
 * extract-only). Inputs can be locked, e.g. while a mini-game uses them.
 * <p>
 * The owner block entity passes its {@code setChanged} as {@code onChanged}, exposes
 * {@link #automation()} through {@code Capabilities.ItemHandler.BLOCK}, and saves the inventory in
 * its own NBT with {@link #save}/{@link #load}.
 */
public class WorkstationInventory {
    private final ItemStackHandler inputs;
    private final ItemStackHandler outputs;
    private final IItemHandler automation;
    private BooleanSupplier inputsLocked = () -> false;
    private Runnable onInputsChanged = () -> {
    };

    public WorkstationInventory(int inputSlots, int outputSlots, Runnable onChanged) {
        this.inputs = new ItemStackHandler(inputSlots) {
            @Override
            protected void onContentsChanged(int slot) {
                onChanged.run();
            }
        };
        this.outputs = new ItemStackHandler(outputSlots) {
            @Override
            protected void onContentsChanged(int slot) {
                onChanged.run();
            }
        };
        this.automation = new AutomationView();
    }

    /** Refuses every change to the inputs while the condition holds. */
    public WorkstationInventory lockInputsWhen(BooleanSupplier condition) {
        this.inputsLocked = condition;
        return this;
    }

    /** Called after items were added to or taken from the inputs (e.g. to look up the recipe again). */
    public WorkstationInventory onInputsChanged(Runnable callback) {
        this.onInputsChanged = callback;
        return this;
    }

    public boolean inputsLocked() {
        return inputsLocked.getAsBoolean();
    }

    // INPUTS

    public ItemStackHandler inputs() {
        return inputs;
    }

    public int inputSlots() {
        return inputs.getSlots();
    }

    /** The input stacks, in slot order. */
    public List<ItemStack> inputList() {
        List<ItemStack> list = new ArrayList<>(inputs.getSlots());
        for (int i = 0; i < inputs.getSlots(); i++) {
            list.add(inputs.getStackInSlot(i));
        }
        return list;
    }

    /**
     * Puts a stack into the inputs, merging with matching stacks first.
     *
     * @return what did not fit
     */
    public ItemStack insertInput(ItemStack stack, boolean simulate) {
        return inputsLocked() ? stack : putInput(stack, simulate);
    }

    /** Same as {@link #insertInput}, but ignores the lock: for the block that owns the inventory. */
    public ItemStack putInput(ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) {
            return stack;
        }
        ItemStack remainder = ItemHandlerHelper.insertItemStacked(inputs, stack.copy(), simulate);
        if (!simulate && remainder.getCount() != stack.getCount()) {
            onInputsChanged.run();
        }
        return remainder;
    }

    /** Takes the whole last input stack out, or nothing if the inputs are empty or locked. */
    public ItemStack takeLastInput() {
        int slot = lastInputSlot();
        if (slot < 0 || inputsLocked()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = inputs.extractItem(slot, inputs.getStackInSlot(slot).getCount(), false);
        compactInputs();
        onInputsChanged.run();
        return stack;
    }

    /**
     * Takes {@code amounts[slot]} items from each input slot.
     *
     * @return the stacks taken
     */
    public List<ItemStack> consumeInputs(int[] amounts) {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = 0; slot < amounts.length && slot < inputs.getSlots(); slot++) {
            if (amounts[slot] > 0) {
                taken.add(inputs.extractItem(slot, amounts[slot], false));
            }
        }
        compactInputs();
        onInputsChanged.run();
        return taken;
    }

    /** Moves the input stacks to the first slots so that there is no gap (renderers rely on this). */
    public void compactInputs() {
        int target = 0;
        for (int i = 0; i < inputs.getSlots(); i++) {
            ItemStack stack = inputs.getStackInSlot(i);
            if (!stack.isEmpty()) {
                if (i != target) {
                    inputs.setStackInSlot(target, stack);
                    inputs.setStackInSlot(i, ItemStack.EMPTY);
                }
                target++;
            }
        }
    }

    /** @return the index of the last non-empty input slot, or -1 if the inputs are empty */
    public int lastInputSlot() {
        for (int i = inputs.getSlots() - 1; i >= 0; i--) {
            if (!inputs.getStackInSlot(i).isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    // OUTPUTS

    public ItemStackHandler outputs() {
        return outputs;
    }

    /** The first non-empty output stack, or an empty stack. */
    public ItemStack firstOutput() {
        for (int i = 0; i < outputs.getSlots(); i++) {
            if (!outputs.getStackInSlot(i).isEmpty()) {
                return outputs.getStackInSlot(i);
            }
        }
        return ItemStack.EMPTY;
    }

    /** Takes the whole first non-empty output stack out. */
    public ItemStack takeFirstOutput() {
        for (int i = 0; i < outputs.getSlots(); i++) {
            ItemStack stack = outputs.getStackInSlot(i);
            if (!stack.isEmpty()) {
                return outputs.extractItem(i, stack.getCount(), false);
            }
        }
        return ItemStack.EMPTY;
    }

    /**
     * Puts a result into the outputs.
     *
     * @return what did not fit (the caller usually ejects it with {@link DroppedItemIntake#eject})
     */
    public ItemStack addOutput(ItemStack stack) {
        return ItemHandlerHelper.insertItemStacked(outputs, stack, false);
    }

    // BLOCK

    /** Drops every stack at the position, used when the block is broken. */
    public void dropAll(Level level, BlockPos pos) {
        for (ItemStackHandler handler : List.of(inputs, outputs)) {
            for (int i = 0; i < handler.getSlots(); i++) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), handler.getStackInSlot(i));
                handler.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    /** Comparator signal: how full the inventory is, like a vanilla container. */
    public int comparatorSignal() {
        return ItemHandlerHelper.calcRedstoneFromInventory(automation);
    }

    /** View for hoppers and pipes: inputs first (insert only), then outputs (extract only). */
    public IItemHandler automation() {
        return automation;
    }

    // NBT

    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("inventory", inputs.serializeNBT(registries));
        tag.put("output", outputs.serializeNBT(registries));
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        if (tag.contains("inventory")) {
            inputs.deserializeNBT(registries, tag.getCompound("inventory"));
        }
        if (tag.contains("output")) {
            CompoundTag outputTag = tag.getCompound("output");
            // Keep the size of this inventory even if an older save had another one
            ItemStackHandler loaded = new ItemStackHandler();
            loaded.deserializeNBT(registries, outputTag);
            for (int i = 0; i < outputs.getSlots(); i++) {
                outputs.setStackInSlot(i, i < loaded.getSlots() ? loaded.getStackInSlot(i) : ItemStack.EMPTY);
            }
        }
    }

    private final class AutomationView implements IItemHandler {
        @Override
        public int getSlots() {
            return inputs.getSlots() + outputs.getSlots();
        }

        private boolean isOutput(int slot) {
            return slot >= inputs.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return isOutput(slot) ? outputs.getStackInSlot(slot - inputs.getSlots()) : inputs.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (isOutput(slot) || inputsLocked()) {
                return stack;
            }
            ItemStack remainder = inputs.insertItem(slot, stack, simulate);
            if (!simulate && remainder.getCount() != stack.getCount()) {
                onInputsChanged.run();
            }
            return remainder;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return isOutput(slot) ? outputs.extractItem(slot - inputs.getSlots(), amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return isOutput(slot) ? outputs.getSlotLimit(slot - inputs.getSlots()) : inputs.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return !isOutput(slot);
        }
    }
}
