package net.ctd.ctdmod.client.formation;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.client.ui.CTDContainerScreen;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiButton;
import net.ctd.ctdmod.client.ui.widget.UiItem;
import net.ctd.ctdmod.formation.storage.StorageAction;
import net.ctd.ctdmod.formation.storage.StoredItem;
import net.ctd.ctdmod.menu.StorageMenu;
import net.ctd.ctdmod.network.StorageActionPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/** Screen of a Storage formation: the items of its chests with a search and a sort, and a crafting table. */
public class StorageScreen extends CTDContainerScreen<StorageMenu> {
    private enum Sort {
        QUANTITY(Comparator.comparingInt(StoredItem::count).reversed().thenComparing(StorageScreen::nameOf)),
        NAME(Comparator.comparing(StorageScreen::nameOf));

        private final Comparator<StoredItem> order;

        Sort(Comparator<StoredItem> order) {
            this.order = order;
        }

        Component label() {
            return text("sort." + name().toLowerCase(Locale.ROOT));
        }

        Sort next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    // Main panel
    private static final int MAIN_WIDTH = 192;
    private static final int HEIGHT = 235;
    private static final int MARGIN = 8;
    private static final int HEADER_Y = 4;
    private static final int HEADER_HEIGHT = 13;
    private static final int SEARCH_X = 58;
    private static final int SEARCH_WIDTH = 74;
    private static final int SEARCH_MAX_LENGTH = 50;
    private static final int SORT_X = 135;
    private static final int SORT_WIDTH = 49;
    private static final int GRID_Y = 22;
    private static final int EXPORT_ICON_X = 173;
    private static final int EXPORT_ICON_Y = 134;

    // Crafting panel
    private static final int CRAFT_X = 196;
    private static final int CRAFT_WIDTH = 80;
    private static final int CRAFT_HEIGHT = 132;
    private static final int ARROW_Y = 77;
    private static final int RESULT_Y = 88;
    private static final int RESULT_SIZE = 24;
    private static final int CLEAR_Y = 115;
    private static final int CLEAR_WIDTH = 54;
    private static final int COUNTS_Y = 135;
    private static final int COUNTS_HEIGHT = 30;
    private static final int BUTTON_HEIGHT = 16;
    private static final int BUTTON_GAP = 3;

    private Sort sort = Sort.QUANTITY;
    private EditBox search;
    private StorageGrid grid;
    /** What the grid shows, and the version of the menu it comes from. */
    private List<StoredItem> shown = List.of();
    private int shownVersion = -1;

    public StorageScreen(StorageMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, CRAFT_X + CRAFT_WIDTH, HEIGHT);
        titleLabelX = MARGIN;
        titleLabelY = HEADER_Y + 3;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.ctdmod.storage." + key, args);
    }

    private static String nameOf(StoredItem stored) {
        return stored.item().getHoverName().getString().toLowerCase(Locale.ROOT);
    }

    // ELEMENTS

    @Override
    protected void build() {
        String searched = search == null ? "" : search.getValue();
        search = addRenderableWidget(new EditBox(font, leftPos + SEARCH_X + 4, topPos + HEADER_Y + 3,
                SEARCH_WIDTH - 6, UiTheme.LINE_HEIGHT, text("search")));
        search.setBordered(false);
        search.setMaxLength(SEARCH_MAX_LENGTH);
        search.setTextColor(UiTheme.TEXT);
        search.setHint(text("search").copy().withColor(UiTheme.TEXT_HINT));
        search.setValue(searched);
        search.setResponder(value -> showFromTop());

        grid = addInPanel(new StorageGrid(this::shownItems, this::emptyMessage,
                () -> !menu.getCarried().isEmpty(), this::onItemClicked), MARGIN, GRID_Y);
        addInPanel(new UiButton(SORT_WIDTH, HEADER_HEIGHT, () -> sort.label(), () -> {
            sort = sort.next();
            showFromTop();
        }), SORT_X, HEADER_Y).tooltip(text("sort.tip"));
        addInPanel(new UiButton(CLEAR_WIDTH, HEADER_HEIGHT, text("clear"),
                () -> pressMenuButton(StorageMenu.BUTTON_CLEAR_TABLE)),
                CRAFT_X + (CRAFT_WIDTH - CLEAR_WIDTH) / 2, CLEAR_Y).tooltip(text("clear.tip"));
        addInPanel(UiItem.of(new ItemStack(Items.HOPPER)), EXPORT_ICON_X, EXPORT_ICON_Y)
                .tooltip(() -> List.of(text("exports"), text(menu.canExport() ? "exports.tip" : "exports.denied")));
        addSideButton("sort_chests", StorageMenu.BUTTON_SORT, 2).tooltip(text("sort_chests.tip"));
        addSideButton("formation", StorageMenu.BUTTON_FORMATION, 1).tooltip(text("formation.tip"));
        UiButton turnOff = addSideButton("turn_off", StorageMenu.BUTTON_TURN_OFF, 0);
        turnOff.color(UiTheme.DANGER_TEXT).enabledWhen(menu::canTurnOff);
        turnOff.tooltip(() -> menu.canTurnOff() ? List.of() : List.of(text("turn_off.denied")));
    }

    /** @param row counted from the bottom */
    private UiButton addSideButton(String key, int menuButton, int row) {
        return addInPanel(new UiButton(CRAFT_WIDTH, BUTTON_HEIGHT, text(key), () -> pressMenuButton(menuButton)),
                CRAFT_X, HEIGHT - BUTTON_HEIGHT - row * (BUTTON_HEIGHT + BUTTON_GAP));
    }

    private void pressMenuButton(int button) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    // ITEMS

    private void showFromTop() {
        shownVersion = -1;
        grid.scrollToTop();
    }

    /** The items that match the search, sorted. Only computed again when something changes. */
    private List<StoredItem> shownItems() {
        if (shownVersion != menu.version()) {
            shownVersion = menu.version();
            String searched = search.getValue().strip().toLowerCase(Locale.ROOT);
            shown = menu.items().stream().filter(stored -> nameOf(stored).contains(searched)).sorted(sort.order)
                    .toList();
        }
        return shown;
    }

    private Component emptyMessage() {
        if (menu.chestCount() < 0) {
            return Component.empty(); // Not received yet
        }
        if (menu.chestCount() == 0) {
            return text("no_chest");
        }
        return text(menu.items().isEmpty() ? "no_item" : "no_match");
    }

    private void onItemClicked(@Nullable StoredItem stored, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT && button != InputConstants.MOUSE_BUTTON_RIGHT) {
            return;
        }
        boolean left = button == InputConstants.MOUSE_BUTTON_LEFT;
        if (!menu.getCarried().isEmpty()) {
            send(left ? StorageAction.STORE_ALL : StorageAction.STORE_ONE, ItemStack.EMPTY);
        } else if (stored != null) {
            StorageAction take = left ? StorageAction.TAKE_STACK : StorageAction.TAKE_HALF;
            send(hasShiftDown() ? StorageAction.TAKE_TO_INVENTORY : take, stored.item());
        }
    }

    private void send(StorageAction action, ItemStack item) {
        PacketDistributor.sendToServer(new StorageActionPayload(menu.containerId, action, item));
    }

    // DRAWING

    @Override
    protected void drawPanels(GuiGraphics graphics) {
        UiTheme.drawPanel(graphics, leftPos, topPos, MAIN_WIDTH, HEIGHT);
        UiTheme.drawFrame(graphics, leftPos + SEARCH_X, topPos + HEADER_Y, SEARCH_WIDTH, HEADER_HEIGHT,
                UiTheme.BORDER_FAINT, UiTheme.SLOT_BACKGROUND);
        UiTheme.drawPanel(graphics, leftPos + CRAFT_X, topPos, CRAFT_WIDTH, CRAFT_HEIGHT);
        UiTheme.drawPanel(graphics, leftPos + CRAFT_X, topPos + COUNTS_Y, CRAFT_WIDTH, COUNTS_HEIGHT);
        int middle = leftPos + CRAFT_X + CRAFT_WIDTH / 2;
        drawArrow(graphics, middle, topPos + ARROW_Y);
        UiTheme.drawFrame(graphics, middle - RESULT_SIZE / 2, topPos + RESULT_Y, RESULT_SIZE, RESULT_SIZE,
                UiTheme.BORDER, UiTheme.SLOT_BACKGROUND);
    }

    /** A small arrow pointing down, 9 pixels high. */
    private static void drawArrow(GuiGraphics graphics, int middle, int y) {
        graphics.fill(middle - 2, y, middle + 2, y + 5, UiTheme.BORDER);
        for (int row = 0; row < 4; row++) {
            graphics.fill(middle - 4 + row, y + 5 + row, middle + 4 - row, y + 6 + row, UiTheme.BORDER);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, UiTheme.TEXT_TITLE, false);
        Component crafting = text("crafting");
        graphics.drawString(font, crafting, CRAFT_X + (CRAFT_WIDTH - font.width(crafting)) / 2, titleLabelY,
                UiTheme.TEXT_TITLE, false);
        if (menu.chestCount() >= 0) {
            int middle = CRAFT_X + CRAFT_WIDTH / 2;
            drawCentered(graphics, text("chests", menu.chestCount()), middle, COUNTS_Y + 6);
            drawCentered(graphics, text("free", menu.freeSlots()), middle, COUNTS_Y + 7 + UiTheme.LINE_HEIGHT);
        }
    }

    private void drawCentered(GuiGraphics graphics, Component line, int middle, int y) {
        graphics.drawString(font, line, middle - font.width(line) / 2, y, UiTheme.TEXT_HINT, false);
    }

    // INPUT

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!search.isMouseOver(mouseX, mouseY)) {
            setFocused(null);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** While searching, the keys only write: the inventory key does not close the screen. */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (search.isFocused() && keyCode != InputConstants.KEY_ESCAPE) {
            search.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
