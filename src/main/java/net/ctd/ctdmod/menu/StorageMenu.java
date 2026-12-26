package net.ctd.ctdmod.menu;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.guest.GuestRight;
import net.ctd.ctdmod.formation.rune.effect.LogTakingsEffect;
import net.ctd.ctdmod.formation.storage.AnnexStorage;
import net.ctd.ctdmod.formation.storage.StorageAction;
import net.ctd.ctdmod.formation.storage.StorageContents;
import net.ctd.ctdmod.formation.storage.StorageExports;
import net.ctd.ctdmod.formation.storage.StorageNetwork;
import net.ctd.ctdmod.formation.storage.StorageSorter;
import net.ctd.ctdmod.formation.storage.StoredItem;
import net.ctd.ctdmod.network.StorageContentsPayload;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.wrapper.PlayerMainInvWrapper;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Menu of a Storage formation: the items of its chests, a crafting table and the player's inventory.
 * <p>
 * The items of the chests are not in slots: the server sends their list, and the client asks for a
 * {@link StorageAction}. The server checks and does everything.
 */
public class StorageMenu extends CTDMenu {
    // Buttons, see clickMenuButton
    public static final int BUTTON_CLEAR_TABLE = 0;
    public static final int BUTTON_TURN_OFF = 1;
    public static final int BUTTON_FORMATION = 2;
    public static final int BUTTON_SORT = 3;

    private static final int RESULT_SLOT = 0;
    private static final int RESULT_X = 228;
    private static final int RESULT_Y = 92;
    private static final int TABLE_X = 210;
    private static final int TABLE_Y = 21;
    private static final int INVENTORY_X = 9;
    private static final int INVENTORY_Y = 154;
    private static final int EXPORTS_Y = 134;

    /** Ticks between two looks at what others change in the chests. */
    private static final int REFRESH_INTERVAL = 20;
    /** The same when the annexes changed, as while they load. */
    private static final int ANNEX_INTERVAL = 5;

    private final Player player;
    /** {@code null} on the client. */
    @Nullable
    private final ActiveFormation formation;
    /** {@code null} on the client. */
    @Nullable
    private final AnnexStorage annexes;
    private final boolean canTurnOff;
    private final boolean isOwner;
    /** Shows the models of the {@link StorageExports}. */
    private final SimpleContainer exports = new SimpleContainer(StorageExports.SIZE);
    private final int firstExport;
    private final StorageCrafting crafting = new StorageCrafting(this);

    // What the client knows of the chests
    private final Object2IntMap<ItemStack> items = StorageContents.newCounts();
    private int chestCount = -1;
    private int freeSlots;
    /** Client only: grows each time the items change. */
    private int version;

    // Server only, in game time
    private long lastRefresh = -1;
    private long nextRefresh;
    private long lastTick = -1;

    /** On the client. */
    public StorageMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, null, buf.readBoolean(), buf.readBoolean());
    }

    private StorageMenu(int containerId, Inventory inventory, @Nullable ActiveFormation formation,
            boolean canTurnOff, boolean isOwner) {
        super(CTDMenus.STORAGE.get(), containerId, accessTo(formation, inventory.player.level()),
                formation == null ? null
                        : inventory.player.level().getBlockState(formation.shape().core()).getBlock());
        this.player = inventory.player;
        this.formation = formation;
        annexes = formation == null ? null : new AnnexStorage(formation);
        this.canTurnOff = canTurnOff;
        this.isOwner = isOwner;
        addBlockSlot(crafting.resultSlot(player, RESULT_X, RESULT_Y));
        for (int i = 0; i < StorageCrafting.SIZE; i++) {
            addBlockSlot(crafting.tableSlot(i, TABLE_X + i % StorageCrafting.WIDTH * SLOT_SIZE,
                    TABLE_Y + i / StorageCrafting.WIDTH * SLOT_SIZE));
        }
        addPlayerInventory(inventory, INVENTORY_X, INVENTORY_Y);
        firstExport = slots.size();
        for (int i = 0; i < StorageExports.SIZE; i++) {
            addSlot(new ModelSlot(exports, i, INVENTORY_X + i * SLOT_SIZE, EXPORTS_Y));
        }
        showExports();
    }

    private static ContainerLevelAccess accessTo(@Nullable ActiveFormation formation, Level level) {
        return formation == null ? ContainerLevelAccess.NULL
                : ContainerLevelAccess.create(level, formation.shape().core());
    }

    /** Opens the menu of a running formation. */
    public static void open(ActiveFormation formation, ServerPlayer player) {
        boolean canTurnOff = FormationFriends.hasRight(formation, player, GuestRight.COMMAND);
        boolean isOwner = formation.canBeUsedBy(player);
        player.openMenu(new SimpleMenuProvider(
                (id, inventory, user) -> new StorageMenu(id, inventory, formation, canTurnOff, isOwner),
                formation.displayName()), buf -> buf.writeBoolean(canTurnOff).writeBoolean(isOwner));
    }

    // CONTENTS

    /** The chests as they are now, or {@code null} on the client and once the formation is off. */
    @Nullable
    StorageContents contents() {
        return formation != null && formation.isActive() && player.level() instanceof ServerLevel
                ? StorageContents.of(formation).with(annexes) : null;
    }

    /** To call when the player used the chests: the owner learns from it, and the list is sent again. */
    void onUsed() {
        formation.onUsed();
        nextRefresh = 0;
    }

    /** To call when the player got something out of the chests. */
    void onTaken(ItemStack stack) {
        LogTakingsEffect.write(formation, player, stack);
    }

    /** Also sends the contents of the chests, at most once per tick: the game calls this for each stack it moves. */
    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        long time = player.level().getGameTime();
        if (annexes != null && time != lastTick) {
            lastTick = time;
            if (annexes.tick()) {
                nextRefresh = Math.min(nextRefresh, lastRefresh + ANNEX_INTERVAL);
            }
        }
        if (player instanceof ServerPlayer serverPlayer && time >= nextRefresh && time != lastRefresh) {
            lastRefresh = time;
            nextRefresh = time + REFRESH_INTERVAL;
            showExports();
            sendContents(serverPlayer);
        }
    }

    /** Sends what changed since the last time. */
    private void sendContents(ServerPlayer receiver) {
        StorageContents contents = contents();
        if (contents == null) {
            return;
        }
        Object2IntMap<ItemStack> counts = contents.counts();
        List<StoredItem> changes = new ArrayList<>();
        for (Object2IntMap.Entry<ItemStack> entry : counts.object2IntEntrySet()) {
            if (items.getInt(entry.getKey()) != entry.getIntValue()) {
                changes.add(new StoredItem(entry.getKey(), entry.getIntValue()));
            }
        }
        for (ItemStack known : items.keySet()) {
            if (!counts.containsKey(known)) {
                changes.add(new StoredItem(known, 0));
            }
        }
        int free = contents.freeSlots();
        if (!changes.isEmpty() || contents.chestCount() != chestCount || free != freeSlots) {
            update(changes, contents.chestCount(), free);
            PacketDistributor.sendToPlayer(receiver,
                    new StorageContentsPayload(containerId, changes, chestCount, free));
        }
    }

    /** Applies changes to the list of items. A count of 0 removes the item. */
    public void update(List<StoredItem> changes, int newChestCount, int newFreeSlots) {
        for (StoredItem change : changes) {
            if (change.count() == 0) {
                items.removeInt(change.item());
            } else {
                items.put(change.item(), change.count());
            }
        }
        chestCount = newChestCount;
        freeSlots = newFreeSlots;
        version++;
    }

    public List<StoredItem> items() {
        return items.object2IntEntrySet().stream()
                .map(entry -> new StoredItem(entry.getKey(), entry.getIntValue())).toList();
    }

    public int version() {
        return version;
    }

    /** Number of linked chests, or -1 while unknown. */
    public int chestCount() {
        return chestCount;
    }

    public int freeSlots() {
        return freeSlots;
    }

    /** Whether the player may turn the formation off. */
    public boolean canTurnOff() {
        return canTurnOff;
    }

    // EXPORTS

    /** A slot that shows an item without holding it: {@link #clicked} does the rest. */
    private static final class ModelSlot extends Slot {
        ModelSlot(Container models, int slot, int x, int y) {
            super(models, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }

    /** Whether the player may choose what goes out. */
    public boolean canExport() {
        return isOwner;
    }

    /** Another player may have changed them. */
    private void showExports() {
        if (formation != null && formation.isActive()) {
            List<ItemStack> models = StorageExports.of(formation);
            for (int i = 0; i < models.size(); i++) {
                exports.setItem(i, models.get(i));
            }
        }
    }

    /** A click on an export copies the item in hand there, or empties it. */
    @Override
    public void clicked(int slot, int button, ClickType type, Player user) {
        if (slot < firstExport) {
            super.clicked(slot, button, type, user);
        } else if (type == ClickType.PICKUP && isOwner) {
            exports.setItem(slot - firstExport, getCarried().copyWithCount(1));
            if (formation != null && formation.isActive() && stillValid(user)) {
                StorageExports.set(formation, slot - firstExport, getCarried());
            }
        }
    }

    // ACTIONS (server)

    /** Does what the client asks. The item only tells which one to take: it is never given itself. */
    public void handle(StorageAction action, ItemStack item) {
        StorageContents contents = contents();
        if (contents == null || player.isSpectator() || !stillValid(player)) {
            return;
        }
        boolean done = switch (action) {
            case TAKE_STACK, TAKE_HALF -> takeInHand(contents, item, action == StorageAction.TAKE_HALF);
            case TAKE_TO_INVENTORY -> takeToInventory(contents, item);
            case STORE_ALL -> storeFromHand(contents, getCarried().getCount());
            case STORE_ONE -> storeFromHand(contents, 1);
        };
        if (done) {
            onUsed();
        }
        broadcastChanges();
    }

    private boolean takeInHand(StorageContents contents, ItemStack item, boolean half) {
        if (item.isEmpty() || !getCarried().isEmpty()) {
            return false;
        }
        int stack = Math.min(contents.count(item), item.getMaxStackSize());
        setCarried(contents.take(item, half ? (stack + 1) / 2 : stack));
        onTaken(getCarried());
        return !getCarried().isEmpty();
    }

    private boolean takeToInventory(StorageContents contents, ItemStack item) {
        if (item.isEmpty()) {
            return false;
        }
        ItemStack stack = item.copyWithCount(item.getMaxStackSize());
        ItemStack taken = contents.take(item, stack.getCount() - giveTo(player, stack, true).getCount());
        onTaken(taken);
        giveTo(player, taken, false);
        return !taken.isEmpty();
    }

    private boolean storeFromHand(StorageContents contents, int amount) {
        ItemStack carried = getCarried();
        if (carried.isEmpty()) {
            return false;
        }
        int stored = amount - contents.store(carried.copyWithCount(amount)).getCount();
        carried.shrink(stored);
        return stored > 0;
    }

    /** Puts a stack in the player's inventory. Returns what does not fit. */
    static ItemStack giveTo(Player player, ItemStack stack, boolean simulate) {
        IItemHandler inventory = new PlayerMainInvWrapper(player.getInventory());
        return ItemHandlerHelper.insertItemStacked(inventory, stack, simulate);
    }

    @Override
    public boolean clickMenuButton(Player user, int button) {
        if (!(user instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        switch (button) {
            case BUTTON_CLEAR_TABLE -> storeSlots(1, 1 + StorageCrafting.SIZE);
            case BUTTON_SORT -> sort();
            case BUTTON_TURN_OFF -> formation.toggle(serverPlayer);
            case BUTTON_FORMATION -> FormationCenter.runnerAt(player.level(), formation.shape().core())
                    .ifPresent(runner -> FormationMenu.open(runner, serverPlayer));
            default -> {
                return false;
            }
        }
        return true;
    }

    private void sort() {
        if (formation.isActive() && StorageSorter.sort(
                StorageNetwork.findClosed((ServerLevel) player.level(), StorageNetwork.zoneOf(formation)))) {
            onUsed();
        }
    }

    /** Shift-click: crafts a stack, or sends the items of the slot to the chests. */
    @Override
    public ItemStack quickMoveStack(Player user, int index) {
        if (user instanceof ServerPlayer) {
            if (index == RESULT_SLOT) {
                crafting.craftStack(user);
            } else {
                storeSlots(index, index + 1);
            }
        }
        return ItemStack.EMPTY; // All is done at once: the game must not try again
    }

    private void storeSlots(int from, int to) {
        StorageContents contents = contents();
        if (contents == null) {
            return;
        }
        for (Slot slot : slots.subList(from, to)) {
            ItemStack stack = slot.getItem();
            ItemStack rest = contents.store(stack);
            if (rest.getCount() < stack.getCount()) {
                slot.setByPlayer(rest);
                onUsed();
            }
        }
    }

    // CRAFTING TABLE

    @Override
    public void slotsChanged(Container container) {
        crafting.updateResult();
    }

    /** Double-click does not gather the result of the recipe. */
    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.index != RESULT_SLOT && super.canTakeItemForPickAll(stack, slot);
    }

    // CLOSING

    @Override
    public boolean stillValid(Player user) {
        return super.stillValid(user) && (formation == null || formation.isActive()
                && FormationFriends.hasRight(formation, user, GuestRight.STORAGE));
    }

    @Override
    public void removed(Player user) {
        super.removed(user);
        if (user instanceof ServerPlayer serverPlayer) {
            crafting.giveBack(serverPlayer, contents());
        }
    }
}
