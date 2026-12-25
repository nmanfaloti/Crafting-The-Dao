package net.ctd.ctdmod.client.forge;

import java.util.List;

import javax.annotation.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.forge.Forge;
import net.ctd.ctdmod.forge.ForgeElement;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.Workmanship;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** What the forge writes on the screen, bare and dark: a great banner, the sheet of a weapon, and the weapon in hand with its power. */
public final class SoulsHud {
    private static final int GOLD = 0xD9B45B;
    private static final int PALE = 0xE8E0CC;
    private static final int GREY = 0x9C9484;
    private static final float BANNER_MILLIS = 3600;
    private static final int SHEET = 158;
    private static final int LINE = 12;
    private static final int SLOT = 26;

    @Nullable
    private static Component banner;
    private static int bannerColor;
    private static long bannerAt;

    private SoulsHud() {
    }

    static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "forged_weapon"), SoulsHud::weapon);
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "forge_banner"), SoulsHud::banner);
    }

    /** Writes a few words across the screen. */
    static void announce(Component words, int rgb, int delayMillis) {
        banner = words;
        bannerColor = rgb;
        bannerAt = Util.getMillis() + delayMillis;
    }

    private static int with(int rgb, float strength) {
        return Math.round(255 * Mth.clamp(strength, 0, 1)) << 24 | rgb & 0xFFFFFF;
    }

    /** Text drawn with less than this is drawn opaque by the game. */
    private static boolean seen(float strength) {
        return strength > 0.03f;
    }

    /** A line that dies out at both ends. */
    private static void rule(GuiGraphics graphics, int left, int right, int y, int rgb, float strength) {
        int half = (right - left) / 2;
        for (int i = 0; i < half; i += 2) {
            int color = with(rgb, strength * i / half);
            graphics.fill(left + i, y, left + i + 2, y + 1, color);
            graphics.fill(right - i - 2, y, right - i, y + 1, color);
        }
    }

    private static void banner(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        float t = (Util.getMillis() - bannerAt) / BANNER_MILLIS;
        if (banner == null || t < 0 || minecraft.options.hideGui) {
            return;
        }
        if (t >= 1) {
            banner = null;
            return;
        }
        float shown = Math.min(1, t * 7) * Math.min(1, (1 - t) * 4);
        int middle = Math.round(graphics.guiHeight() * 0.36f);
        int tall = 26;
        graphics.fillGradient(0, middle - tall, graphics.guiWidth(), middle, 0, with(0, 0.85f * shown));
        graphics.fillGradient(0, middle, graphics.guiWidth(), middle + tall, with(0, 0.85f * shown), 0);
        if (!seen(shown)) {
            return;
        }
        Font font = minecraft.font;
        float widest = 0.86f * graphics.guiWidth() / font.width(banner);
        float scale = Math.min(3, widest) * (0.92f + 0.08f * t);
        graphics.pose().pushPose();
        graphics.pose().translate(graphics.guiWidth() / 2f, middle, 300);
        graphics.pose().scale(scale, scale, 1);
        int left = -font.width(banner) / 2;
        graphics.drawString(font, banner, left, -4, with(bannerColor, shown), false);
        graphics.pose().popPose();
    }

    /** Everything a forged weapon is worth, line after line. {@code millis}: since it was opened. */
    static void sheet(GuiGraphics graphics, Font font, ItemStack stack, int x, int y, long millis) {
        Workmanship work = stack.get(Forge.WORK.get());
        if (work == null || !(stack.getItem() instanceof SpiritWeaponItem weapon)) {
            return;
        }
        List<Workmanship.Line> lines = work.lines(weapon.kind(), weapon.rank(), stack.getOrDefault(Forge.BONUS.get(), 0f));
        List<FormattedCharSequence> words = work.engravings().stream()
                .flatMap(engraving -> font.split(engraving.inscription().describe(engraving.value()), SHEET - 16).stream()).toList();
        ForgeElement element = stack.get(Forge.ELEMENT.get());
        int height = 46 + LINE * (lines.size() + words.size() + (element == null ? 0 : 1)) + (words.isEmpty() ? 0 : 8);
        float shown = Mth.clamp(millis / 400f, 0, 1);
        graphics.fill(x, y, x + SHEET, y + height, with(0x080706, 0.78f * shown));
        rule(graphics, x, x + SHEET, y, GOLD, shown);
        rule(graphics, x, x + SHEET, y + height - 1, GOLD, shown);
        if (!seen(shown)) {
            return;
        }
        int left = x + 8;
        int right = x + SHEET - 8;
        graphics.drawString(font, stack.getHoverName(), left, y + 8, with(PALE, shown), false);
        graphics.drawString(font, work.grade().displayName(), left, y + 20, with(PALE, shown), false);
        String quality = Math.round(work.quality() * 100) + " %";
        graphics.drawString(font, quality, right - font.width(quality), y + 20, with(GREY, shown), false);
        rule(graphics, left, right, y + 32, GOLD, 0.6f * shown);
        int at = y + 38;
        int number = 0;
        for (Workmanship.Line line : lines) {
            float here = Mth.clamp((millis - 500 - 220 * number++) / 250f, 0, 1);
            if (seen(here)) {
                graphics.drawString(font, line.label(), left, at, with(GREY, here), false);
                graphics.drawString(font, line.value(), right - 14 - font.width(line.value()), at, with(PALE, here), false);
                graphics.drawString(font, line.letter(), right - font.width(line.letter()), at, with(letter(line.letter()), here), false);
            }
            at += LINE;
        }
        if (element != null) {
            float here = Mth.clamp((millis - 500 - 220 * number++) / 250f, 0, 1);
            if (seen(here)) {
                graphics.drawString(font, Component.translatable("forge.ctdmod.weapon.element", element.displayName(), element.effect()), left, at, with(GREY, here), false);
            }
            at += LINE;
        }
        if (!words.isEmpty()) {
            rule(graphics, left, right, at + 1, GOLD, 0.6f * shown);
            at += 8;
        }
        for (FormattedCharSequence word : words) {
            float here = Mth.clamp((millis - 500 - 220 * number++) / 250f, 0, 1);
            if (seen(here)) {
                graphics.drawString(font, word, left, at, with(PALE, here), false);
            }
            at += LINE;
        }
    }

    private static int letter(String letter) {
        return switch (letter) {
            case "S" -> 0xFFD070;
            case "A" -> 0xFF9A4A;
            case "B" -> 0x7BC8FF;
            case "C" -> PALE;
            default -> GREY;
        };
    }

    /** The forged weapon in hand, in the corner, and how long before its power is back. */
    private static void weapon(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.screen != null || minecraft.player == null || minecraft.player.isSpectator()
                || !(minecraft.player.getMainHandItem().getItem() instanceof SpiritWeaponItem weapon)) {
            return;
        }
        ItemStack stack = minecraft.player.getMainHandItem();
        int x = 8;
        int y = graphics.guiHeight() - SLOT - 6;
        float left = minecraft.player.getCooldowns().getCooldownPercent(weapon, delta.getGameTimeDeltaPartialTick(false));
        UiTheme.drawFrame(graphics, x, y, SLOT, SLOT, left > 0 ? UiTheme.BORDER_FAINT : UiTheme.BORDER, 0xB0080706);
        graphics.renderItem(stack, x + 5, y + 5);
        graphics.fill(x + 1, y + SLOT - 3, x + SLOT - 1, y + SLOT - 1, 0xFF1A1612);
        graphics.fill(x + 1, y + SLOT - 3, x + 1 + Math.round((SLOT - 2) * (1 - left)), y + SLOT - 1, with(left > 0 ? GREY : weapon.rank().color(), 1));
        int room = graphics.guiWidth() / 2 - 91 - 32 - (x + SLOT + 6);         // up to the second hand, beside the hotbar
        Component power = Component.translatable("power.ctdmod." + weapon.kind().id() + "." + weapon.rank().id());
        if (minecraft.font.width(power) <= room) {
            graphics.drawString(minecraft.font, power, x + SLOT + 6, y + 4, with(left > 0 ? GREY : PALE, 1));
            Workmanship work = stack.get(Forge.WORK.get());
            graphics.drawString(minecraft.font, work == null ? weapon.rank().displayName() : work.grade().displayName(), x + SLOT + 6, y + 15, with(GREY, 1));
        }
    }
}
