package net.ctd.ctdmod.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;

import net.ctd.ctdmod.client.ui.SlantPainter;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiBlade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodConstants;

/** Hunger as ten notches, one for each piece of food of the game, emptying towards the right; its number and its icon over them. */
final class HungerNotches {
    private static final SlantPainter.Look FED = new SlantPainter.Look(0xFFC48030, 0xFFFFD48C);
    private static final SlantPainter.Look HUNGRY = new SlantPainter.Look(0xFFBE3022, 0xFFFF8C68);
    private static final SlantPainter.Look SICK = new SlantPainter.Look(0xFF74802C, 0xFFC8D270);
    private static final ResourceLocation ICON = ResourceLocation.withDefaultNamespace("hud/food_full");
    private static final ResourceLocation SICK_ICON = ResourceLocation.withDefaultNamespace("hud/food_full_hunger");
    /** From where the player can no longer run. */
    private static final int LOW = 6;
    private static final int COUNT = 10;
    private static final int WORTH = FoodConstants.MAX_FOOD / COUNT;
    /** Half of what is between two notches. */
    private static final float GAP = 1.3f;
    /** Thinner than around a bar, or it would fill what is between them. */
    private static final float EDGE = 0.25f;
    private static final float LEAN = 1.7f;
    private static final int ICON_SIDE = 9;
    private static final int ICON_UP = 11;
    private static final int NUMBER_RIGHT = 11;
    /** From the top of a line to the notches, for the number to be level with the icon. */
    private static final int NUMBER_UP = 11;

    private HungerNotches() {
    }

    /** @return where the number begins: what is before it over the notches is free */
    static float draw(GuiGraphics graphics, LocalPlayer player, float x, float y, float width, float height) {
        int food = player.getFoodData().getFoodLevel();
        boolean sick = player.hasEffect(MobEffects.HUNGER);
        SlantPainter.Look look = sick ? SICK : food <= LOW ? HUNGRY : FED;
        // Each leans over the next one: they are as far apart as their straight part and the gap
        float step = (width - LEAN) / COUNT;
        for (int i = 0; i < COUNT; i++) {
            SlantPainter notch = new SlantPainter(graphics, x + width - LEAN - (i + 1) * step + 2 * GAP, y, step - 2 * GAP + LEAN, height, LEAN, true);
            notch.frame(UiTheme.BORDER, EDGE);
            notch.slab(0, 1, 0, 1, UiBlade.EMPTY, UiBlade.EMPTY);
            notch.fill(0, Mth.clamp((float) (food - i * WORTH) / WORTH, 0, 1), look, 1);
        }
        graphics.flush();
        int right = Math.round(x + width);
        RenderSystem.enableBlend();
        graphics.blitSprite(sick ? SICK_ICON : ICON, right - ICON_SIDE, Math.round(y) - ICON_UP, ICON_SIDE, ICON_SIDE);
        RenderSystem.disableBlend();
        Font font = Minecraft.getInstance().font;
        Component number = UiSkin.nombre(Component.literal(Integer.toString(food)));
        float from = right - NUMBER_RIGHT - font.width(number);
        graphics.drawString(font, number.getVisualOrderText(), from, y - NUMBER_UP, food <= LOW ? UiTheme.DANGER_TEXT : UiTheme.TEXT, true);
        return from;
    }
}
