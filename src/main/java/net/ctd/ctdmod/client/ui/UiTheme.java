package net.ctd.ctdmod.client.ui;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Colours and frame drawing shared by every screen of the mod, so that they all look alike.
 * Change the look of the whole mod here.
 */
public final class UiTheme {
    // Panels and frames (dark wood and gold, xianxia style)
    public static final int PANEL_BACKGROUND = 0xCC140F0A;
    public static final int FRAME = 0xFF2A2118;
    public static final int BORDER = 0xFFC9A45C;
    public static final int BORDER_DARK = 0xFF6E5530;

    // Texts
    public static final int TEXT = 0xFFF2E6C9;
    public static final int TEXT_TITLE = 0xFFE8C26E;
    public static final int TEXT_HINT = 0xFFB0A588;

    // States
    public static final int COLD = 0xFF2E5C9E;
    public static final int COLD_TEXT = 0xFF6FA8F0;
    public static final int GOOD = 0xFF3FBF5A;
    public static final int GOOD_TEXT = 0xFF7BE38F;
    public static final int DANGER = 0xFFB8322A;
    public static final int DANGER_TEXT = 0xFFFF6A55;
    public static final int WARNING = 0xFFFF8A3D;
    public static final int HIGHLIGHT = 0xFFFFF4D6;
    public static final int PROGRESS_TOP = 0xFFF5D36B;
    public static final int PROGRESS_BOTTOM = 0xFFC9A45C;

    // Slots and buttons
    public static final int SLOT_BORDER = 0xFF4A3A24;
    public static final int SLOT_BACKGROUND = 0xFF1E1710;
    public static final int BUTTON = 0xFF3A2D1C;
    public static final int BUTTON_HOVER = 0xFF5A4528;
    public static final int BUTTON_DISABLED = 0xFF241C13;
    public static final int TEXT_DISABLED = 0xFF6E6452;

    /** Line height of the vanilla font. */
    public static final int LINE_HEIGHT = 9;

    private UiTheme() {
    }

    /** Draws a filled frame: a 1-pixel border around a background. */
    public static void drawFrame(GuiGraphics graphics, int x, int y, int width, int height, int border, int background) {
        graphics.fill(x, y, x + width, y + height, border);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, background);
    }

    /** Draws the standard panel of the mod: dark background, gold border with darker corners. */
    public static void drawPanel(GuiGraphics graphics, int x, int y, int width, int height) {
        drawFrame(graphics, x, y, width, height, BORDER, PANEL_BACKGROUND);
        graphics.fill(x, y, x + 2, y + 2, BORDER_DARK);
        graphics.fill(x + width - 2, y, x + width, y + 2, BORDER_DARK);
        graphics.fill(x, y + height - 2, x + 2, y + height, BORDER_DARK);
        graphics.fill(x + width - 2, y + height - 2, x + width, y + height, BORDER_DARK);
    }

    /** Draws the 18×18 frame under an item slot (the slot's item is 16×16, one pixel inside). */
    public static void drawSlot(GuiGraphics graphics, int x, int y) {
        drawFrame(graphics, x, y, 18, 18, SLOT_BORDER, SLOT_BACKGROUND);
    }

    /** Draws a button background. */
    public static void drawButton(GuiGraphics graphics, int x, int y, int width, int height, boolean hovered,
            boolean enabled) {
        int fill = !enabled ? BUTTON_DISABLED : hovered ? BUTTON_HOVER : BUTTON;
        drawFrame(graphics, x, y, width, height, enabled ? BORDER : BORDER_DARK, fill);
        // Light top edge for a slight relief
        graphics.fill(x + 1, y + 1, x + width - 1, y + 2, enabled ? 0x33FFFFFF : 0x11FFFFFF);
    }

    /** Halves the brightness of a colour, keeping its alpha. */
    public static int darken(int color) {
        int a = color & 0xFF000000;
        int r = ((color >> 16) & 0xFF) / 2;
        int g = ((color >> 8) & 0xFF) / 2;
        int b = (color & 0xFF) / 2;
        return a | (r << 16) | (g << 8) | b;
    }
}
