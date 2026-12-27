package net.ctd.ctdmod.client.hud;

import net.ctd.ctdmod.client.ui.SlantPainter;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.widget.UiBlade;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** The life of the player, and in gold what the game adds to it for a while. The same bar wherever it is drawn: what was lost drains on. */
public final class LifeBar {
    public static final SlantPainter.Look LIFE = new SlantPainter.Look(0xFFD63A30, 0xFFFF8C70);
    private static final SlantPainter.Look POISONED = new SlantPainter.Look(0xFF7E8F2C, 0xFFC4D25A);
    private static final SlantPainter.Look WITHERED = new SlantPainter.Look(0xFF3E363A, 0xFF83767C);
    private static final SlantPainter.Look FROZEN = new SlantPainter.Look(0xFF5FA9CF, 0xFFC8F0FF);
    private static final SlantPainter.Look ADDED = new SlantPainter.Look(0xFFD79A22, 0xFFFFE08A);
    /** Under this part of it the bar beats. */
    private static final float LOW = 0.25f;
    private static final int BEAT_MS = 1100;

    private static final UiBlade BLADE = new UiBlade();

    private LifeBar() {
    }

    /** Draws parts of a bar. */
    @FunctionalInterface
    private interface Drawing {
        void draw(float health, SlantPainter.Look look, float added);
    }

    public static void draw(GuiGraphics graphics, LocalPlayer player, UiBlade.Place place, float alpha) {
        draw(player, (health, look, added) -> BLADE.draw(graphics, place, health, look, added, ADDED, alpha));
    }

    private static void draw(LocalPlayer player, Drawing drawing) {
        float health = Math.max(0, player.getHealth());
        float added = player.getAbsorptionAmount();
        float whole = Math.max(player.getMaxHealth(), health + added);
        drawing.draw(health / whole, beating(look(player), health / player.getMaxHealth()), added / whole);
    }

    /** The same life as a beam. */
    public static void beam(GuiGraphics graphics, LocalPlayer player, UiBlade.Place place, float alpha) {
        draw(player, (health, look, added) -> BLADE.beam(graphics, place, health, look, added, ADDED, alpha));
    }

    public static BladeText.Numbers numbers(LocalPlayer player) {
        float added = player.getAbsorptionAmount();
        return new BladeText.Numbers(Integer.toString(Mth.ceil(Math.max(0, player.getHealth()))), added > 0 ? "+" + Mth.ceil(added) : "", ADDED.light(), Integer.toString(Mth.ceil(player.getMaxHealth())));
    }

    /** The same troubles as those that change the hearts of the game. */
    private static SlantPainter.Look look(LivingEntity body) {
        if (body.hasEffect(MobEffects.POISON)) {
            return POISONED;
        }
        if (body.hasEffect(MobEffects.WITHER)) {
            return WITHERED;
        }
        return body.isFullyFrozen() ? FROZEN : LIFE;
    }

    private static SlantPainter.Look beating(SlantPainter.Look look, float share) {
        if (share >= LOW) {
            return look;
        }
        float beat = 0.5f + 0.5f * UiSkin.onde(BEAT_MS, 0);
        return new SlantPainter.Look(FastColor.ARGB32.lerp(beat * 0.6f, look.color(), look.light()), FastColor.ARGB32.lerp(beat * 0.6f, look.light(), 0xFFFFFFFF));
    }
}
