package net.ctd.ctdmod.client.combat.hud;

import java.util.Optional;

import net.ctd.ctdmod.client.combat.mastery.LevelRing;
import net.ctd.ctdmod.client.ui.RoundPainter;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.combat.mastery.MasteryRules;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.StyleKnowledge;
import net.minecraft.util.FastColor;

/** The sign of the style one fights in, between life and Qi, and its name. */
final class SignPart implements HudPart {
    static final int GROUND = 0xE60A0E26;
    private static final int LIGHT = 0xFF5A82E6;
    /** How much of the light the disc takes in its middle. */
    private static final float DEEP = 0.3f;
    private static final float RADIUS = 13;
    private static final float EDGE = 0.7f;
    private static final float RING = 15.6f;
    private static final float RING_WIDTH = 1.2f;
    private static final int UP = 45;
    private static final float SIDE = 16;

    @Override
    public void draw(Frame frame) {
        float x = frame.middle();
        float y = frame.bottom() - UP;
        float alpha = frame.alpha();
        Optional<String> style = CombatStyles.of(frame.player());
        RoundPainter painter = new RoundPainter(frame.graphics(), x, y);
        painter.disc(RADIUS, UiSkin.fade(FastColor.ARGB32.lerp(DEEP, GROUND, LIGHT), alpha), UiSkin.fade(GROUND, alpha));
        painter.band(RADIUS, RADIUS + EDGE, 0, 1, UiSkin.fade(UiTheme.BORDER, alpha), UiSkin.fade(UiTheme.BORDER, alpha));
        style.filter(StyleKnowledge.of(frame.player())::knows).ifPresent(name -> LevelRing.draw(painter, RING, RING_WIDTH, MasteryRules.of(frame.player().registryAccess()), StyleKnowledge.of(frame.player()).progress(name), alpha));
        painter.finish();
        UiSkin.motif(frame.graphics(), UiSkin.Motif.GLOW, x, y, RADIUS * 2.4f, RADIUS * 2.4f, UiSkin.fade(LIGHT, 0.35f * alpha));
        Signs.draw(frame.graphics(), Signs.of(style), x, y, SIDE, UiSkin.fade(UiTheme.TEXT_TITLE, alpha));
        if (!frame.narrow() && style.isPresent()) {
            frame.write(UiSkin.titre(CombatStyles.title(style.get())), x - Frame.SIDE_FAR, frame.bottom() - Frame.LINE_TOP, UiTheme.TEXT_TITLE);
        }
    }
}
