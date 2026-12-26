package net.ctd.ctdmod.client.skill;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.skill.LockedSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** The place of an item that is away: dark, with a padlock. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class LockedSlotArt {
    private static final int SIDE = 16;
    /** From the middle of the screen to the first place of the bar, from one to the next, and from the bottom. */
    private static final int BAR = 88;
    private static final int APART = 20;
    private static final int UP = 19;
    private static final int DARK = 0xB0101824;
    private static final int METAL = 0xFFBFE4FF;

    private LockedSlotArt() {
    }

    @SubscribeEvent
    static void onBar(RenderGuiLayerEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.getName().equals(VanillaGuiLayers.HOTBAR) && player != null && !Minecraft.getInstance().options.hideGui && !player.isSpectator() && LockedSlot.of(player) != LockedSlot.NONE) {
            GuiGraphics graphics = event.getGuiGraphics();
            draw(graphics, graphics.guiWidth() / 2 - BAR + APART * LockedSlot.of(player), graphics.guiHeight() - UP);
        }
    }

    @SubscribeEvent
    static void onScreen(ContainerScreenEvent.Render.Foreground event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || LockedSlot.of(player) == LockedSlot.NONE) {
            return;
        }
        for (Slot slot : event.getContainerScreen().getMenu().slots) {
            if (slot.container == player.getInventory() && slot.getContainerSlot() == LockedSlot.of(player) && slot.isActive()) {
                draw(event.getGuiGraphics(), slot.x, slot.y);
            }
        }
    }

    private static void draw(GuiGraphics graphics, int x, int y) {
        graphics.fill(RenderType.guiOverlay(), x, y, x + SIDE, y + SIDE, DARK);
        fill(graphics, x + 4, y + 7, 8, 6);
        fill(graphics, x + 5, y + 4, 1, 3);
        fill(graphics, x + 10, y + 4, 1, 3);
        fill(graphics, x + 6, y + 3, 4, 1);
    }

    private static void fill(GuiGraphics graphics, int x, int y, int wide, int high) {
        graphics.fill(RenderType.guiOverlay(), x, y, x + wide, y + high, METAL);
    }
}
