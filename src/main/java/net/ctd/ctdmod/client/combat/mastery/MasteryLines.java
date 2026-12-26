package net.ctd.ctdmod.client.combat.mastery;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.combat.mastery.StyleMastery;
import net.ctd.ctdmod.combat.mastery.Trial;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Over the bar of Qi during a fight: how the trial goes, and the points just earned. */
public final class MasteryLines {
    private static final int LINE = 10;
    /** Share of its time a line takes to leave, and how far it rises, in pixels. */
    private static final float LEAVES = 0.3f;
    private static final float RISES = 4;
    private static final float READABLE = 0.05f;

    private MasteryLines() {
    }

    /** @param right where the lines end, and {@code y} the top of the lowest one */
    public static void draw(GuiGraphics graphics, LocalPlayer player, Optional<String> style, float right, float y, float alpha) {
        Trial trial = style.flatMap(name -> StyleMastery.trial(player, name)).orElse(null);
        int done = style.map(MasteryNews::done).orElse(0);
        if (trial != null && done > 0) {
            write(graphics, UiSkin.titre(MasteryWords.of("trial.count", done, trial.count())), right, y, LevelRing.LIT, alpha);
            y -= LINE;
        }
        List<MasteryNews.Gain> gains = MasteryNews.gains();
        for (int i = gains.size() - 1; i >= 0; i--) {
            float age = gains.get(i).age();
            float left = Mth.clamp((1 - age) / LEAVES, 0, 1);
            write(graphics, UiSkin.texte(gains.get(i).text()), right, y - RISES * (1 - left), UiTheme.TEXT, alpha * left);
            y -= LINE;
        }
    }

    private static void write(GuiGraphics graphics, Component text, float right, float y, int color, float alpha) {
        if (alpha > READABLE) {
            Font font = Minecraft.getInstance().font;
            graphics.drawString(font, text.getVisualOrderText(), right - font.width(text), y, UiSkin.fade(color, alpha), true);
        }
    }
}
