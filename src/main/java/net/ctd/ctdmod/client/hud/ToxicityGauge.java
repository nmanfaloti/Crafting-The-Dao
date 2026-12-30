package net.ctd.ctdmod.client.hud;

import net.ctd.ctdmod.client.CTDClientState;
import net.ctd.ctdmod.client.ui.SlantPainter;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiBlade;
import net.ctd.ctdmod.toxicity.ToxicitySettings;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * The toxicity: a pill, and a small gauge with a line at each threshold. Past the first one a sign of danger goes over the pill; when one is
 * passed, what it does is written for a moment in place of the gauge.
 */
public final class ToxicityGauge {
    private static final float ICON = 9;
    /** The picture of the pill leaves room for the sign of danger: this puts it back in the middle when it is alone. */
    private static final float ALONE = ICON * 0.1f;
    private static final float APART = 3;
    private static final float LENGTH = 32;
    private static final float HEIGHT = 2;
    private static final float EDGE = 0.4f;
    /** Width of the line of a threshold. */
    private static final float MARK = 0.7f;
    private static final int MARK_COLOR = 0xFF0C0C1A;
    /** From the top of a line to the middle of its small letters. */
    private static final float TEXT_MIDDLE = 5;
    private static final int TOLD_MS = 4000;
    /** Under this opacity the game draws a text opaque. */
    private static final float READABLE = 0.05f;
    private static final int UNTINTED = 0xFFFFFFFF;

    /** How bad it is, from the least. */
    private enum Level {
        HARMLESS(0xFF84C45C, 0xFFC4EC9C, null),
        WEAKER_PILLS(0xFFD8BE3C, 0xFFF8EC9C, "hud.ctdmod.toxicity.weaker"),
        SLOWER_MEDITATION(0xFFE4702E, 0xFFFFB484, "hud.ctdmod.toxicity.slower"),
        DEVIATED(0xFFE04FA8, 0xFFFFA8DC, "hud.ctdmod.toxicity.deviated");

        private final SlantPainter.Look look;
        private final String effect;

        Level(int color, int light, String effect) {
            this.look = new SlantPainter.Look(color, light);
            this.effect = effect;
        }

        private static Level now() {
            float toxicity = CTDClientState.toxicity();
            return CTDClientState.isQiDeviated() ? DEVIATED : toxicity >= ToxicitySettings.SLOWER_MEDITATION ? SLOWER_MEDITATION
                    : toxicity >= ToxicitySettings.WEAKER_PILLS ? WEAKER_PILLS : HARMLESS;
        }
    }

    private static Level last = Level.HARMLESS;
    private static long passedAt = Long.MIN_VALUE / 2;

    private ToxicityGauge() {
    }

    /** That of how bad it is now. */
    public static int color() {
        return Level.now().look.color();
    }

    public static boolean isNeeded() {
        return CTDClientState.toxicity() > 0;
    }

    /** With its right end there. */
    public static void drawBefore(GuiGraphics graphics, float right, float middle, float alpha) {
        draw(graphics, right - follow(), middle, alpha);
    }

    /** In the middle of the room there is from one place to the other. */
    static void drawBetween(GuiGraphics graphics, float left, float right, float middle) {
        draw(graphics, Math.max(left, (left + right - follow()) / 2), middle, 1);
    }

    /** Notes the threshold just passed, if any, and tells the width all of it takes now. */
    private static float follow() {
        Level level = Level.now();
        if (level.compareTo(last) > 0) {
            passedAt = Util.getMillis();
        }
        last = level;
        return ICON + APART + (isTold() ? font().width(effect()) : LENGTH);
    }

    private static void draw(GuiGraphics graphics, float x, float middle, float alpha) {
        if (!isNeeded()) {
            return;
        }
        int color = UiSkin.fade(last.look.color(), alpha);
        float after = x + ICON + APART;
        if (!isTold()) {
            gauge(graphics, after, middle - HEIGHT / 2, alpha);
        } else if (alpha > READABLE) {
            graphics.drawString(font(), effect().getVisualOrderText(), after, middle - TEXT_MIDDLE, UiSkin.fade(last.look.light(), alpha), true);
        }
        boolean harmless = last == Level.HARMLESS;
        float pill = harmless ? ALONE : 0;
        UiSkin.motif(graphics, UiSkin.Motif.TOXIC_PILL, x + ICON / 2 + pill, middle + pill, ICON, ICON, color);
        if (!harmless) {
            UiSkin.motif(graphics, UiSkin.Motif.DANGER, x + ICON / 2, middle, ICON, ICON, UiSkin.fade(UNTINTED, alpha));
        }
    }

    private static void gauge(GuiGraphics graphics, float x, float y, float alpha) {
        SlantPainter painter = new SlantPainter(graphics, x, y, LENGTH, HEIGHT, 0, false);
        painter.frame(UiSkin.fade(UiTheme.BORDER, alpha), EDGE);
        int empty = UiSkin.fade(UiBlade.EMPTY, alpha);
        painter.slab(0, 1, 0, 1, empty, empty);
        painter.fill(0, Mth.clamp(CTDClientState.toxicity() / ToxicitySettings.MAX, 0, 1), last.look, alpha);
        mark(painter, ToxicitySettings.WEAKER_PILLS, alpha);
        mark(painter, ToxicitySettings.SLOWER_MEDITATION, alpha);
        graphics.flush();
    }

    private static void mark(SlantPainter painter, float threshold, float alpha) {
        float at = threshold / ToxicitySettings.MAX;
        float half = MARK / LENGTH / 2;
        int color = UiSkin.fade(threshold > CTDClientState.toxicity() ? UiTheme.BORDER : MARK_COLOR, alpha);
        painter.slab(at - half, at + half, 0, 1, color, color);
    }

    private static boolean isTold() {
        return last.effect != null && Util.getMillis() - passedAt < TOLD_MS;
    }

    private static Component effect() {
        return UiSkin.texte(Component.translatable(last.effect + ".short"));
    }

    private static Font font() {
        return Minecraft.getInstance().font;
    }
}
