package net.ctd.ctdmod.client.formation;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.page.PageSign;
import net.ctd.ctdmod.client.ui.CTDContainerScreen;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiButton;
import net.ctd.ctdmod.client.ui.widget.UiItem;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiTextField;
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

    // Main part
    private static final int MAIN_WIDTH = 184;
    private static final int HEIGHT = 235;
    private static final int MARGIN = 8;
    private static final int HEADER_Y = 2;
    /** Of the line under the titles. */
    private static final int RULE_Y = 19;
    private static final int SEARCH_X = 74;
    private static final int SEARCH_WIDTH = 60;
    private static final int SEARCH_MAX_LENGTH = 50;
    private static final int SORT_X = 137;
    private static final int SORT_WIDTH = 47;
    private static final int GRID_Y = 22;
    private static final int EXPORT_ICON_X = 173;
    private static final int EXPORT_ICON_Y = 134;

    // Crafting part
    private static final int CRAFT_X = 196;
    private static final int CRAFT_WIDTH = 80;
    private static final int CRAFT_TITLE_Y = 6;
    private static final int ARROW_Y = 76;
    private static final int ARROW_SIDE = 9;
    private static final int RESULT_Y = 88;
    private static final int RESULT_SIZE = 24;
    private static final int CLEAR_Y = 115;
    private static final int CLEAR_WIDTH = 54;
    private static final int COUNTS_Y = 135;
    private static final int BUTTON_GAP = 3;
    private static final int LINE_GAP = 2;

    private Sort sort = Sort.QUANTITY;
    private EditBox search;
    private StorageGrid grid;
    /** What the grid shows, and the version of the menu it comes from. */
    private List<StoredItem> shown = List.of();
    private int shownVersion = -1;

    public StorageScreen(StorageMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, CRAFT_X + CRAFT_WIDTH, HEIGHT);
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
        UiTextField field = Page.field(font, SEARCH_WIDTH, text("search"), SEARCH_MAX_LENGTH);
        search = addWidget(field.box());
        addInPanel(field, SEARCH_X, HEADER_Y);
        search.setValue(searched);
        search.setResponder(value -> showFromTop());

        addInPanel(Page.bigTitle(title), MARGIN, HEADER_Y);
        addInPanel(Page.title(text("crafting")).wrap(CRAFT_WIDTH).centered(), CRAFT_X, CRAFT_TITLE_Y);
        addInPanel(UiContainer.column(LINE_GAP, countLabel(() -> text("chests", menu.chestCount())),
                countLabel(() -> text("free", menu.freeSlots()))).visibleWhen(() -> menu.chestCount() >= 0),
                CRAFT_X, COUNTS_Y + 6);
        grid = addInPanel(new StorageGrid(this::shownItems, this::emptyMessage,
                () -> !menu.getCarried().isEmpty(), this::onItemClicked), MARGIN, GRID_Y);
        addInPanel(Page.button(SORT_WIDTH, () -> sort.label(), () -> {
            sort = sort.next();
            showFromTop();
        }), SORT_X, HEADER_Y).tooltip(text("sort.tip"));
        addInPanel(Page.button(CLEAR_WIDTH, text("clear"),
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

    private static UiLabel countLabel(Supplier<Component> count) {
        return Page.note(count).color(UiTheme.TEXT_HINT).wrap(CRAFT_WIDTH).centered();
    }

    /** @param row counted from the bottom */
    private UiButton addSideButton(String key, int menuButton, int row) {
        return addInPanel(Page.button(CRAFT_WIDTH, text(key), () -> pressMenuButton(menuButton)),
                CRAFT_X, HEIGHT - Page.BUTTON_HEIGHT - row * (Page.BUTTON_HEIGHT + BUTTON_GAP));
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

    /** The page replaces the dark veil of the screens with an inventory. */
    @Override
    public void renderTransparentBackground(GuiGraphics graphics) {
        renderBlurredBackground(minecraft.getTimer().getGameTimeDeltaPartialTick(false));
        Page.night(graphics, width, height);
    }

    @Override
    protected void drawPanels(GuiGraphics graphics) {
        drawRule(graphics, MARGIN, RULE_Y, MAIN_WIDTH - MARGIN, UiTheme.BORDER_FAINT);
        drawRule(graphics, CRAFT_X, RULE_Y, CRAFT_WIDTH, UiTheme.BORDER_FAINT);
        drawRule(graphics, CRAFT_X, COUNTS_Y, CRAFT_WIDTH, UiTheme.PANEL_BORDER);
        int middle = leftPos + CRAFT_X + CRAFT_WIDTH / 2;
        PageSign.Sign.ARROW.down().draw(graphics, middle, topPos + ARROW_Y + ARROW_SIDE / 2f, ARROW_SIDE,
                UiTheme.TEXT_TITLE);
        UiTheme.drawFrame(graphics, middle - RESULT_SIZE / 2, topPos + RESULT_Y, RESULT_SIZE, RESULT_SIZE,
                UiTheme.BORDER, UiTheme.SLOT_BACKGROUND);
    }

    private void drawRule(GuiGraphics graphics, int x, int y, int width, int color) {
        graphics.fill(leftPos + x, topPos + y, leftPos + x + width, topPos + y + 1, color);
    }

    /** The titles are elements of the page. */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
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
