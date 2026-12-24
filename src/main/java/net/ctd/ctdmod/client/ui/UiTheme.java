package net.ctd.ctdmod.client.ui;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Colours and frame drawing shared by every screen of the mod, so that they all look alike.
 * Change the look of the whole mod here.
 */
public final class UiTheme {
    // Panels and frames (translucent night blue, thin gold line)
    public static final int PANEL_BACKGROUND = 0xC80A0E26;
    public static final int PANEL_BORDER = 0x55C9A45C;
    public static final int FRAME = 0xFF141A3A;
    public static final int BORDER = 0xFFC9A45C;
    public static final int BORDER_FAINT = 0x70C9A45C;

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
    public static final int PROGRESS = 0xFFF0C468;
    /** Empty part of a gauge. */
    public static final int RAIL = 0x40FFFFFF;

    // Slots and buttons
    public static final int SLOT_BORDER = 0x40C9A45C;
    public static final int SLOT_BACKGROUND = 0x66000000;
    public static final int BUTTON = 0xA0202A58;
    public static final int BUTTON_HOVER = 0xC0344284;
    public static final int BUTTON_DISABLED = 0x60161A30;
    public static final int TEXT_DISABLED = 0xFF6E6452;

    /** Line height of the vanilla font. */
    public static final int LINE_HEIGHT = 9;

    private UiTheme() {
    }

    /** Draws a filled frame: a 1-pixel border around a background. */
    public static void drawFrame(GuiGraphics graphics, int x, int y, int width, int height, int border, int background) {
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, background);
        graphics.renderOutline(x, y, width, height, border);
    }

    /** Draws the standard panel of the mod: translucent night blue with a faint gold line. */
    public static void drawPanel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, PANEL_BACKGROUND);
        graphics.renderOutline(x, y, width, height, PANEL_BORDER);
    }

    /** Draws the 18×18 frame under an item slot (the slot's item is 16×16, one pixel inside). */
    public static void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_BACKGROUND);
        graphics.renderOutline(x, y, 18, 18, SLOT_BORDER);
    }

    /** Draws a button background. */
    public static void drawButton(GuiGraphics graphics, int x, int y, int width, int height, boolean hovered,
            boolean enabled) {
        int fill = !enabled ? BUTTON_DISABLED : hovered ? BUTTON_HOVER : BUTTON;
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, fill);
        graphics.renderOutline(x, y, width, height, hovered ? BORDER : PANEL_BORDER);
    }
}
