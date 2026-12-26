package net.ctd.ctdmod.formation.storage;

import java.util.List;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.rune.effect.LogTakingsEffect;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A player looking into a chest of some Storage formations, to know what they took: what the chest lost and they got.
 * Hoppers may use the chest at the same time.
 */
final class ChestVisit {
    private final List<ActiveFormation> formations;
    private final AbstractContainerMenu menu;
    private final Object2IntMap<ItemStack> chestBefore;
    /** With what the player threw away since. */
    private final Object2IntMap<ItemStack> ownBefore;

    ChestVisit(List<ActiveFormation> formations, Player player, AbstractContainerMenu menu) {
        this.formations = formations;
        this.menu = menu;
        this.chestBefore = countChest();
        this.ownBefore = countOwn(player);
    }

    private Object2IntMap<ItemStack> countChest() {
        return count(menu.slots.stream().filter(slot -> !(slot.container instanceof Inventory)).map(Slot::getItem)
                .toList());
    }

    private static Object2IntMap<ItemStack> countOwn(Player player) {
        Inventory own = player.getInventory();
        Object2IntMap<ItemStack> counts = StorageContents.newCounts();
        for (int i = 0; i < own.getContainerSize(); i++) {
            add(counts, own.getItem(i), 1);
        }
        return counts;
    }

    private static Object2IntMap<ItemStack> count(List<ItemStack> stacks) {
        Object2IntMap<ItemStack> counts = StorageContents.newCounts();
        stacks.forEach(stack -> add(counts, stack, 1));
        return counts;
    }

    private static void add(Object2IntMap<ItemStack> counts, ItemStack stack, int times) {
        if (!stack.isEmpty()) {
            counts.mergeInt(stack.copyWithCount(1), stack.getCount() * times, Integer::sum);
        }
    }

    boolean isOf(AbstractContainerMenu closed) {
        return menu == closed;
    }

    void onThrown(ItemStack stack) {
        add(ownBefore, stack, -1);
    }

    /** The chest is closed, and what was in the hand of the player is back in their inventory. */
    void end(Player player) {
        Object2IntMap<ItemStack> chestAfter = countChest();
        Object2IntMap<ItemStack> ownAfter = countOwn(player);
        chestBefore.forEach((item, before) -> {
            int lost = before - chestAfter.getInt(item);
            int taken = Math.min(lost, ownAfter.getInt(item) - ownBefore.getInt(item));
            if (taken > 0) {
                formations.stream().filter(ActiveFormation::isActive).forEach(formation ->
                        LogTakingsEffect.write(formation, player, item.copyWithCount(taken)));
            }
        });
    }
}
