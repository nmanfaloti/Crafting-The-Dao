package net.ctd.ctdmod.client.formation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.formation.storage.StoredItem;
import net.ctd.ctdmod.menu.CTDMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** The items of the linked chests, in rows that scroll with the wheel or the bar. */
final class StorageGrid extends UiElement {
    static final int COLUMNS = 9;
    static final int ROWS = 6;

    /** Called with the clicked item, or {@code null} for an empty cell. */
    @FunctionalInterface
    interface ClickListener {
        void onClick(@Nullable StoredItem item, int button);
    }

    private static final int CELL = CTDMenu.SLOT_SIZE;
    private static final int ITEM_SIZE = 16;
    private static final int BAR_X = COLUMNS * CELL + 4;
    /** What can be grabbed, wider than what shows. */
    private static final int BAR_WIDTH = 10;
    private static final int BAR_SHOWN = 4;
    private static final int MIN_THUMB = 8;
    private static final int HOVER = 0x80FFFFFF;

    /** Counts are drawn over the items. */
    private static final float COUNT_Z = 200;
    /** Counts with more digits than this are drawn smaller. */
    private static final int BIG_DIGITS = 2;
    private static final float SMALL_SCALE = 2 / 3f;

    private final Supplier<List<StoredItem>> items;
    private final Supplier<Component> emptyMessage;
    private final BooleanSupplier holdsItem;
    private final ClickListener listener;
    private int firstRow;
    private boolean pressed;
    private boolean draggingBar;

    StorageGrid(Supplier<List<StoredItem>> items, Supplier<Component> emptyMessage, BooleanSupplier holdsItem,
            ClickListener listener) {
        this.items = items;
        this.emptyMessage = emptyMessage;
        this.holdsItem = holdsItem;
        this.listener = listener;
        size(BAR_X + BAR_WIDTH, ROWS * CELL);
    }

    void scrollToTop() {
        firstRow = 0;
    }

    // DRAWING

    @Override
    public void render(UiContext context) {
        if (draggingBar) {
            dragBar(context.mouseY());
        }
        firstRow = Mth.clamp(firstRow, 0, maxFirstRow());
        List<StoredItem> shown = items.get();
        for (int cell = 0; cell < ROWS * COLUMNS; cell++) {
            int cellX = x() + cell % COLUMNS * CELL;
            int cellY = y() + cell / COLUMNS * CELL;
            UiTheme.drawSlot(context.graphics(), cellX, cellY);
            int index = firstRow * COLUMNS + cell;
            if (index < shown.size()) {
                drawItem(context, shown.get(index), cellX + 1, cellY + 1);
            }
            if (cell == cellAt(context.mouseX(), context.mouseY())) {
                context.graphics().fill(cellX + 1, cellY + 1, cellX + 1 + ITEM_SIZE, cellY + 1 + ITEM_SIZE, HOVER);
            }
        }
        if (shown.isEmpty()) {
            drawEmptyMessage(context);
        }
        drawBar(context.graphics());
    }

    /** Hides the middle rows, so that the text can be read. */
    private void drawEmptyMessage(UiContext context) {
        int messageY = y() + (ROWS / 2 - 1) * CELL;
        UiTheme.drawFrame(context.graphics(), x(), messageY, COLUMNS * CELL, 2 * CELL, UiTheme.SLOT_BORDER,
                UiTheme.SLOT_BACKGROUND);
        context.graphics().drawCenteredString(context.font(), Page.small(emptyMessage.get()), x() + COLUMNS * CELL / 2,
                messageY + CELL - UiTheme.LINE_HEIGHT / 2, UiTheme.TEXT_HINT);
    }

    private static void drawItem(UiContext context, StoredItem stored, int itemX, int itemY) {
        GuiGraphics graphics = context.graphics();
        Font font = context.font();
        graphics.renderItem(stored.item(), itemX, itemY);
        graphics.renderItemDecorations(font, stored.item(), itemX, itemY, ""); // Wear of tools, without the count
        if (stored.count() == 1) {
            return;
        }
        String count = shortCount(stored.count());
        float scale = count.length() > BIG_DIGITS ? SMALL_SCALE : 1;
        graphics.pose().pushPose();
        graphics.pose().translate(itemX + ITEM_SIZE + 1 - font.width(count) * scale,
                itemY + ITEM_SIZE + 1 - (UiTheme.LINE_HEIGHT - 1) * scale, COUNT_Z);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, count, 0, 0, 0xFFFFFFFF, true);
        graphics.pose().popPose();
    }

    /** A count in at most four characters, rounded down: 999, 1.2k, 15k, 1.5M. */
    static String shortCount(int count) {
        if (count < 1_000) {
            return Integer.toString(count);
        }
        boolean millions = count >= 1_000_000;
        int unit = millions ? 1_000_000 : 1_000;
        String suffix = millions ? "M" : "k";
        return count / unit >= 10 ? count / unit + suffix
                : String.format(Locale.ROOT, "%d.%d%s", count / unit, count % unit * 10L / unit, suffix);
    }

    private void drawBar(GuiGraphics graphics) {
        if (maxFirstRow() > 0) {
            int barX = x() + BAR_X;
            int thumbY = y() + (height - thumbHeight()) * firstRow / maxFirstRow();
            graphics.fill(barX, y(), barX + BAR_SHOWN, y() + height, UiTheme.FRAME);
            graphics.fill(barX, thumbY, barX + BAR_SHOWN, thumbY + thumbHeight(), UiTheme.BORDER);
        }
    }

    // SCROLLING

    private int rowCount() {
        return Mth.positiveCeilDiv(items.get().size(), COLUMNS);
    }

    private int maxFirstRow() {
        return Math.max(0, rowCount() - ROWS);
    }

    private int thumbHeight() {
        return Math.max(MIN_THUMB, height * ROWS / Math.max(ROWS, rowCount()));
    }

    /** Puts the middle of the thumb under the mouse. */
    private void dragBar(double mouseY) {
        double progress = (mouseY - y() - thumbHeight() / 2.0) / (height - thumbHeight());
        firstRow = (int) Math.round(Mth.clamp(progress, 0, 1) * maxFirstRow());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isMouseOver(mouseX, mouseY)) {
            return false;
        }
        firstRow = Mth.clamp(firstRow - (int) Math.signum(scrollY), 0, maxFirstRow());
        return true;
    }

    // MOUSE

    /** The cell under the mouse, or -1. */
    private int cellAt(double mouseX, double mouseY) {
        if (!isMouseOver(mouseX, mouseY) || mouseX >= x() + COLUMNS * CELL) {
            return -1;
        }
        return (int) (mouseY - y()) / CELL * COLUMNS + (int) (mouseX - x()) / CELL;
    }

    @Nullable
    private StoredItem itemAt(double mouseX, double mouseY) {
        int cell = cellAt(mouseX, mouseY);
        int index = firstRow * COLUMNS + cell;
        return cell >= 0 && index < items.get().size() ? items.get().get(index) : null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!isMouseOver(mouseX, mouseY)) {
            return false;
        }
        pressed = true;
        if (cellAt(mouseX, mouseY) >= 0) {
            listener.onClick(itemAt(mouseX, mouseY), button);
        } else {
            draggingBar = mouseX >= x() + BAR_X;
        }
        return true;
    }

    /** Also uses the release of its clicks, which the screen would take for a click on a slot. */
    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        boolean used = pressed;
        pressed = false;
        draggingBar = false;
        return used;
    }

    @Nullable
    @Override
    public List<Component> tooltipAt(double mouseX, double mouseY) {
        StoredItem stored = itemAt(mouseX, mouseY);
        if (stored == null || holdsItem.getAsBoolean()) {
            return null;
        }
        List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), stored.item()));
        lines.add(Component.translatable("gui.ctdmod.storage.count", String.format("%,d", stored.count()))
                .withColor(UiTheme.TEXT_TITLE));
        return lines;
    }
}
