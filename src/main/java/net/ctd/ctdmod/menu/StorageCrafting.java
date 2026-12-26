package net.ctd.ctdmod.menu;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import net.ctd.ctdmod.formation.storage.StorageContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** The crafting table of a {@link StorageMenu}: after each craft, it fills itself again from the chests. */
final class StorageCrafting {
    static final int WIDTH = 3;
    static final int SIZE = WIDTH * WIDTH;

    private final StorageMenu menu;
    private final CraftingContainer table;
    private final ResultContainer result = new ResultContainer();
    private Player player;
    private Slot resultSlot;
    /** Tried first, which is much faster when the same craft goes on. */
    @Nullable
    private RecipeHolder<CraftingRecipe> lastRecipe;
    /** Whether a craft is changing the table: the result is then found only once, at the end. */
    private boolean crafting;
    /** The chests to fill the table from, kept while several crafts follow each other. */
    @Nullable
    private StorageContents source;

    StorageCrafting(StorageMenu menu) {
        this.menu = menu;
        this.table = new TransientCraftingContainer(menu, WIDTH, WIDTH);
    }

    Slot resultSlot(Player user, int x, int y) {
        player = user;
        resultSlot = new ResultSlot(user, table, result, 0, x, y) {
            @Override
            public void onTake(Player taker, ItemStack stack) {
                craft(() -> super.onTake(taker, stack));
            }
        };
        return resultSlot;
    }

    Slot tableSlot(int index, int x, int y) {
        return new Slot(table, index, x, y);
    }

    // RESULT

    /** Finds what the table makes. The client receives it like any other slot. */
    void updateResult() {
        if (crafting || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        Level level = player.level();
        CraftingInput input = table.asCraftInput();
        Optional<RecipeHolder<CraftingRecipe>> recipe =
                level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level, lastRecipe);
        lastRecipe = recipe.orElse(lastRecipe);
        ItemStack made = recipe.filter(found -> result.setRecipeUsed(level, serverPlayer, found))
                .map(found -> found.value().assemble(input, level.registryAccess()))
                .filter(stack -> stack.isItemEnabled(level.enabledFeatures()))
                .orElse(ItemStack.EMPTY);
        result.setItem(0, made);
    }

    // CRAFTING

    /** Lets the game use the ingredients up, then replaces them. */
    private void craft(Runnable useIngredients) {
        List<ItemStack> before = table.getItems().stream().map(ItemStack::copy).toList();
        crafting = true;
        try {
            useIngredients.run();
            refill(before);
        } finally {
            crafting = false;
        }
        updateResult();
    }

    /** Puts back, from the chests, what a craft used. What it left in a slot, like a bucket, stays there. */
    private void refill(List<ItemStack> before) {
        StorageContents chests = source != null ? source : menu.contents();
        if (chests == null) {
            return;
        }
        for (int i = 0; i < SIZE; i++) {
            ItemStack wanted = before.get(i);
            ItemStack left = table.getItem(i);
            boolean sameItem = left.isEmpty() || ItemStack.isSameItemSameComponents(left, wanted);
            if (sameItem && left.getCount() < wanted.getCount()) {
                ItemStack added = chests.take(wanted, wanted.getCount() - left.getCount());
                if (!added.isEmpty()) {
                    menu.onTaken(added);
                    table.setItem(i, added.copyWithCount(left.getCount() + added.getCount()));
                }
            }
        }
        menu.onUsed();
    }

    /** Crafts up to a stack to the player's inventory, while there are ingredients and room. */
    void craftStack(Player user) {
        ItemStack wanted = resultSlot.getItem().copy();
        source = menu.contents();
        try {
            int made = 0;
            while (!wanted.isEmpty() && ItemStack.matches(resultSlot.getItem(), wanted)
                    && (made == 0 || made + wanted.getCount() <= wanted.getMaxStackSize())
                    && StorageMenu.giveTo(user, wanted, true).isEmpty()) {
                ItemStack crafted = resultSlot.remove(wanted.getCount());
                made += crafted.getCount();
                resultSlot.onTake(user, crafted);
                // What the ingredients leave may have used the room
                user.getInventory().placeItemBackInInventory(StorageMenu.giveTo(user, crafted, false));
            }
        } finally {
            source = null;
        }
    }

    // CLOSING

    /** Empties the table: to the chests if there are any, else to the player, else on the ground. */
    void giveBack(ServerPlayer user, @Nullable StorageContents chests) {
        for (int i = 0; i < SIZE; i++) {
            ItemStack stack = table.removeItemNoUpdate(i);
            ItemStack rest = chests == null || stack.isEmpty() ? stack : chests.store(stack);
            if (rest.isEmpty()) {
                continue;
            }
            // The inventory of a player who dies or leaves is already dropped or saved
            if (user.isAlive() && !user.hasDisconnected()) {
                user.getInventory().placeItemBackInInventory(rest);
            } else {
                user.drop(rest, false);
            }
        }
    }
}
