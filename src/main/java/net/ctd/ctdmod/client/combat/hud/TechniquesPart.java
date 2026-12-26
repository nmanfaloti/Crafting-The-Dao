package net.ctd.ctdmod.client.combat.hud;

import java.util.Optional;

import net.ctd.ctdmod.client.ui.RoundPainter;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.combat.CombatQi;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.mastery.StyleMastery;
import net.ctd.ctdmod.combat.style.CombatStyle;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.minecraft.SharedConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** The two techniques of the style: ready, how long they still rest, or without enough Qi. */
final class TechniquesPart implements HudPart {
    private static final int RADIUS = 8;
    private static final float SIDE = 11;
    private static final int APART = 27;
    private static final float LOCK = 7;
    /** Of the first one, from the middle and the bottom of the screen. */
    private static final int BESIDE = 150;
    private static final int UP = 42;
    /** Where nothing fits beside the bars: over the one of Qi. */
    private static final int NARROW_BESIDE = 95;
    private static final int NARROW_UP = 57;
    private static final int RESTS = 0xFFC4E8FF;
    private static final int LIT = 0xFFFFD678;
    private static final float TOP = -0.25f;

    @Override
    public void draw(Frame frame) {
        Optional<String> style = CombatStyles.of(frame.player());
        if (style.isEmpty()) {
            return;
        }
        Fighter fighter = Fighter.of(frame.player());
        CombatStyle rules = CombatStyles.get(frame.player().registryAccess(), style.get());
        Component key = KeyMapping.createNameSupplier(SpiritWeaponItem.ART_KEY).get();
        rules.technique().ifPresent(technique -> draw(frame, 0, fighter, technique, style.get(), Signs.TECHNIQUE, key));
        StyleMastery.secret(frame.player(), style.get(), rules).ifPresent(technique -> draw(frame, 1, fighter, technique, style.get(), Signs.SECRET, Component.translatable("combat.ctdmod.hud.held")));
    }

    private static void draw(Frame frame, int place, Fighter fighter, TechniqueProfile technique, String style, String which, Component key) {
        float alpha = frame.alpha();
        float x = frame.middle() + (frame.narrow() ? NARROW_BESIDE : BESIDE) + place * APART;
        float y = frame.bottom() - (frame.narrow() ? NARROW_UP : UP);
        float left = Math.max(0, fighter.tired(technique) - frame.partialTick());
        boolean rests = left > 0;
        boolean locked = which.equals(Signs.SECRET) && !StyleMastery.opensSecret(frame.player(), style);
        boolean ready = !locked && !rests && CombatQi.canPay(frame.player(), technique.qi());

        if (ready) {
            UiSkin.motif(frame.graphics(), UiSkin.Motif.GLOW, x, y, RADIUS * 4, RADIUS * 4, UiSkin.fade(LIT, 0.35f * alpha));
        }
        RoundPainter painter = new RoundPainter(frame.graphics(), x, y);
        painter.disc(RADIUS, UiSkin.fade(SignPart.GROUND, alpha), UiSkin.fade(SignPart.GROUND, alpha));
        boolean lacks = !ready && !rests && QiShortage.isTold() && QiShortage.needed() == technique.qi();
        int edge = lacks ? UiSkin.fade(UiTheme.DANGER_TEXT, QiShortage.light() * alpha) : UiSkin.fade(ready ? UiTheme.BORDER : UiTheme.BORDER_FAINT, alpha);
        painter.band(RADIUS, RADIUS + 0.7f, 0, 1, edge, edge);
        if (rests) {
            int color = UiSkin.fade(RESTS, alpha);
            painter.band(RADIUS - 1.2f, RADIUS + 0.4f, TOP, TOP + 1 - Mth.clamp(left / Math.max(1, StyleMastery.rest(frame.player(), style, fighter.rules(), technique)), 0, 1), color, color);
        }
        painter.finish();
        if (rests) {
            frame.writeMiddle(UiSkin.texte(Component.literal(Integer.toString(Mth.ceil(left / SharedConstants.TICKS_PER_SECOND)))), x, y - 4, UiTheme.HIGHLIGHT);
        } else {
            Signs.draw(frame.graphics(), Signs.of(style, which), x, y, SIDE, UiSkin.fade(ready ? UiTheme.TEXT : UiTheme.TEXT_DISABLED, alpha));
        }
        if (locked) {
            UiSkin.motif(frame.graphics(), UiSkin.Motif.LOCK, x + RADIUS * 0.75f, y + RADIUS * 0.75f, LOCK, LOCK, UiSkin.fade(UiTheme.TEXT_HINT, alpha));
        }
        if (!frame.narrow()) {
            frame.writeMiddle(UiSkin.texte(key), x, y + RADIUS + 2, ready ? UiTheme.TEXT_TITLE : UiTheme.TEXT_HINT);
        }
    }
}
