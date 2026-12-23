package net.ctd.ctdmod.blockentity.entity.alchemy;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.api.CTDInventoryBlock;
import net.ctd.ctdmod.blockentity.CTDCraftingBlockEntity;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDRecipeTypes;
import net.ctd.ctdmod.recipe.AlchemyInput;
import net.ctd.ctdmod.recipe.AlchemyRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Alchemy cauldron: 9 input slots, shown as piles at the bottom of the cauldron, and 1 output slot,
 * shown floating above it.
 * <p>
 * Right-click with an item puts the whole held stack in (stacking with matching items); items
 * dropped on the cauldron are pulled in the same way. Right-click with an empty hand takes the
 * output first, then the last input stack.
 */
public class AlchemyCauldronEntity extends CTDCraftingBlockEntity<AlchemyInput, AlchemyRecipe>
        implements CTDInventoryBlock<ItemStack, ItemStackHandler> {
    public static final int INPUT_SLOTS = 9;

    public final ItemStackHandler inventory = new ItemStackHandler(INPUT_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public final ItemStackHandler output = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    /**
     * Inventory seen by automation (hoppers, pipes, conduits...), exposed through
     * {@code Capabilities.ItemHandler.BLOCK} on every side:
     * slots 0-8 are the inputs (insert only), slot 9 is the output (extract only).
     * Leftover ingredients therefore stay in the cauldron, as with manual use.
     */
    private final IItemHandler automationHandler = new IItemHandler() {
        private static final int OUTPUT_SLOT = INPUT_SLOTS;

        @Override
        public int getSlots() {
            return INPUT_SLOTS + 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == OUTPUT_SLOT ? output.getStackInSlot(0) : inventory.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot == OUTPUT_SLOT) {
                return stack;
            }
            ItemStack remainder = inventory.insertItem(slot, stack, simulate);
            if (!simulate && remainder.getCount() != stack.getCount()) {
                updateRecipe();
            }
            return remainder;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == OUTPUT_SLOT ? output.extractItem(0, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == OUTPUT_SLOT ? output.getSlotLimit(0) : inventory.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot != OUTPUT_SLOT;
        }
    };

    public AlchemyCauldronEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.ALCHEMY_CAULDRON.get(), pos, state, CTDRecipeTypes.ALCHEMY_TYPE);
    }

    /** Marks item entities ejected by a cauldron, so that they are not pulled back in at once. */
    public static final String EJECTED_TAG = CTDMod.MODID + ":ejected_by_cauldron";

    @Override
    public void tick() {
        tickCrafting();
    }

    /**
     * Pulls in an item entity that landed on the cauldron (thrown by a player, dropped by a
     * dispenser...), as if it had been put in by hand. What does not fit stays on the entity.
     * Called by {@link AlchemyCauldron#updateEntityAfterFallOn} on the server, so it costs nothing
     * while no item is lying on the cauldron.
     */
    public void absorb(ItemEntity entity) {
        if (!entity.isAlive() || entity.getItem().isEmpty() || entity.getPersistentData().getBoolean(EJECTED_TAG)) {
            return;
        }
        ItemStack stack = entity.getItem().copy();
        int before = stack.getCount();
        addObject(stack, null); // shrinks the stack by what fitted
        if (stack.getCount() == before) {
            return; // The cauldron is full
        }
        if (stack.isEmpty()) {
            entity.discard();
        } else {
            entity.setItem(stack);
        }
    }

    // CRAFTING

    @Override
    protected AlchemyInput createRecipeInput() {
        List<ItemStack> items = new ArrayList<>(INPUT_SLOTS);
        for (int i = 0; i < INPUT_SLOTS; i++) {
            items.add(inventory.getStackInSlot(i));
        }
        return new AlchemyInput(items, FluidStack.EMPTY);
    }

    @Override
    protected void performCraft(RecipeHolder<AlchemyRecipe> holder) {
        AlchemyRecipe recipe = holder.value();
        AlchemyInput input = createRecipeInput();
        int[] consumption = recipe.computeConsumption(input);
        if (consumption == null) {
            return;
        }

        List<ItemStack> consumed = new ArrayList<>();
        for (int slot = 0; slot < consumption.length; slot++) {
            if (consumption[slot] > 0) {
                consumed.add(inventory.extractItem(slot, consumption[slot], false));
            }
        }
        compactInventory();

        ItemStack result = recipe.applyGrade(recipe.assemble(input, level.registryAccess()), consumed, level);
        ItemStack overflow = output.insertItem(0, result, false);
        if (!overflow.isEmpty()) {
            // Output slot holds something that does not stack with the result: pop it out
            ItemEntity entity = new ItemEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0,
                    worldPosition.getZ() + 0.5, overflow);
            entity.getPersistentData().putBoolean(EJECTED_TAG, true);
            level.addFreshEntity(entity);
        }

        if (level instanceof ServerLevel serverLevel) {
            recipe.onComplete().apply(serverLevel, worldPosition);
        }
    }

    // PLAYER INTERACTION (server side)

    /**
     * Puts the given stack into the inputs, merging with matching stacks first.
     * The stack is not consumed for players in creative mode.
     */
    @Override
    public void addObject(ItemStack stack, @Nullable Player player) {
        if (stack.isEmpty()) {
            return;
        }
        ItemStack remainder = ItemHandlerHelper.insertItemStacked(inventory, stack.copy(), false);
        int inserted = stack.getCount() - remainder.getCount();
        if (inserted <= 0) {
            return;
        }
        if (player == null || !player.hasInfiniteMaterials()) {
            stack.shrink(inserted);
        }
        playPickupSound();
        updateRecipe();
    }

    /** Gives the output to the player, or else the last input stack. */
    public void takeOutputOrLastInput(Player player) {
        if (!output.getStackInSlot(0).isEmpty()) {
            giveToPlayer(output.extractItem(0, output.getStackInSlot(0).getCount(), false), player);
        } else {
            removeObject(getLastNonEmptySlot(), player);
        }
    }

    /** Removes the whole stack of an input slot and gives it to the player (dropped if their inventory is full). */
    @Override
    public ItemStack removeObject(int slot, @Nullable Player player) {
        if (slot < 0 || slot >= INPUT_SLOTS || inventory.getStackInSlot(slot).isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = inventory.extractItem(slot, inventory.getStackInSlot(slot).getCount(), false);
        compactInventory();
        if (player != null) {
            giveToPlayer(stack.copy(), player);
        }
        updateRecipe();
        return stack;
    }

    private void giveToPlayer(ItemStack stack, Player player) {
        if (stack.isEmpty()) {
            return;
        }
        ItemHandlerHelper.giveItemToPlayer(player, stack);
        playPickupSound();
    }

    private void playPickupSound() {
        level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    // INVENTORY

    /** Moves the stacks to the first slots so that there is no gap (the renderer relies on this). */
    private void compactInventory() {
        int target = 0;
        for (int i = 0; i < INPUT_SLOTS; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty()) {
                if (i != target) {
                    inventory.setStackInSlot(target, stack);
                    inventory.setStackInSlot(i, ItemStack.EMPTY);
                }
                target++;
            }
        }
    }

    /** @return the index of the last non-empty input slot, or -1 if the inputs are empty */
    public int getLastNonEmptySlot() {
        for (int i = INPUT_SLOTS - 1; i >= 0; i--) {
            if (!inventory.getStackInSlot(i).isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    /** Drops inputs and output, used when the block is broken. */
    public void dropContents() {
        for (int i = 0; i < INPUT_SLOTS; i++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                    inventory.getStackInSlot(i));
        }
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                output.getStackInSlot(0));
        resetCrafting();
    }

    @Override
    public int getInventorySize() {
        return INPUT_SLOTS;
    }

    @Override
    public ItemStack getObject(int slot) {
        return inventory.getStackInSlot(slot);
    }

    @Override
    public ItemStackHandler getInventory() {
        return inventory;
    }

    public ItemStack getOutput() {
        return output.getStackInSlot(0);
    }

    /** Inventory exposed to hoppers and pipes, see {@link #automationHandler}. */
    public IItemHandler getAutomationHandler() {
        return automationHandler;
    }

    /** Comparator signal: how full the cauldron is (inputs and output), like a vanilla container. */
    public int getComparatorSignal() {
        return ItemHandlerHelper.calcRedstoneFromInventory(automationHandler);
    }

    // NBT AND SYNC

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", inventory.serializeNBT(registries));
        tag.put("output", output.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        if (tag.contains("output")) {
            output.deserializeNBT(registries, tag.getCompound("output"));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.put("inventory", inventory.serializeNBT(registries));
        tag.put("output", output.serializeNBT(registries));
        return tag;
    }
}
