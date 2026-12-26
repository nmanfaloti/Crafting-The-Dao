package net.ctd.ctdmod.client.hud;

import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiBlade;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** The life of the player, and in gold what the game adds to it for a while. The same bar wherever it is drawn: what was lost drains on. */
public final class LifeBar {
    public static final UiBlade.Look LIFE = new UiBlade.Look(0xFFD63A30, 0xFFFF8C70);
    private static final UiBlade.Look POISONED = new UiBlade.Look(0xFF7E8F2C, 0xFFC4D25A);
    private static final UiBlade.Look WITHERED = new UiBlade.Look(0xFF3E363A, 0xFF83767C);
    private static final UiBlade.Look FROZEN = new UiBlade.Look(0xFF5FA9CF, 0xFFC8F0FF);
    private static final UiBlade.Look ADDED = new UiBlade.Look(0xFFD79A22, 0xFFFFE08A);
    /** Under this part of it the bar beats. */
    private static final float LOW = 0.25f;
    private static final int BEAT_MS = 1100;

    private static final UiBlade BLADE = new UiBlade();

    private LifeBar() {
    }

    public static void draw(GuiGraphics graphics, LocalPlayer player, UiBlade.Place place, float alpha) {
        float health = Math.max(0, player.getHealth());
        float added = player.getAbsorptionAmount();
        float whole = Math.max(player.getMaxHealth(), health + added);
        BLADE.draw(graphics, place, health / whole, beating(look(player), health / player.getMaxHealth()), added / whole, ADDED, alpha);
        String text = Mth.ceil(health) + (added > 0 ? " +" + Mth.ceil(added) : "") + " / " + Mth.ceil(player.getMaxHealth());
        BladeText.write(graphics, place, text, UiTheme.HIGHLIGHT, alpha);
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
