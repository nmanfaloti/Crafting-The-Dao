package net.ctd.ctdmod.client.combat.mastery;

import java.util.List;

import net.ctd.ctdmod.client.ui.RoundPainter;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.combat.mastery.MasteryRules;
import net.ctd.ctdmod.combat.mastery.StyleProgress;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** The weapons in a row that goes round: the chosen one stays in the middle, and it is the row that slides. */
final class WeaponCarousel {
    /**
     * @param icon    what stands for it
     * @param learned whether a style is known for it
     */
    record Entry(String weapon, Component name, ItemStack icon, StyleProgress progress, boolean learned) {
    }

    /** How far from the middle the ones around it are, and how large, by their place. */
    private static final float[] PLACES = {0, 50, 95, 137, 172};
    private static final float[] SIDES = {30, 22, 20, 18, 14};
    private static final float RADIUS = 19;
    private static final float RING = 22;
    private static final float RING_WIDTH = 2;
    private static final int GROUND = 0xEB344284;
    private static final int HALO = 0x9FB4D2FF;
    private static final float UNKNOWN = 0.6f;
    private static final int UNKNOWN_NAME = 0xFF8C8471;
    private static final int NAME = 21;
    private static final int CHOSEN_NAME = 27;
    private static final int BARS = 32;
    private static final float BAR = 4.5f;
    private static final float BAR_GAP = 1;
    private static final float BAR_HEIGHT = 1.2f;
    private static final int EMPTY = 0xFF3C3E60;
    private static final int ARROWS = 162;
    private static final int ARROW = 9;
    /** Share of the way left that is still to go after this many milliseconds: half. */
    private static final float HALF_MS = 55;

    private final List<Entry> entries;
    private final float x;
    private final float y;
    private int chosen;
    /** Which one is in the middle right now, between two of them while the row slides. */
    private float at;
    private long last = Util.getMillis();

    WeaponCarousel(List<Entry> entries, int chosen, float x, float y) {
        this.entries = entries;
        this.chosen = chosen;
        this.x = x;
        this.y = y;
        at = chosen;
    }

    Entry chosen() {
        return entries.get(chosen);
    }

    /** Goes this many weapons further. */
    void turn(int by) {
        if (by != 0) {
            chosen = Math.floorMod(chosen + by, entries.size());
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.5f, 0.15f));
        }
    }

    /** Tells whether something was there. */
    boolean click(double mouseX, double mouseY) {
        if (Math.abs(mouseY - y) > BARS) {
            return false;
        }
        double off = mouseX - x;
        if (Math.abs(Math.abs(off) - ARROWS) <= ARROW) {
            turn(off < 0 ? -1 : 1);
            return true;
        }
        for (int i = 0; i < entries.size(); i++) {
            float place = place(i, chosen);
            if (Math.abs(off - along(PLACES, place)) <= RADIUS && Math.abs(place) <= entries.size() / 2f) {
                turn(Math.round(place));
                return true;
            }
        }
        return false;
    }

    /** How many places one is from the middle, the shortest way round. */
    private float place(int i, float middle) {
        float size = entries.size();
        return Mth.positiveModulo(i - middle + size / 2, size) - size / 2;
    }

    /** What is told for whole places, for one in between; the other way on the left. */
    private static float along(float[] told, float place) {
        return Math.signum(place) * between(told, place);
    }

    private static float between(float[] told, float place) {
        float far = Math.min(Math.abs(place), told.length - 1);
        int near = (int) far;
        return near == told.length - 1 ? told[near] : Mth.lerp(far - near, told[near], told[near + 1]);
    }

    void render(GuiGraphics graphics, MasteryRules rules) {
        long now = Util.getMillis();
        float left = place(chosen, at);
        at = Math.abs(left) < 0.004f ? chosen : at + left * (1 - (float) Math.pow(0.5, (now - last) / HALF_MS));
        last = now;

        UiSkin.motif(graphics, UiSkin.Motif.GLOW, x, y, RADIUS * 5, RADIUS * 5, UiSkin.fade(LevelRing.LIT, 0.4f));
        RoundPainter painter = new RoundPainter(graphics, x, y);
        painter.disc(RADIUS, GROUND, GROUND);
        painter.band(RADIUS, RADIUS + 0.7f, 0, 1, UiTheme.BORDER, UiTheme.BORDER);
        if (chosen().learned()) {
            LevelRing.draw(painter, RING, RING_WIDTH, rules, chosen().progress(), 1);
        }
        painter.finish();
        Font font = Minecraft.getInstance().font;
        for (int i = 0; i < entries.size(); i++) {
            float place = place(i, at);
            // where the row closes on itself, one leaves on a side as it comes on the other
            float seen = Mth.clamp((entries.size() / 2f - Math.abs(place)) * 2 + 0.2f, 0, 1);
            if (seen > 0.05f) {
                draw(graphics, font, rules, entries.get(i), place, seen);
            }
        }
        arrow(graphics, font, "‹", -ARROWS);
        arrow(graphics, font, "›", ARROWS);
    }

    private void arrow(GuiGraphics graphics, Font font, String sign, int aside) {
        Component text = UiSkin.titreDePage(Component.literal(sign));
        graphics.drawString(font, text.getVisualOrderText(), x + aside - font.width(text) / 2f, y - 4, UiTheme.TEXT_TITLE, true);
    }

    private void draw(GuiGraphics graphics, Font font, MasteryRules rules, Entry entry, float place, float seen) {
        float left = x + along(PLACES, place);
        float side = between(SIDES, place);
        float near = Math.max(0, 1 - Math.abs(place));
        float alpha = seen * (entry.learned() ? 1 : UNKNOWN);
        // a pale light behind: some of them are as dark as the night
        UiSkin.motif(graphics, UiSkin.Motif.GLOW, left, y, side * 1.9f, side * 1.9f, UiSkin.fade(HALO, Mth.lerp(near, 0.75f, 0.35f) * alpha));
        UiSkin.avecOpacite(graphics, alpha, () -> {
            graphics.pose().pushPose();
            graphics.pose().translate(left - side / 2, y - side / 2, 0);
            graphics.pose().scale(side / 16, side / 16, 1);
            graphics.renderFakeItem(entry.icon(), 0, 0);
            graphics.pose().popPose();
            graphics.flush();
        });
        Component name = near > 0.5f ? UiSkin.titre(entry.name()) : UiSkin.petitNombre(entry.name());
        int color = !entry.learned() ? UNKNOWN_NAME : near > 0.5f ? UiTheme.TEXT_TITLE : UiTheme.TEXT;
        graphics.drawString(font, name.getVisualOrderText(), left - font.width(name) / 2f, y + Mth.lerp(near, NAME, CHOSEN_NAME), UiSkin.fade(color, seen), true);
        if (near < 0.5f && entry.learned()) {
            bars(graphics, rules, entry.progress(), left, y + BARS, seen * (1 - 2 * near));
        }
    }

    /** The arcs of a level, laid flat. */
    private static void bars(GuiGraphics graphics, MasteryRules rules, StyleProgress progress, float middle, float top, float alpha) {
        MasteryLevel[] levels = MasteryLevel.values();
        graphics.pose().pushPose();
        graphics.pose().translate(middle - (levels.length * (BAR + BAR_GAP) - BAR_GAP) / 2, top, 0);
        graphics.pose().scale(BAR, BAR_HEIGHT, 1);
        for (MasteryLevel level : levels) {
            graphics.fill(0, 0, 1, 1, UiSkin.fade(EMPTY, alpha));
            graphics.pose().pushPose();
            graphics.pose().scale(LevelRing.share(rules, progress, level), 1, 1);
            graphics.fill(0, 0, 1, 1, UiSkin.fade(LevelRing.LIT, alpha));
            graphics.pose().popPose();
            graphics.pose().translate(1 + BAR_GAP / BAR, 0, 0);
        }
        graphics.pose().popPose();
    }
}
