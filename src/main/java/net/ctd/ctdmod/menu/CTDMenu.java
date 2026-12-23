package net.ctd.ctdmod.menu;

import javax.annotation.Nullable;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * Base of the mod's container menus (the server side of an inventory screen).
 * <p>
 * Add the block's slots first ({@link #addHandlerSlots}, {@link #addBlockSlot}), then the player's
 * inventory ({@link #addPlayerInventory}). Shift-click then moves stacks between the two parts by
 * itself, and the menu closes when the player walks away from the block or it is broken.
 * The client side is a {@code CTDContainerScreen}.
 */
public abstract class CTDMenu extends AbstractContainerMenu {
    /** Size of a slot on screen, in pixels. */
    public static final int SLOT_SIZE = 18;

    protected final ContainerLevelAccess access;
    @Nullable
    private final Block block;
    private int blockSlots;
    private int playerInventoryStart = -1;

    /**
     * @param access where the block is ({@link ContainerLevelAccess#NULL} on the client)
     * @param block  the block the menu belongs to, or {@code null} if it is not tied to a block
     */
    protected CTDMenu(MenuType<?> type, int containerId, ContainerLevelAccess access, @Nullable Block block) {
        super(type, containerId);
        this.access = access;
        this.block = block;
    }

    // SLOTS

    /** Adds a slot of the block. Must be called before {@link #addPlayerInventory}. */
    protected Slot addBlockSlot(Slot slot) {
        if (playerInventoryStart >= 0) {
            throw new IllegalStateException("Add the block's slots before the player's inventory");
        }
        blockSlots++;
        return addSlot(slot);
    }

    /**
     * Adds a grid of slots for {@code count} slots of a handler, starting at {@code firstSlot},
     * with {@code columns} slots per row and the top-left slot at ({@code x}, {@code y}).
     */
    protected void addHandlerSlots(IItemHandler handler, int firstSlot, int count, int x, int y, int columns) {
        for (int i = 0; i < count; i++) {
            addBlockSlot(new SlotItemHandler(handler, firstSlot + i,
                    x + (i % columns) * SLOT_SIZE, y + (i / columns) * SLOT_SIZE));
        }
    }

    /** Adds the 27 slots of the player's inventory at ({@code x}, {@code y}) and the hotbar 58 pixels below. */
    protected void addPlayerInventory(Inventory inventory, int x, int y) {
        playerInventoryStart = slots.size();
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, x + column * SLOT_SIZE, y + row * SLOT_SIZE));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, x + column * SLOT_SIZE, y + 58));
        }
    }

    public int blockSlotCount() {
        return blockSlots;
    }

    // BEHAVIOUR

    /** Shift-click: block slots go to the player's inventory, the player's items go to the block. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || playerInventoryStart < 0) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < playerInventoryStart
                ? moveItemStackTo(stack, playerInventoryStart, slots.size(), true)
                : moveItemStackTo(stack, 0, blockSlots, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return block == null || stillValid(access, player, block);
    }
}
