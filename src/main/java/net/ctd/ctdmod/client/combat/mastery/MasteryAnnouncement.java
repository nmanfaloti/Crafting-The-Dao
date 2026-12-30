package net.ctd.ctdmod.client.combat.mastery;

import java.util.Optional;

import net.ctd.ctdmod.client.combat.hud.Signs;
import net.ctd.ctdmod.client.ui.RoundPainter;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** A new level, told at the top of the screen: the sign of the style lights up, and the arc of the level closes around it. */
public final class MasteryAnnouncement {
    private static final float IN_MS = 350;
    private static final float CLOSES_MS = 700;
    private static final float LASTS_MS = 3400;
    private static final float OUT_MS = 500;
    private static final int MIDDLE = 42;
    private static final float RADIUS = 18;
    private static final float RING = 22.5f;
    private static final float WIDTH = 2.4f;
    private static final float SIGN = 27;
    private static final int GROUND = 0xE60A0E26;
    private static final int VEIL_WIDTH = 230;
    private static final int VEIL_HEIGHT = 136;
    /** Where the second veil starts, behind the words. */
    private static final int VEIL_LOW = 50;
    private static final int TITLE_TOP = 70;
    private static final int LINE_TOP = 86;
    private static final int LINE = 11;
    /** Under this opacity the game draws a text opaque. */
    private static final float READABLE = 0.05f;

    private static String style = "";
    private static MasteryLevel level = MasteryLevel.INITIATE;
    private static long since = Long.MIN_VALUE / 2;

    private MasteryAnnouncement() {
    }

    static void show(String of, MasteryLevel reached) {
        style = of;
        level = reached;
        since = Util.getMillis();
    }

    public static void render(GuiGraphics graphics, int width) {
        float age = Util.getMillis() - since;
        if (age < 0 || age > LASTS_MS) {
            return;
        }
        float in = (float) Mth.smoothstep(Mth.clamp(age / IN_MS, 0, 1));
        float alpha = in * (float) Mth.smoothstep(Mth.clamp((LASTS_MS - age) / OUT_MS, 0, 1));
        float closes = (float) Mth.smoothstep(Mth.clamp((age - IN_MS) / CLOSES_MS, 0, 1));
        float flash = Mth.clamp(1 - Math.abs(age - IN_MS - CLOSES_MS) / CLOSES_MS, 0, 1);
        float x = width / 2f;
        UiSkin.voile(graphics, (width - VEIL_WIDTH) / 2, 0, VEIL_WIDTH, VEIL_HEIGHT, alpha);
        UiSkin.voile(graphics, (width - VEIL_WIDTH) / 2, VEIL_LOW, VEIL_WIDTH, VEIL_HEIGHT - VEIL_LOW, 0.9f * alpha);
        float halo = RADIUS * (7 + 3 * flash);
        UiSkin.motif(graphics, UiSkin.Motif.GLOW, x, MIDDLE, halo, halo, UiSkin.fade(LevelRing.LIT, (0.35f + 0.45f * flash) * alpha));
        RoundPainter painter = new RoundPainter(graphics, x, MIDDLE);
        painter.disc(RADIUS, UiSkin.fade(GROUND, alpha), UiSkin.fade(GROUND, alpha));
        painter.band(RADIUS, RADIUS + 0.7f, 0, 1, UiSkin.fade(UiTheme.BORDER, alpha), UiSkin.fade(UiTheme.BORDER, alpha));
        for (MasteryLevel one : MasteryLevel.values()) {
            LevelRing.arc(painter, RING, WIDTH, one, 1, UiSkin.fade(GROUND, alpha));
            if (level.reaches(one)) {
                LevelRing.arc(painter, RING, WIDTH, one, one == level ? closes : 1, UiSkin.fade(LevelRing.LIT, alpha));
            }
        }
        painter.finish();
        Signs.draw(graphics, Signs.of(Optional.of(style)), x, MIDDLE, SIGN * (0.8f + 0.2f * in), UiSkin.fade(UiTheme.TEXT_TITLE, alpha));
        write(graphics, UiSkin.grandTitre(level.title()), x, TITLE_TOP, UiTheme.TEXT_TITLE, alpha);
        write(graphics, UiSkin.texte(MasteryWords.opens(style, level)), x, LINE_TOP, UiTheme.TEXT, alpha);
        if (level.reaches(MasteryLevel.MASTER)) {
            write(graphics, UiSkin.texte(MasteryWords.held()), x, LINE_TOP + LINE, UiTheme.TEXT_HINT, alpha);
        }
    }

    private static void write(GuiGraphics graphics, Component text, float x, int y, int color, float alpha) {
        if (alpha > READABLE) {
            Font font = Minecraft.getInstance().font;
            graphics.drawString(font, text.getVisualOrderText(), x - font.width(text) / 2f, y, UiSkin.fade(color, alpha), true);
        }
    }
}
