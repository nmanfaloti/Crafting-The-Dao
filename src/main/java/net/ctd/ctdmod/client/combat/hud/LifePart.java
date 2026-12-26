package net.ctd.ctdmod.client.combat.hud;

import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiBlade;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** The life of the player, and in gold what the game adds to it for a while. */
final class LifePart implements HudPart {
    static final UiBlade.Look LIFE = new UiBlade.Look(0xFFD63A30, 0xFFFF8C70);
    private static final UiBlade.Look POISONED = new UiBlade.Look(0xFF7E8F2C, 0xFFC4D25A);
    private static final UiBlade.Look WITHERED = new UiBlade.Look(0xFF3E363A, 0xFF83767C);
    private static final UiBlade.Look FROZEN = new UiBlade.Look(0xFF5FA9CF, 0xFFC8F0FF);
    private static final UiBlade.Look ADDED = new UiBlade.Look(0xFFD79A22, 0xFFFFE08A);
    /** Under this part of it the bar beats. */
    private static final float LOW = 0.25f;
    private static final int BEAT_MS = 1100;
    private static final int INSIDE = 9;

    private final UiBlade blade = new UiBlade();

    @Override
    public void draw(Frame frame) {
        LocalPlayer player = frame.player();
        float health = Math.max(0, player.getHealth());
        float added = player.getAbsorptionAmount();
        float whole = Math.max(player.getMaxHealth(), health + added);
        float x = frame.middle() - Frame.SIDE_FAR;
        float y = frame.bottom() - Frame.BAR_TOP;
        UiBlade.Place place = new UiBlade.Place(x, y, Frame.SIDE_FAR - Frame.SIDE_NEAR, Frame.BAR_HEIGHT, false);
        blade.draw(frame.graphics(), place, health / whole, beating(look(player), health / player.getMaxHealth()), added / whole, ADDED, frame.alpha());
        String text = Mth.ceil(health) + (added > 0 ? " +" + Mth.ceil(added) : "") + " / " + Mth.ceil(player.getMaxHealth());
        frame.write(UiSkin.texte(Component.literal(text)), x + INSIDE, y + 1, UiTheme.HIGHLIGHT, false);
    }

    /** The same troubles as those that change the hearts of the game. */
    private static UiBlade.Look look(LivingEntity body) {
        if (body.hasEffect(MobEffects.POISON)) {
            return POISONED;
        }
        if (body.hasEffect(MobEffects.WITHER)) {
            return WITHERED;
        }
        return body.isFullyFrozen() ? FROZEN : LIFE;
    }

    private static UiBlade.Look beating(UiBlade.Look look, float share) {
        if (share >= LOW) {
            return look;
        }
        float beat = 0.5f + 0.5f * UiSkin.onde(BEAT_MS, 0);
        return new UiBlade.Look(FastColor.ARGB32.lerp(beat * 0.6f, look.color(), look.light()), FastColor.ARGB32.lerp(beat * 0.6f, look.light(), 0xFFFFFFFF));
    }
}
